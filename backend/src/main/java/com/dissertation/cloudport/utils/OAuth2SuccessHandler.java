package com.dissertation.cloudport.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.dissertation.cloudport.Repository.UserRepository;
import com.dissertation.cloudport.Service.UserService;
import com.dissertation.cloudport.model.User;

import io.jsonwebtoken.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    @Value("${allowed-origins}")
    private String allowed_origins;
    
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    public OAuth2SuccessHandler(UserRepository userRepository,
            JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, java.io.IOException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");

        User user = userRepository.findByEmail(email);

        if (user == null) {
            PasswordService temp = new PasswordService();
            UserService userService = new UserService(userRepository, temp);

            User usertemp = new User();
            usertemp.setEmail(email);
            usertemp.setUsername(name);
            user = userService.createUser(usertemp);
        }

        String token = jwtUtil.generateToken(user.getEmail(), name, user.getStorage_bytes(), user.getUsed_bytes());

        response.sendRedirect(allowed_origins+"/oauth-success?token=" + token);
    }
}