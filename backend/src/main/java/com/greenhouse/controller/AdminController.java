package com.greenhouse.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.greenhouse.model.User;
import com.greenhouse.model.Device;
import com.greenhouse.model.Sensor;
import com.greenhouse.repository.DeviceRepository;
import com.greenhouse.repository.SensorRepository;
import com.greenhouse.repository.UserRepository;
import com.greenhouse.util.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;

    public AdminController(UserRepository userRepository, JwtUtil jwtUtil, DeviceRepository deviceRepository, SensorRepository sensorRepository) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
    }

    private boolean isAdmin(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return false;
        try {
            String token = authHeader.substring(7);
            DecodedJWT jwt = jwtUtil.verify(token);
            String username = jwt.getSubject();
            User u = userRepository.findByUsername(username).orElse(null);
            return u != null && Boolean.TRUE.equals(u.getIsAdmin());
        } catch (Exception e) {
            return false;
        }
    }

    @GetMapping("/users")
    public ResponseEntity<?> listUsers(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) return ResponseEntity.status(403).body("forbidden");
        List<User> users = userRepository.findAll();
        List<Map<String, Object>> dto = users.stream().map(u -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("email", u.getEmail());
            m.put("createdAt", u.getCreatedAt() != null ? u.getCreatedAt().toString() : null);
            m.put("isAdmin", Boolean.TRUE.equals(u.getIsAdmin()));
            return m;
        }).collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<?> deleteUser(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                        @PathVariable Long userId) {
        if (!isAdmin(authHeader)) return ResponseEntity.status(403).body("forbidden");
        // 防止删除 admin 账号
        User u = userRepository.findById(userId).orElse(null);
        if (u == null) return ResponseEntity.notFound().build();
        if ("admin".equalsIgnoreCase(u.getUsername())) return ResponseEntity.status(409).body("cannot delete admin");
        userRepository.deleteById(userId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/devices")
    public ResponseEntity<?> listDevices(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) return ResponseEntity.status(403).body("forbidden");
        // Eagerly load zone to avoid LazyInitializationException when open-in-view is disabled
        List<Device> devices = deviceRepository.findAllWithZone();
        List<Map<String, Object>> dto = devices.stream().map(d -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("name", d.getName());
            m.put("model", d.getModel());
            m.put("serialNo", d.getSerialNo());
            m.put("isActive", d.getIsActive());
            // zone info
            com.greenhouse.model.Zone z = d.getZone();
            m.put("zoneId", z != null ? z.getId() : null);
            m.put("zoneName", z != null ? z.getName() : null);
            return m;
        }).collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/sensors")
    public ResponseEntity<?> listSensors(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (!isAdmin(authHeader)) return ResponseEntity.status(403).body("forbidden");
        // Eagerly load device and zone to avoid LazyInitializationException when open-in-view is disabled
        List<Sensor> sensors = sensorRepository.findAllWithDeviceAndZone();
        List<Map<String, Object>> dto = sensors.stream().map(s -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("metric", s.getMetric());
            m.put("unit", s.getUnit());
            m.put("isActive", s.getIsActive());
            Device d = s.getDevice();
            m.put("deviceId", d != null ? d.getId() : null);
            m.put("deviceName", d != null ? d.getName() : null);
            com.greenhouse.model.Zone z = (d != null ? d.getZone() : null);
            m.put("zoneId", z != null ? z.getId() : null);
            m.put("zoneName", z != null ? z.getName() : null);
            return m;
        }).collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(dto);
    }
}