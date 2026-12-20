package com.dissertation.cloudport.api.controller;

import com.dissertation.cloudport.Service.DownloadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/download")
@Slf4j
public class DownloadController {

    private final DownloadService downloadService;

    public DownloadController(DownloadService downloadService) {
        this.downloadService = downloadService;
    }

    @GetMapping("/url")
    public ResponseEntity<Map<String, String>> getDownloadUrl(@RequestParam String file_name,
            @AuthenticationPrincipal String email) {
        try {
            return ResponseEntity
                    .ok(downloadService.getDownloadUrl(URLDecoder.decode(file_name, StandardCharsets.UTF_8), email));
        } catch (NoSuchKeyException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/sharedurl")
    public ResponseEntity<Map<String, String>> getDownloadSharedUrl(@RequestParam String key,
            @RequestParam String sharedEmail) {
        try {
            return ResponseEntity
                    .ok(downloadService.getDownloadUrl(URLDecoder.decode(key, StandardCharsets.UTF_8), sharedEmail));
        } catch (NoSuchKeyException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
