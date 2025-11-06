package com.greenhouse.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.greenhouse.model.User;
import com.greenhouse.repository.UserRepository;
import com.greenhouse.util.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String username = safe(body.get("username"));
        String password = safe(body.get("password"));
        String email = safe(body.get("email"));
        if (username == null || password == null || username.isBlank() || password.isBlank()) {
            return ResponseEntity.badRequest().body("username/password required");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.status(409).body("username exists");
        }
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(sha256(password));
        userRepository.save(u);
        String token = jwtUtil.generateToken(username, 24 * 3600);
        return ResponseEntity.ok(Map.of("token", token, "username", username));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = safe(body.get("username"));
        String password = safe(body.get("password"));
        User u = userRepository.findByUsername(username).orElse(null);
        if (u == null || !u.getPasswordHash().equals(sha256(password))) {
            return ResponseEntity.status(401).body("invalid credentials");
        }
        String token = jwtUtil.generateToken(username, 24 * 3600);
        return ResponseEntity.ok(Map.of("token", token, "username", username));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        // 开启真实登录：无令牌或令牌无效时返回 401
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("unauthorized");
        }
        try {
            String token = authHeader.substring(7);
            DecodedJWT jwt = jwtUtil.verify(token);
            String username = jwt.getSubject();
            User u = userRepository.findByUsername(username).orElse(null);
            if (u == null) return ResponseEntity.status(401).body("unauthorized");
            boolean isAdmin = Boolean.TRUE.equals(u.getIsAdmin());
            return ResponseEntity.ok(Map.of("id", u.getId(), "username", u.getUsername(), "email", u.getEmail(), "isAdmin", isAdmin));
        } catch (Exception e) {
            return ResponseEntity.status(401).body("unauthorized");
        }
    }

    private String safe(String s) {
        return s == null ? null : s.trim();
    }
}