package com.dissertation.cloudport.api.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.dissertation.cloudport.Service.UploadService;
import com.dissertation.cloudport.model.CompleteMultipartRequest;
import com.dissertation.cloudport.model.UploadCompleteRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/upload")
public class UploadController {
    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @GetMapping("/url")
    public ResponseEntity<Map<String, String>> getUploadUrl(
            @AuthenticationPrincipal String email,
            @RequestParam String fileName,
            @RequestParam String contentType,
            @RequestParam long fileSize) {

        try {
            return ResponseEntity.ok(uploadService.getUploadUrl(
                    email,
                    URLDecoder.decode(fileName, StandardCharsets.UTF_8),
                    contentType,
                    fileSize));
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().body(Map.of("error", "File exists"));
        }

    }

    @PostMapping("/multipart/start")
    public ResponseEntity<Map<String, String>> startMultipart(
            @AuthenticationPrincipal String email,
            @RequestParam String fileName,
            @RequestParam String contentType) {

        try {
            return ResponseEntity.ok(uploadService.startMultipart(
                    email,
                    URLDecoder.decode(fileName, StandardCharsets.UTF_8),
                    contentType));
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().body(Map.of("error", "File exists"));
        }

    }

    @GetMapping("/multipart/part-url")
    public ResponseEntity<Map<String, String>> getPartUrl(
            @RequestParam String key,
            @RequestParam String uploadId,
            @RequestParam int partNumber) {

        return ResponseEntity.ok(uploadService.getPartUrl(
                URLDecoder.decode(key, StandardCharsets.UTF_8),
                uploadId,
                partNumber));
    }

    @PostMapping("/multipart/complete")
    public ResponseEntity<Void> completeMultipart(@RequestBody CompleteMultipartRequest req) {
        uploadService.completeMultipart(req);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/multipart/abort")
    public ResponseEntity<Void> abortMultipart(
            @RequestParam String key,
            @RequestParam String uploadId) {

        uploadService.abortMultipart(
                URLDecoder.decode(key, StandardCharsets.UTF_8),
                uploadId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/complete")
    public ResponseEntity<Void> uploadComplete(@RequestBody UploadCompleteRequest req,
            @AuthenticationPrincipal String email) throws Exception {
        uploadService.registerUpload(req, email);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/get")
    public List<Map<String, String>> getUploads(@AuthenticationPrincipal String email) {
        return uploadService.getUploads(email);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteFile(@RequestParam String fileId, @AuthenticationPrincipal String email) {
        try {
            return ResponseEntity.ok().body(Map.of("res", uploadService.deleteFile(fileId, email)));
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().body(Map.of("error", exception.getMessage()));
        }
    }

}
