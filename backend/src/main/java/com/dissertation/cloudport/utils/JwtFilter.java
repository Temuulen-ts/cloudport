package com.dissertation.cloudport.utils;

import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtFilter extends OncePerRequestFilter {
    
    private static final Logger logger = Logger.getLogger(JwtFilter.class.getName());
    
    private final JwtUtil jwtUtil;
    public JwtFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }
    
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                   HttpServletResponse response,
                                   FilterChain filterChain)
            throws ServletException, IOException {
        
        String path = request.getRequestURI();
        
        if (path.startsWith("/auth") || path.startsWith("/login") || path.startsWith("/register")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        String header = request.getHeader("Authorization");
        
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                try {
                    if (jwtUtil.validateToken(token)) {
                        String email = jwtUtil.extractEmail(token);
                        UsernamePasswordAuthenticationToken auth = 
                            new UsernamePasswordAuthenticationToken(email, null, List.of());
                        
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        logger.info("Authenticated user: " + email + " for path: " + path);
                    } else {
                        logger.warning("Invalid JWT token for path: " + path);
                    }
                } catch (Exception e) {
                    logger.severe("JWT validation error: " + e.getMessage());
                }
            }
        } else {
            logger.info("No Bearer token found for path: " + path);
        }
        
        filterChain.doFilter(request, response);
    }
}