package com.streamflow.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(
        name = "Health",
        description = "Backend service health monitoring"
)
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @Operation(
            summary = "Check backend health",
            description = "Checks whether the StreamFlow backend service is running."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Backend service is healthy."
    )
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "service", "streamflow-backend"
        );
    }
}