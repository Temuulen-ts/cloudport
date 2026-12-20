package com.dissertation.cloudport.Service;

import com.dissertation.cloudport.Config.B2Config;
import com.dissertation.cloudport.Repository.UserRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import java.time.Duration;
import java.util.Map;

@Service
@Slf4j
public class DownloadService {

        private static final Duration DOWNLOAD_URL_TTL = Duration.ofMinutes(60);

        private final S3Client s3Client;
        private final S3Presigner s3Presigner;
        private final B2Config b2Config;
        private final UserRepository userRepository;

        public DownloadService(S3Client s3Client, S3Presigner s3Presigner, B2Config b2Config,
                        UserRepository userRepository) {
                this.s3Client = s3Client;
                this.s3Presigner = s3Presigner;
                this.b2Config = b2Config;
                this.userRepository = userRepository;
        }

        public Map<String, String> getDownloadUrl(String name, String email) {
                String user_id = userRepository.getUserIdByEmail(email);
                String key = user_id + "/" + name;

                PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(req -> req
                                .signatureDuration(DOWNLOAD_URL_TTL)
                                .getObjectRequest(get -> get
                                                .bucket(b2Config.getBucketName())
                                                .key(key)
                                                .responseContentDisposition(
                                                                "attachment; filename=\"" + getFileName(key) + "\"") // ←

                                                .build())
                                .build());

                log.info("Presigned GET URL issued. key={}", key);
                return Map.of("downloadUrl", presigned.url().toString());
        }

        private String getFileName(String key) {
                return key.contains("/") ? key.substring(key.lastIndexOf('/') + 1) : key;
        }
}
