package com.streamflow.backend.controller;

import com.streamflow.backend.dto.MediaFileResponse;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.service.MediaFileService;
import java.io.IOException;
import java.util.List;
import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

    private MediaFileResponse toResponse(MediaFile mediaFile) {
        return new MediaFileResponse(
                mediaFile.getId(),
                mediaFile.getFilename(),
                mediaFile.getContentType(),
                mediaFile.getFileSize(),
                mediaFile.getMediaStatus(),
                mediaFile.getCreatedAt()
        );
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaFileResponse> upload(@RequestParam("file") MultipartFile file) throws IOException {
        MediaFile mediaFile = mediaFileService.upload(file);

        MediaFileResponse mediaFileResponse = toResponse(mediaFile);

        return ResponseEntity.status(HttpStatus.CREATED).body(mediaFileResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MediaFileResponse> getMediaFile(@PathVariable Long id) {
        MediaFile mediaFile = mediaFileService.getMediaFile(id);
        return ResponseEntity.ok(toResponse(mediaFile));
    }

    @GetMapping
    public ResponseEntity<List<MediaFileResponse>> getAllMediaFiles(
            @RequestParam(required = false)
            com.streamflow.backend.media.MediaType type
    ) {
        List<MediaFile> mediaFiles = type == null
                ? mediaFileService.getAllMediaFiles()
                : mediaFileService.getMediaFilesByType(type);

        List<MediaFileResponse> responses = mediaFiles.stream()
                .map(this::toResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<Resource> getMediaFileContent(@PathVariable Long id) {
        MediaFile mediaFile = mediaFileService.getMediaFile(id);
        Path filePath = mediaFileService.getFilePath(id);

        Resource resource = new FileSystemResource(filePath);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(mediaFile.getContentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + mediaFile.getFilename() + "\""
                )
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .body(resource);
    }

    @GetMapping("/{id}/thumbnail")
    public ResponseEntity<Resource> getMediaFileThumbnail(@PathVariable Long id) {
        Path thumbnailPath = mediaFileService.getThumbnailFilePath(id);

        Resource resource = new FileSystemResource(thumbnailPath);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }
}
