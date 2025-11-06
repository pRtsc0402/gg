package com.greenhouse.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.greenhouse.dto.AuthResponse;
import com.greenhouse.dto.LoginRequest;
import com.greenhouse.dto.RegisterRequest;
import com.greenhouse.model.User;
import com.greenhouse.repository.UserRepository;
import com.greenhouse.service.AuthService;
import com.greenhouse.util.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, JwtUtil jwtUtil, UserRepository userRepository) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        User u = authService.register(req.getUsername(), req.getPassword(), req.getEmail());
        String token = jwtUtil.createToken(u.getUsername(), 7 * 24 * 3600);
        AuthResponse resp = new AuthResponse();
        resp.setToken(token);
        resp.setUsername(u.getUsername());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req) {
        return authService.verify(req.getUsername(), req.getPassword())
                .<ResponseEntity<?>>map(u -> {
                    String token = jwtUtil.createToken(u.getUsername(), 24 * 3600);
                    AuthResponse resp = new AuthResponse();
                    resp.setToken(token);
                    resp.setUsername(u.getUsername());
                    return ResponseEntity.ok(resp);
                })
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of("message", "用户名或密码错误")));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader("Authorization") String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ") ? authorization.substring(7) : authorization;
        try {
            DecodedJWT jwt = jwtUtil.verify(token);
            String username = jwt.getSubject();
            return userRepository.findByUsername(username)
                    .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                            "id", u.getId(),
                            "username", u.getUsername(),
                            "email", u.getEmail()
                    )))
                    .orElseGet(() -> ResponseEntity.status(404).body(Map.of("message", "用户不存在")));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("message", "无效或过期的令牌"));
        }
    }
}