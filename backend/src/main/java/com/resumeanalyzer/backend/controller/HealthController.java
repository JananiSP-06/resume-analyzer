package com.resumeanalyzer.backend.controller;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;

    public HealthController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("status", "UP");
        status.put("service", "resume-analyzer-backend");

        try {
            mongoTemplate.getDb().listCollectionNames().first();
            status.put("mongo", "CONNECTED");
        } catch (Exception e) {
            status.put("mongo", "DISCONNECTED");
            status.put("mongoError", e.getMessage());
        }

        return status;
    }
}
