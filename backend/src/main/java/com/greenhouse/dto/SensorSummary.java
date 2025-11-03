package com.greenhouse.dto;

public class SensorSummary {
    private Long id;
    private String metric;
    private String unit;

    public SensorSummary(Long id, String metric, String unit) {
        this.id = id;
        this.metric = metric;
        this.unit = unit;
    }

    public Long getId() { return id; }
    public String getMetric() { return metric; }
    public String getUnit() { return unit; }
}