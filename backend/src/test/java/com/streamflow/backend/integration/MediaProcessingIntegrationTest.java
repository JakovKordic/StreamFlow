package com.streamflow.backend.integration;

import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import com.streamflow.backend.repository.MediaFileRepository;
import com.streamflow.backend.service.StorageService;
import org.junit.jupiter.api.AfterEach;
import org.springframework.boot.test.context.SpringBootTest;
import com.streamflow.backend.service.MediaFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.core.io.ClassPathResource;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "streamflow.storage.upload-dir=target/integration-test-storage",
        "streamflow.storage.max-file-size=524288000"
})
@AutoConfigureMockMvc
class MediaProcessingIntegrationTest {
    @Autowired
    private MediaFileService mediaFileService;
    @Autowired
    private FfprobeService ffprobeService;
    @Autowired
    private MediaFileRepository mediaFileRepository;
    @Autowired
    private StorageService storageService;
    @Autowired
    private MockMvc mockMvc;

    private Long uploadedMediaFileId;
    private String originalStorageFilename;

    @Test
    void shouldUploadAndProcessMediaFileEndToEnd() throws Exception {
        ClassPathResource videoResource =
                new ClassPathResource("media/test-video.mp4");

        MockMultipartFile file;

        try (InputStream inputStream = videoResource.getInputStream()) {
            file = new MockMultipartFile(
                    "file",
                    "test-video.mp4",
                    "video/mp4",
                    inputStream
            );
        }

        MediaFile uploadedFile = mediaFileService.upload(file);
        uploadedMediaFileId = uploadedFile.getId();
        originalStorageFilename = uploadedFile.getStoragePath();
        MediaFile persistedFile =
                mediaFileService.getMediaFile(uploadedFile.getId());

        assertNotNull(persistedFile);
        assertEquals(MediaStatus.UPLOADED, persistedFile.getMediaStatus());

        Path storedFile = mediaFileService.getFilePath(uploadedFile.getId());

        assertTrue(Files.isRegularFile(storedFile));
        assertEquals(file.getSize(), Files.size(storedFile));

        mediaFileService.startProcessing(uploadedFile.getId());

        MediaFile completedFile =
                waitForStatus(uploadedFile.getId(), MediaStatus.COMPLETED);

        assertEquals(MediaStatus.COMPLETED, completedFile.getMediaStatus());

        Path transcodedFile =
                mediaFileService.getFilePath(completedFile.getId());

        assertTrue(Files.isRegularFile(transcodedFile));
        assertTrue(Files.size(transcodedFile) > 0);

        MediaMetadata metadata = ffprobeService.probeMetadata(transcodedFile);

        assertEquals("h264", metadata.videoCodec());
        assertEquals(1280, metadata.width());
        assertEquals(720, metadata.height());
        assertEquals(5.0, metadata.duration(), 0.1);

        assertNotNull(completedFile.getThumbnailPath());

        Path thumbnailFile =
                storageService.load(completedFile.getThumbnailPath());

        assertTrue(Files.isRegularFile(thumbnailFile));
        assertTrue(Files.size(thumbnailFile) > 0);
    }

    @Test
    void shouldUploadAndProcessAudioFileEndToEnd() throws Exception {
        ClassPathResource audioResource =
                new ClassPathResource("media/test-audio.mp3");

        MockMultipartFile file;

        try (InputStream inputStream = audioResource.getInputStream()) {
            file = new MockMultipartFile(
                    "file",
                    "test-audio.mp3",
                    "audio/mpeg",
                    inputStream
            );
        }

        MediaFile uploadedFile = mediaFileService.upload(file);
        uploadedMediaFileId = uploadedFile.getId();
        originalStorageFilename = uploadedFile.getStoragePath();

        assertEquals(
                MediaStatus.UPLOADED,
                mediaFileService.getMediaFile(uploadedFile.getId()).getMediaStatus()
        );

        mediaFileService.startProcessing(uploadedFile.getId());

        MediaFile completedFile =
                waitForStatus(uploadedFile.getId(), MediaStatus.COMPLETED);

        assertEquals(MediaStatus.COMPLETED, completedFile.getMediaStatus());

        Path transcodedFile =
                mediaFileService.getFilePath(completedFile.getId());

        assertTrue(Files.isRegularFile(transcodedFile));
        assertTrue(Files.size(transcodedFile) > 0);

        MediaMetadata metadata = ffprobeService.probeMetadata(transcodedFile);

        assertEquals("aac", metadata.audioCodec());
        assertEquals(5.0, metadata.duration(), 0.1);
        assertNull(completedFile.getThumbnailPath());
    }

    private MediaFile waitForStatus(Long mediaFileId, MediaStatus expectedStatus)
            throws InterruptedException {

        long timeout = System.currentTimeMillis() + 30_000;

        while (System.currentTimeMillis() < timeout) {
            MediaFile mediaFile = mediaFileService.getMediaFile(mediaFileId);
            MediaStatus currentStatus = mediaFile.getMediaStatus();

            if (currentStatus == expectedStatus) {
                return mediaFile;
            }

            if (currentStatus == MediaStatus.COMPLETED
                    || currentStatus == MediaStatus.FAILED) {
                throw new AssertionError(
                        "Expected status " + expectedStatus
                                + " but got " + currentStatus
                );
            }

            Thread.sleep(100);
        }

        throw new AssertionError(
                "Timed out waiting for status " + expectedStatus
        );
    }

    @AfterEach
    void cleanup() throws IOException {
        if (uploadedMediaFileId == null) {
            return;
        }

        MediaFile mediaFile = mediaFileRepository
                .findById(uploadedMediaFileId)
                .orElse(null);

        if (mediaFile == null) {
            storageService.delete(originalStorageFilename);
            return;
        }

        storageService.delete(mediaFile.getStoragePath());

        if (mediaFile.getThumbnailPath() != null) {
            storageService.delete(mediaFile.getThumbnailPath());
        }

        mediaFileRepository.deleteById(uploadedMediaFileId);

        storageService.delete(originalStorageFilename);

        String filename = mediaFile.getFilename().toLowerCase();

        String transcodedFilename = originalStorageFilename
                + (filename.endsWith(".mp3")
                || filename.endsWith(".wav")
                || filename.endsWith(".ogg")
                ? "-transcoded.m4a"
                : "-transcoded.mp4");

        storageService.delete(transcodedFilename);
    }

    @Test
    void shouldMarkMediaAsFailedWhenTranscodingFails() throws Exception {
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file",
                "invalid-video.mp4",
                "video/mp4",
                "This is not a valid video file.".getBytes()
        );

        MediaFile uploadedFile = mediaFileService.upload(invalidFile);

        uploadedMediaFileId = uploadedFile.getId();
        originalStorageFilename = uploadedFile.getStoragePath();

        mediaFileService.startProcessing(uploadedFile.getId());

        MediaFile failedFile =
                waitForStatus(uploadedFile.getId(), MediaStatus.FAILED);

        assertEquals(MediaStatus.FAILED, failedFile.getMediaStatus());
    }

    @Test
    void shouldReturnTranscodedMediaFileThroughHttp() throws Exception {
        ClassPathResource videoResource =
                new ClassPathResource("media/test-video.mp4");

        MockMultipartFile file;

        try (InputStream inputStream = videoResource.getInputStream()) {
            file = new MockMultipartFile(
                    "file",
                    "test-video.mp4",
                    "video/mp4",
                    inputStream
            );
        }

        MediaFile uploadedFile = mediaFileService.upload(file);
        uploadedMediaFileId = uploadedFile.getId();
        originalStorageFilename = uploadedFile.getStoragePath();

        mediaFileService.startProcessing(uploadedFile.getId());

        MediaFile completedFile =
                waitForStatus(uploadedFile.getId(), MediaStatus.COMPLETED);

        Path transcodedFile = mediaFileService.getFilePath(completedFile.getId());
        byte[] expectedContent = Files.readAllBytes(transcodedFile);

        mockMvc.perform(get("/api/v1/media/{id}/content", uploadedFile.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("video/mp4"))
                .andExpect(content().bytes(expectedContent));
    }
}