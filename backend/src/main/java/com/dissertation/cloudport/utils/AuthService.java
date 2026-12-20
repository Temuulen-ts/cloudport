package com.dissertation.cloudport.utils;

import org.springframework.stereotype.Service;

import com.dissertation.cloudport.Repository.UserRepository;
import com.dissertation.cloudport.Service.UserService;
import com.dissertation.cloudport.model.User;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
            PasswordService passwordService,
            JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.jwtUtil = jwtUtil;
    }

    public String login(String email, String password) {
        User user = userRepository.findByEmail(email);

        if (user == null) {
            throw new RuntimeException("User not found");
        }

        if (passwordService.checkPassword(password, user.getPassword_hash())) {
            return jwtUtil.generateToken(email, user.getUsername(), user.getStorage_bytes(), user.getUsed_bytes());
        }

        throw new RuntimeException("Invalid credentials");
    }

    public void register(String email, String password) {

        UserService userService = new UserService(userRepository, passwordService);

        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Already have an account");
        }
        User user = new User();
        user.setEmail(email);
        user.setUsername(email.split("@")[0]);
        user.setPassword_hash(password);
        userService.createUser(user);
    }
}