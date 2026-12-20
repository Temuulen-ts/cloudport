package com.dissertation.cloudport.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import com.dissertation.cloudport.Repository.UserRepository;
import com.dissertation.cloudport.dto.UserDto;
import com.dissertation.cloudport.model.User;
import com.dissertation.cloudport.utils.PasswordService;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordService passwordService;

    public UserService(UserRepository userRepository, PasswordService bcrypt) {
        this.userRepository = userRepository;
        this.passwordService = bcrypt;
    }

    public User createUser(User user) {
        LocalDateTime localDateTime = LocalDateTime.now();
        String hashed_password = passwordService.hashPassword(user.getPassword_hash());

        user.setId(UUID.randomUUID().toString());
        user.setStorage_bytes(1073741824L);
        user.setUsed_bytes(0L);
        user.setCreated_at(localDateTime); 
        user.setPassword_hash(hashed_password);

        int effectedRows = userRepository.createUser(user);

        if (effectedRows == 0) {
            throw new RuntimeException("Failed to create user");
        }
        return user;
    }

    public User getUserById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<UserDto> getAllUsers() {
        return userRepository.getAllUsers();
    }

    public void updateUser(String id, Map<String, Object> updates) {
        userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Set<String> allowedFields = Set.of("username", "email", "password_hash");

        updates.keySet().forEach(field -> {
            if (!allowedFields.contains(field)) {
                throw new RuntimeException("Invalid field: " + field);
            }
        });

        if (updates.containsKey("password_hash")) {
            String rawPassword = (String) updates.get("password_hash");
            PasswordService passwordService = new PasswordService();
            String hashedPassword = passwordService.hashPassword(rawPassword);
            updates.put("password_hash", hashedPassword);
        }

        int rows = userRepository.updateUser(id, updates);

        if (rows == 0) {
            throw new RuntimeException("Failed to update user");
        }
    }

    public void deleteUser(String id) {
        userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        int rows = userRepository.deleteUser(id);

        if (rows == 0) {
            throw new RuntimeException("Failed to delete user");
        }
    }
}
