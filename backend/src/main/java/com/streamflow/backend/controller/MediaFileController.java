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
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.Parameter;

@Tag(
        name = "Media",
        description = "Upload, retrieval and processing of audio and video files"
)
@RestController
@RequestMapping("/api/v1/media")
public class MediaFileController {
    private final MediaFileService mediaFileService;

    public MediaFileController(MediaFileService mediaFileService) {
        this.mediaFileService = mediaFileService;
    }

    @Operation(
            summary = "Start media processing",
            description = "Publishes a processing job for the specified media file."
    )
    @ApiResponse(
            responseCode = "202",
            description = "Processing job successfully accepted."
    )
    @ApiResponse(
            responseCode = "404",
            description = "Media file with the specified ID was not found."
    )
    @ApiResponse(
            responseCode = "409",
            description = "Media file cannot be processed in its current state."
    )
    @PostMapping("/{id}/process")
    public ResponseEntity<Void> startProcessing(
            @Parameter(description = "Unique identifier of the media file.", example = "1")
            @PathVariable Long id
    ) {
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

    @Operation(
            summary = "Upload a media file",
            description = "Uploads an audio or video file and stores it for later processing."
    )
    @ApiResponse(
            responseCode = "201",
            description = "Media file successfully uploaded."
    )
    @ApiResponse(
            responseCode = "400",
            description = "Invalid file or unsupported media format."
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaFileResponse> upload(@RequestParam("file") MultipartFile file) throws IOException {
        MediaFile mediaFile = mediaFileService.upload(file);

        MediaFileResponse mediaFileResponse = toResponse(mediaFile);

        return ResponseEntity.status(HttpStatus.CREATED).body(mediaFileResponse);
    }

    @Operation(
            summary = "Get media file",
            description = "Retrieves metadata for a media file by its ID."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Media file successfully retrieved."
    )
    @ApiResponse(
            responseCode = "404",
            description = "Media file with the specified ID was not found."
    )
    @GetMapping("/{id}")
    public ResponseEntity<MediaFileResponse> getMediaFile(
            @Parameter(description = "Unique identifier of the media file.", example = "1")
            @PathVariable Long id
    ) {
        MediaFile mediaFile = mediaFileService.getMediaFile(id);
        return ResponseEntity.ok(toResponse(mediaFile));
    }

    @Operation(
            summary = "Get all media files",
            description = "Retrieves all uploaded media files, optionally filtered by media type."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Media files successfully retrieved."
    )
    @GetMapping
    public ResponseEntity<List<MediaFileResponse>> getAllMediaFiles(
            @Parameter(
                    description = "Optional filter by media type.",
                    example = "VIDEO"
            )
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

    @Operation(
            summary = "Get media file content",
            description = "Streams the original media file content. Supports HTTP byte-range requests."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Media file content successfully retrieved."
    )
    @ApiResponse(
            responseCode = "404",
            description = "Media file or stored file was not found."
    )
    @GetMapping("/{id}/content")
    public ResponseEntity<Resource> getMediaFileContent(
            @Parameter(description = "Unique identifier of the media file.", example = "1")
            @PathVariable Long id
    ) {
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

    @Operation(
            summary = "Get media thumbnail",
            description = "Retrieves the JPEG thumbnail generated for a video file."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Thumbnail successfully retrieved."
    )
    @ApiResponse(
            responseCode = "404",
            description = "Media file or thumbnail was not found."
    )
    @GetMapping("/{id}/thumbnail")
    public ResponseEntity<Resource> getMediaFileThumbnail(
            @Parameter(description = "Unique identifier of the media file.", example = "1")
            @PathVariable Long id
    ) {
        Path thumbnailPath = mediaFileService.getThumbnailFilePath(id);

        Resource resource = new FileSystemResource(thumbnailPath);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    }
}
