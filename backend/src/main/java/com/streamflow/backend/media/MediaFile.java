package com.streamflow.backend.media;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "media_files")
public class MediaFile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "filename", nullable = false, length = 255)
    private String filename;
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;
    @Column(name = "file_size", nullable = false)
    private Long fileSize;
    @Column(name = "media_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private MediaStatus mediaStatus;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "storage_path", nullable = false, length = 1024)
    private String storagePath;
    @Column(name = "thumbnail_path", nullable = true, length = 1024)
    private String thumbnailPath;
    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;
    @Column(name = "worker_last_heartbeat_at")
    private LocalDateTime workerLastHeartbeatAt;

    protected MediaFile() {}
    public MediaFile(String filename, String contentType, Long fileSize, String storagePath) {
        this.filename = filename;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.mediaStatus = MediaStatus.UPLOADED;
        this.storagePath = storagePath;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void markAsProcessing() {
        if (this.mediaStatus == MediaStatus.UPLOADED) {
            this.mediaStatus = MediaStatus.PROCESSING;
            this.processingStartedAt = LocalDateTime.now();
            this.workerLastHeartbeatAt = null;
        } else {
            throw new IllegalStateException(
                    "Media file must be UPLOADED before processing."
            );
        }
    }
    public void markAsCompleted(){
        if (this.mediaStatus == MediaStatus.PROCESSING){
            this.mediaStatus = MediaStatus.COMPLETED;
            this.processingStartedAt = null;
            this.workerLastHeartbeatAt = null;
        }
        else {
            throw new IllegalStateException("Media file must be PROCESSING before it's completed.");
        }
    }
    public void markAsFailed(){
        if (this.mediaStatus == MediaStatus.PROCESSING){
            this.mediaStatus = MediaStatus.FAILED;
            this.processingStartedAt = null;
            this.workerLastHeartbeatAt = null;
        }
        else {
            throw new IllegalStateException("Media file must be PROCESSING before it fails.");
        }
    }
    public void updateAfterTranscoding(
            String filename,
            String contentType,
            Long fileSize,
            String storagePath,
            String thumbnailPath
    ) {
        this.filename = filename;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.storagePath = storagePath;
        this.thumbnailPath = thumbnailPath;
    }

    public Long getId() { return id; }
    public String getFilename() { return filename; }
    public String getContentType() { return contentType; }
    public Long getFileSize() { return fileSize; }
    public MediaStatus getMediaStatus() { return mediaStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getStoragePath() { return storagePath; }
    public String getThumbnailPath() { return thumbnailPath; }
    public LocalDateTime getProcessingStartedAt() { return processingStartedAt; }
    public LocalDateTime getWorkerLastHeartbeatAt() { return workerLastHeartbeatAt; }
}