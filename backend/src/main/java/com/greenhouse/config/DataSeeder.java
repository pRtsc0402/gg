package com.greenhouse.config;

import com.greenhouse.model.User;
import com.greenhouse.repository.UserRepository;
import com.greenhouse.controller.AuthController;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository userRepository;

    public DataSeeder(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        // Seed a demo user for local testing if not exists
        String demoUser = "demo";
        if (userRepository.findByUsername(demoUser).isEmpty()) {
            User u = new User();
            u.setUsername(demoUser);
            u.setEmail("demo@example.com");
            u.setPasswordHash(AuthController.sha256("demo123"));
            userRepository.save(u);
            System.out.println("[Seed] Created demo user: demo / demo123");
        }
        // Seed an admin user for local testing
        String adminUser = "admin";
        if (userRepository.findByUsername(adminUser).isEmpty()) {
            User u = new User();
            u.setUsername(adminUser);
            u.setEmail("admin@example.com");
            u.setPasswordHash(AuthController.sha256("admin123"));
            u.setIsAdmin(Boolean.TRUE);
            userRepository.save(u);
            System.out.println("[Seed] Created admin user: admin / admin123");
        }
    }
}