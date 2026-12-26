package com.streamflow.backend.controller;

import com.streamflow.backend.service.MediaFileService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1/media")
public class MediaFileController {
    private final MediaFileService mediaFileService;

    public MediaFileController(MediaFileService mediaFileService) {
        this.mediaFileService = mediaFileService;
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<Void> startProcessing(@PathVariable Long id) {
        mediaFileService.startProcessing(id);
        return ResponseEntity.accepted().build();
    }
}
