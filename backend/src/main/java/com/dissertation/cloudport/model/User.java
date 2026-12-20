package com.dissertation.cloudport.model;

import java.time.LocalDateTime;



public class User {
    private String id;
    private String email;
    private String username;
    private String password_hash;
    private LocalDateTime created_at;
    private Long storage_bytes;
    private Long used_bytes;

    public Long getStorage_bytes() {
        return storage_bytes;
    }

    public void setStorage_bytes(Long storage_bytes) {
        this.storage_bytes = storage_bytes;
    }

    public Long getUsed_bytes() {
        return used_bytes;
    }

    public void setUsed_bytes(Long used_bytes) {
        this.used_bytes = used_bytes;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword_hash() {
        return password_hash;
    }

    public void setPassword_hash(String password_hash) {
        this.password_hash = password_hash;
    }

    public LocalDateTime getCreated_at() {
        return created_at;
    }

    public void setCreated_at(LocalDateTime created_at) {
        this.created_at = created_at;
    }

}