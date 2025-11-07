package com.greenhouse.dto;

import java.time.LocalDateTime;

public class LatestMetricDto {
    private String metric;
    private Double value;
    private LocalDateTime ts;

    public LatestMetricDto(String metric, Double value, LocalDateTime ts) {
        this.metric = metric;
        this.value = value;
        this.ts = ts;
    }

    public String getMetric() { return metric; }
    public Double getValue() { return value; }
    public LocalDateTime getTs() { return ts; }
}