package com.dissertation.cloudport.api.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dissertation.cloudport.dto.LoginDto;
import com.dissertation.cloudport.dto.RegisterDto;
import com.dissertation.cloudport.utils.AuthService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginDto request) {
        try {
            String token = authService.login(
                    request.getEmail(),
                    request.getPassword());

            return Map.of(
                    "token", token);

        } catch (Exception exception) {
            return Map.of("error", exception.toString());
        }

    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody RegisterDto request) {
        try {
            authService.register(
                    request.getEmail(),
                    request.getPassword());
            return Map.of("status", "200");
        } catch (Exception exception) {
            return Map.of("status", "error");
        }

    }
}


