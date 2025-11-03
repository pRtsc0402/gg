package com.greenhouse.dto;

public class DeviceSummary {
    private Long id;
    private String name;
    private String status;
    private String updatedAt;

    public DeviceSummary(Long id, String name, String status, String updatedAt) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getUpdatedAt() { return updatedAt; }
}