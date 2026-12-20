package com.dissertation.cloudport.api.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dissertation.cloudport.Service.ShareService;
import com.dissertation.cloudport.utils.ExceptionHandler;

import org.springframework.web.bind.annotation.GetMapping;

@RestController
@RequestMapping("/api/share")
public class ShareController {

    private final ShareService shareService;

    public ShareController(ShareService shareService) {
        this.shareService = shareService;
    }

    @PostMapping()
    public ResponseEntity<?> share(@RequestBody Map<String, String> request,
            @AuthenticationPrincipal String email) throws ExceptionHandler {
        try {
            String fileName = request.get("fileName");
            String emailToShare = request.get("emailToShare");
            boolean isPerson = emailToShare.contains("@gmail.com");

            if (isPerson) {
                shareService.shareFileToPerson(email, fileName, emailToShare);
            }
            else {
                shareService.shareFileToTeam(emailToShare, fileName, email);

            }
            return ResponseEntity.ok().build();
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().body(Map.of("error", exception.getMessage()));
        }
    }

    @GetMapping("/get")
    public List<Map<String, String>> getSharedFiles(@AuthenticationPrincipal String email) {
        return shareService.getSharedFilesWithMe(email);
    }

}
