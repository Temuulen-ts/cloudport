package com.dissertation.cloudport.dto;

import com.dissertation.cloudport.utils.PasswordService;

public class RegisterDto {

    private final PasswordService passwordService = new PasswordService();
    private String email;
    private String password;
    private String username;
    
    public RegisterDto() {}

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    RegisterDto(String email, String password, String username) {
        this.email = email;
        this.username = username;
        this.password = passwordService.hashPassword(password);
    }

    RegisterDto(String emailWithName, String password) {
        this.email = emailWithName;
        this.password = passwordService.hashPassword(password);
        this.username = emailWithName.split("@")[0];
    }
}
