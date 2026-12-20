package com.dissertation.cloudport.Service;

import com.dissertation.cloudport.Config.B2Config;
import com.dissertation.cloudport.Repository.UploadRepository;
import com.dissertation.cloudport.Repository.UserRepository;
import com.dissertation.cloudport.model.CompleteMultipartRequest;
import com.dissertation.cloudport.model.UploadCompleteRequest;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedUploadPartRequest;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class UploadService {

        private static final Duration URL_TTL = Duration.ofDays(1);

        private final S3Client s3Client;
        private final S3Presigner s3Presigner;
        private final B2Config b2Config;
        private final UserRepository userRepository;
        private final UploadRepository uploadRepository;

        public UploadService(S3Client s3Client, S3Presigner s3Presigner, B2Config b2Config,
                        UserRepository userRepository, UploadRepository uploadRepository) {
                this.b2Config = b2Config;
                this.s3Client = s3Client;
                this.s3Presigner = s3Presigner;
                this.userRepository = userRepository;
                this.uploadRepository = uploadRepository;
        }

        public Map<String, String> getUploadUrl(
                        String email,
                        String fileName,
                        String contentType,
                        long fileSize) throws Exception {

                String user_id = userRepository.getUserIdByEmail(email);
                String key = user_id + "/" + fileName;

                if (uploadRepository.isFileExists(user_id, fileName))
                        throw new Exception("File Exists");

                PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(req -> req
                                .signatureDuration(URL_TTL)
                                .putObjectRequest(put -> put
                                                .bucket(b2Config.getBucketName())
                                                .key(key)
                                                .contentType(contentType)
                                                .contentLength(fileSize)
                                                .build())
                                .build());

                log.info("Presigned PUT URL issued. key={}", key);
                return Map.of(
                                "uploadUrl", presigned.url().toString(),
                                "key", key);
        }

        public Map<String, String> startMultipart(String email, String fileName, String contentType) throws Exception {
                String user_id = userRepository.getUserIdByEmail(email);
                String key = user_id + "/" + fileName;

                if (uploadRepository.isFileExists(user_id, fileName))
                        throw new Exception("File Exists");

                String uploadId = s3Client.createMultipartUpload(
                                CreateMultipartUploadRequest.builder()
                                                .bucket(b2Config.getBucketName())
                                                .key(key)
                                                .contentType(contentType)
                                                .build())
                                .uploadId();

                log.info("Multipart started. key={} uploadId={}", key, uploadId);
                return Map.of("uploadId", uploadId, "key", key);
        }

        public Map<String, String> getPartUrl(String key,
                        String uploadId,
                        int partNumber) {
                PresignedUploadPartRequest presigned = s3Presigner.presignUploadPart(req -> req
                                .signatureDuration(URL_TTL)
                                .uploadPartRequest(part -> part
                                                .bucket(b2Config.getBucketName())
                                                .key(key)
                                                .uploadId(uploadId)
                                                .partNumber(partNumber)
                                                .build())
                                .build());

                log.debug("Presigned part URL issued. key={} part={}", key, partNumber);
                return Map.of("url", presigned.url().toString());
        }

        public void completeMultipart(CompleteMultipartRequest req) {
                s3Client.completeMultipartUpload(
                                CompleteMultipartUploadRequest.builder()
                                                .bucket(b2Config.getBucketName())
                                                .key(req.getKey())
                                                .uploadId(req.getUploadId())
                                                .multipartUpload(CompletedMultipartUpload.builder()
                                                                .parts(req.getParts().stream()
                                                                                .map(p -> CompletedPart.builder()
                                                                                                .partNumber(p.getPartNumber())
                                                                                                .eTag(p.getETag())
                                                                                                .build())
                                                                                .toList())
                                                                .build())
                                                .build());
                log.info("Multipart complete. key={}", req.getKey());
        }

        public void abortMultipart(String key, String uploadId) {
                s3Client.abortMultipartUpload(
                                AbortMultipartUploadRequest.builder()
                                                .bucket(b2Config.getBucketName())
                                                .key(key)
                                                .uploadId(uploadId)
                                                .build());
                log.info("Multipart aborted. key={} uploadId={}", key, uploadId);
        }

        public int registerUpload(UploadCompleteRequest req, String email) throws Exception {
                String user_id = userRepository.getUserIdByEmail(email);
                LocalDateTime localDateTime = LocalDateTime.now();

                int effectedRow = uploadRepository.insertIntoFile(req, user_id, localDateTime);
                if (effectedRow == 0)
                        throw new Exception("error during file recording");

                int userRow = userRepository.updateUsedStorage(user_id, req.getSize(), "+");
                if (userRow == 0)
                        throw new Exception("Error during updating user used storage");
                return 1;

        }

        public List<Map<String, String>> getUploads(String email) {
                String user_id = userRepository.getUserIdByEmail(email);
                return uploadRepository.getUploads(user_id);
        }

        public String deleteFile(String file_id, String email) throws Exception {
                String user_id = userRepository.getUserIdByEmail(email);
                Map<String, Object> file_info = uploadRepository.getFileById(file_id);

                if (!file_info.get("owner_id").toString().equals(user_id))
                        return "Not Permitted to Delete the file.";

                String key = file_info.get("b2_path").toString();

                int affected_row = uploadRepository.deleteById(file_id);

                if (affected_row == 0)
                        return "File Not Found";
                if (affected_row == -1)
                        return "Delete Error";

                userRepository.updateUsedStorage(user_id, (Long) file_info.get("size_bytes"), "-");
                deleteFromB2Server(key);
                return "Successfully Deleted.";

        }

        private void deleteFromB2Server(String key) {
                ListObjectVersionsRequest listVersionsRequest = ListObjectVersionsRequest.builder()
                                .bucket(b2Config.getBucketName())
                                .prefix(key)
                                .build();

                ListObjectVersionsResponse versions = s3Client.listObjectVersions(listVersionsRequest);
                for (ObjectVersion version : versions.versions()) {
                        DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                                        .bucket(b2Config.getBucketName())
                                        .key(key)
                                        .versionId(version.versionId())
                                        .build();
                        s3Client.deleteObject(deleteRequest);
                }
                for (DeleteMarkerEntry marker : versions.deleteMarkers()) {
                        DeleteObjectRequest deleteRequest = DeleteObjectRequest.builder()
                                        .bucket(b2Config.getBucketName())
                                        .key(key)
                                        .versionId(marker.versionId())
                                        .build();
                        s3Client.deleteObject(deleteRequest);
                }

        }
}