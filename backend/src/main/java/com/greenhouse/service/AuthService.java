package com.greenhouse.service;

import com.greenhouse.model.User;
import com.greenhouse.repository.UserRepository;
import com.greenhouse.util.HashUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User register(String username, String password, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(HashUtil.md5(password));
        u.setEmail(email);
        return userRepository.save(u);
    }

    public Optional<User> verify(String username, String password) {
        return userRepository.findByUsername(username)
                .filter(u -> u.getPasswordHash().equals(HashUtil.md5(password)));
    }
}