package com.streamflow.backend.service;

import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.exception.StoredFileNotFoundException;
import com.streamflow.backend.kafka.MediaTranscodingJobProducer;
import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaType;
import com.streamflow.backend.repository.MediaFileRepository;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import com.streamflow.backend.config.StorageProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.streamflow.backend.kafka.MediaTranscodingJobProducer;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class MediaFileServiceTest {
    @Mock
    private MediaFileRepository mediaFileRepository;
    @Mock
    private StorageProperties storageProperties;
    @Mock
    private StorageService storageService;
    @Mock
    private MediaTranscodingJobProducer mediaTranscodingJobProducer;
    @InjectMocks
    private MediaFileService mediaFileService;
    @Test
    void shouldStartProcessingMediaFile() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "/uploads/video.mp4"
        );
        ReflectionTestUtils.setField(mediaFile, "id", 1L);

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        TransactionSynchronizationManager.initSynchronization();

        try {
            mediaFileService.startProcessing(1L);

            assertEquals(MediaStatus.PROCESSING, mediaFile.getMediaStatus());
            verify(mediaFileRepository).findById(1L);
            verify(mediaTranscodingJobProducer, never()).sendJob(any());

            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager.getSynchronizations()) {
                synchronization.afterCommit();
            }

            verify(mediaTranscodingJobProducer).sendJob(
                    new MediaTranscodingJob(1L, "/uploads/video.mp4")
            );
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
    @Test
    void shouldThrowExceptionWhenMediaFileDoesNotExist() {
        when(mediaFileRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                MediaFileNotFoundException.class,
                () -> mediaFileService.startProcessing(999L)
        );
    }
    @Test
    void shouldNotStartProcessingWhenMediaFileIsNotUploaded() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "/uploads/video.mp4"
        );

        mediaFile.markAsProcessing();
        mediaFile.markAsCompleted();

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        assertThrows(
                IllegalStateException.class,
                () -> mediaFileService.startProcessing(1L)
        );
    }
    @Test
    void shouldUploadFileSuccessfully() throws IOException {
        when(storageProperties.getMaxFileSize())
                .thenReturn(500L * 1024 * 1024);

        byte[] content = "test video content".getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                content
        );
        when(storageService.store(file))
                .thenReturn("generated-uuid");

        when(mediaFileRepository.save(any(MediaFile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MediaFile uploadedFile = mediaFileService.upload(file);

        assertEquals("video.mp4", uploadedFile.getFilename());
        assertEquals(MediaStatus.UPLOADED, uploadedFile.getMediaStatus());
        assertEquals("generated-uuid", uploadedFile.getStoragePath());

        verify(storageService).store(file);
        verify(mediaFileRepository).save(any(MediaFile.class));
    }

    @Test
    void shouldReturnMediaFileWhenItExists() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        MediaFile result = mediaFileService.getMediaFile(1L);

        assertEquals("video.mp4", result.getFilename());
        assertEquals(MediaStatus.UPLOADED, result.getMediaStatus());

        verify(mediaFileRepository).findById(1L);
    }

    @Test
    void shouldThrowExceptionWhenRetrievingNonexistentMediaFile() {
        when(mediaFileRepository.findById(999L))
                .thenReturn(Optional.empty());

        MediaFileNotFoundException exception = assertThrows(
                MediaFileNotFoundException.class,
                () -> mediaFileService.getMediaFile(999L)
        );

        assertEquals(
                "Media file not found with id: 999",
                exception.getMessage()
        );

        verify(mediaFileRepository).findById(999L);
    }

    @Test
    void shouldReturnAllMediaFiles() {
        MediaFile firstFile = new MediaFile(
                "video1.mp4",
                "video/mp4",
                1024L,
                "uuid-1"
        );
        MediaFile secondFile = new MediaFile(
                "video2.mp4",
                "video/mp4",
                2048L,
                "uuid-2"
        );
        List<MediaFile> expected = List.of(firstFile, secondFile);

        when(mediaFileRepository.findAll()).thenReturn(expected);
        List<MediaFile> result = mediaFileService.getAllMediaFiles();

        assertEquals(2, result.size());
        assertEquals(firstFile, result.get(0));

        assertEquals(secondFile, result.get(1));
        verify(mediaFileRepository).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoMediaFilesExist() {
        when(mediaFileRepository.findAll()).thenReturn(List.of());

        List<MediaFile> result = mediaFileService.getAllMediaFiles();

        assertTrue(result.isEmpty());

        verify(mediaFileRepository).findAll();
    }

    @Test
    void shouldRejectEmptyFile() throws IOException {
        byte[] content = new byte[0];
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                content
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mediaFileService.upload(file)
        );

        verify(storageService, never()).store(file);
    }

    @Test
    void shouldRejectFileExceedingMaxSize() throws IOException {
        byte[] content = new byte[501];
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                content
        );

        when(storageProperties.getMaxFileSize())
                .thenReturn(500L);

        assertThrows(
                IllegalArgumentException.class,
                () -> mediaFileService.upload(file)
        );

        verify(storageService, never()).store(file);
    }

    @Test
    void shouldRejectUnsupportedFileType() throws IOException {
        byte[] content = "test PDF content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                "application/pdf",
                content
        );

        when(storageProperties.getMaxFileSize())
                .thenReturn(500L);

        assertThrows(
                IllegalArgumentException.class,
                () -> mediaFileService.upload(file)
        );

        verify(storageService, never()).store(file);
    }

    @Test
    void shouldDeleteStoredFileWhenDatabaseSaveFails() throws IOException {
        when(storageProperties.getMaxFileSize())
                .thenReturn(500L * 1024 * 1024);

        byte[] content = "test video content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                content
        );

        when(storageService.store(file))
                .thenReturn("generated-uuid");

        when(mediaFileRepository.save(any(MediaFile.class)))
                .thenThrow(new RuntimeException("Database error"));

        assertThrows(
                RuntimeException.class,
                () -> mediaFileService.upload(file)
        );

        verify(storageService).delete("generated-uuid");
    }

    @Test
    void shouldPreserveDatabaseExceptionWhenFileCleanupFails() throws IOException {
        when(storageProperties.getMaxFileSize())
                .thenReturn(500L * 1024 * 1024);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                "test video content".getBytes()
        );

        when(storageService.store(file))
                .thenReturn("generated-uuid");
        RuntimeException databaseException =
                new RuntimeException("Database error");
        when(mediaFileRepository.save(any(MediaFile.class)))
                .thenThrow(databaseException);
        IOException cleanupException =
                new IOException("Could not delete stored file");

        doThrow(cleanupException)
                .when(storageService).delete("generated-uuid");
        RuntimeException thrownException = assertThrows(
                RuntimeException.class,
                () -> mediaFileService.upload(file)
        );

        assertEquals(databaseException, thrownException);
        assertEquals(
                1,
                thrownException.getSuppressed().length
        );
        assertEquals(
                cleanupException,
                thrownException.getSuppressed()[0]
        );
        verify(storageService).delete("generated-uuid");
    }

    @Test
    void shouldReturnFilePathWhenMediaFileExists() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        Path expectedPath = Path.of("/uploads/generated-uuid");

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        when(storageService.load("generated-uuid"))
                .thenReturn(expectedPath);

        Path result = mediaFileService.getFilePath(1L);

        assertEquals(expectedPath, result);

        verify(mediaFileRepository).findById(1L);
        verify(storageService).load("generated-uuid");
    }

    @Test
    void shouldThrowExceptionWhenGettingPathForNonexistentMediaFile() {
        when(mediaFileRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                MediaFileNotFoundException.class,
                () -> mediaFileService.getFilePath(999L)
        );

        verify(mediaFileRepository).findById(999L);
        verify(storageService, never()).load(anyString());
    }

    @Test
    void shouldThrowExceptionWhenStoredFileDoesNotExist() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        when(storageService.load("generated-uuid"))
                .thenThrow(new StoredFileNotFoundException("Stored file not found."));

        assertThrows(
                StoredFileNotFoundException.class,
                () -> mediaFileService.getFilePath(1L)
        );

        verify(mediaFileRepository).findById(1L);
        verify(storageService).load("generated-uuid");
    }

    @Test
    void shouldReturnOnlyAudioFiles() {
        MediaFile audioFile = new MediaFile(
                "audio.m4a",
                "audio/mpeg",
                1024L,
                "generated-uuid"
        );

        MediaFile videoFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileRepository.findAllByContentTypeStartingWith("audio/"))
                .thenReturn(List.of(audioFile));

        List<MediaFile> mediaFiles =
                mediaFileService.getMediaFilesByType(MediaType.AUDIO);

        assertEquals(1, mediaFiles.size());
        assertEquals(audioFile, mediaFiles.get(0));

        verify(mediaFileRepository)
                .findAllByContentTypeStartingWith("audio/");
    }

    @Test
    void shouldReturnOnlyVideoFiles() {
        MediaFile videoFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileRepository.findAllByContentTypeStartingWith("video/"))
                .thenReturn(List.of(videoFile));

        List<MediaFile> mediaFiles =
                mediaFileService.getMediaFilesByType(MediaType.VIDEO);

        assertEquals(1, mediaFiles.size());
        assertEquals(videoFile, mediaFiles.get(0));

        verify(mediaFileRepository)
                .findAllByContentTypeStartingWith("video/");
    }
}
