
package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.media.MediaType;
import com.streamflow.backend.service.FfmpegService;
import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.service.MediaFileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class MediaTranscodingJobHandlerTest {

    @TempDir
    Path tempDir;

    private FfmpegService ffmpegService;
    private FfprobeService ffprobeService;
    private MediaFileService mediaFileService;
    private MediaTranscodingJobHandler handler;

    @BeforeEach
    void setUp() {
        ffmpegService = mock(FfmpegService.class);
        ffprobeService = mock(FfprobeService.class);
        mediaFileService = mock(MediaFileService.class);

        handler = new MediaTranscodingJobHandler(
                ffmpegService,
                mediaFileService,
                ffprobeService
        );

        // Worker uspješno osvježava heartbeat prije početka obrade.
        when(mediaFileService.refreshWorkerHeartbeat(anyLong()))
                .thenReturn(true);
    }

    @Test
    void shouldHandleTranscodingJobSuccessfully() throws Exception {
        Path inputFile = Path.of("/tmp/original.webm");
        Path outputFile = Path.of("/tmp/original-transcoded.mp4");
        Path thumbnailFile = Path.of("/tmp/original-thumbnail.jpg");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "vp9",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        when(ffprobeService.probeMetadata(outputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        handler.handle(job);

        verify(mediaFileService).refreshWorkerHeartbeat(1L);
        verify(ffmpegService).transcode(inputFile, outputFile);
        verify(ffmpegService).generateThumbnail(outputFile, thumbnailFile);
        verify(ffprobeService).probeMetadata(outputFile);

        verify(mediaFileService).completeProcessing(
                job.mediaFileId(),
                outputFile,
                thumbnailFile,
                MediaType.VIDEO
        );

        verify(mediaFileService, never()).failProcessing(1L);
        verify(ffprobeService).probeMetadata(inputFile);
    }

    @Test
    void shouldPropagateExceptionWhenFfmpegFails() throws Exception {
        Path inputFile = Path.of("/tmp/original.mp4");
        Path outputFile = Path.of("/tmp/original-transcoded.mp4");
        Path thumbnailFile = Path.of("/tmp/original-thumbnail.jpg");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        doThrow(new IOException("FFmpeg failed"))
                .when(ffmpegService).transcode(inputFile, outputFile);

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        assertThrows(IOException.class, () -> handler.handle(job));

        verify(mediaFileService).refreshWorkerHeartbeat(1L);
        verify(ffmpegService).transcode(inputFile, outputFile);

        verify(ffmpegService, never())
                .generateThumbnail(outputFile, thumbnailFile);

        verify(ffprobeService).probeMetadata(inputFile);
        verify(ffprobeService, never()).probeMetadata(outputFile);

        verify(mediaFileService, never()).completeProcessing(
                job.mediaFileId(),
                outputFile,
                thumbnailFile,
                MediaType.VIDEO
        );

        verify(mediaFileService, never()).failProcessing(1L);
    }

    @Test
    void shouldPropagateExceptionWhenFfprobeFails() throws Exception {
        Path inputFile = Path.of("/tmp/original.mp4");
        Path outputFile = Path.of("/tmp/original-transcoded.mp4");
        Path thumbnailFile = Path.of("/tmp/original-thumbnail.jpg");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        when(ffprobeService.probeMetadata(outputFile))
                .thenThrow(new IOException("Invalid video output"));

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        assertThrows(IOException.class, () -> handler.handle(job));

        verify(mediaFileService).refreshWorkerHeartbeat(1L);
        verify(ffprobeService).probeMetadata(inputFile);
        verify(ffmpegService).transcode(inputFile, outputFile);
        verify(ffmpegService).generateThumbnail(outputFile, thumbnailFile);
        verify(ffprobeService).probeMetadata(outputFile);

        verify(mediaFileService, never()).completeProcessing(
                job.mediaFileId(),
                outputFile,
                thumbnailFile,
                MediaType.VIDEO
        );

        verify(mediaFileService, never()).failProcessing(1L);
    }

    @Test
    void shouldRestoreInterruptFlagWhenProcessingIsInterrupted() throws Exception {
        Path inputFile = Path.of("/tmp/original.mp4");
        Path outputFile = Path.of("/tmp/original-transcoded.mp4");
        Path thumbnailFile = Path.of("/tmp/original-thumbnail.jpg");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        doThrow(new InterruptedException("Processing interrupted"))
                .when(ffmpegService).transcode(inputFile, outputFile);

        try {
            assertThrows(
                    InterruptedException.class,
                    () -> handler.handle(job)
            );

            verify(mediaFileService).refreshWorkerHeartbeat(1L);
            verify(ffmpegService).transcode(inputFile, outputFile);

            verify(ffmpegService, never())
                    .generateThumbnail(outputFile, thumbnailFile);

            verify(ffprobeService).probeMetadata(inputFile);
            verify(ffprobeService, never()).probeMetadata(outputFile);

            verify(mediaFileService, never()).completeProcessing(
                    job.mediaFileId(),
                    outputFile,
                    thumbnailFile,
                    MediaType.VIDEO
            );

            verify(mediaFileService, never()).failProcessing(1L);

            assertTrue(Thread.currentThread().isInterrupted());

        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void shouldHandleAudioTranscodingJobSuccessfully() throws Exception {
        Path inputFile = Path.of("/tmp/original.mp3");
        Path outputFile = Path.of("/tmp/original-transcoded.m4a");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.AUDIO,
                        null,
                        "mp3",
                        null,
                        null,
                        44100,
                        2,
                        5.0
                ));

        when(ffprobeService.probeMetadata(outputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.AUDIO,
                        null,
                        "aac",
                        null,
                        null,
                        44100,
                        2,
                        5.0
                ));

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        handler.handle(job);

        verify(mediaFileService).refreshWorkerHeartbeat(1L);
        verify(ffmpegService).transcodeAudio(inputFile, outputFile);
        verify(ffmpegService, never()).transcode(inputFile, outputFile);
        verify(ffmpegService, never()).generateThumbnail(any(), any());

        verify(ffprobeService).probeMetadata(inputFile);
        verify(ffprobeService).probeMetadata(outputFile);

        verify(mediaFileService).completeProcessing(
                job.mediaFileId(),
                outputFile,
                null,
                MediaType.AUDIO
        );

        verify(mediaFileService, never()).failProcessing(1L);
    }

    @Test
    void shouldDeleteIncompleteOutputAndThumbnailWhenProcessingFails()
            throws Exception {

        Path inputFile = tempDir.resolve("original.mp4");
        Path outputFile = tempDir.resolve("original-transcoded.mp4");
        Path thumbnailFile = tempDir.resolve("original-thumbnail.jpg");

        Files.writeString(inputFile, "original media");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        doAnswer(invocation -> {
            Files.writeString(outputFile, "incomplete video");
            return null;
        }).when(ffmpegService).transcode(inputFile, outputFile);

        doAnswer(invocation -> {
            Files.writeString(thumbnailFile, "incomplete thumbnail");
            return null;
        }).when(ffmpegService).generateThumbnail(outputFile, thumbnailFile);

        when(ffprobeService.probeMetadata(outputFile))
                .thenThrow(new IOException("Invalid video output"));

        MediaTranscodingJob job =
                new MediaTranscodingJob(1L, inputFile.toString());

        assertThrows(IOException.class, () -> handler.handle(job));

        assertTrue(Files.exists(inputFile));
        assertTrue(Files.notExists(outputFile));
        assertTrue(Files.notExists(thumbnailFile));
    }

    @Test
    void shouldPreserveOriginalExceptionWhenCleanupFails() throws Exception {
        Path inputFile = tempDir.resolve("original.mp4");
        Path outputFile = tempDir.resolve("original-transcoded.mp4");

        Files.writeString(inputFile, "original media");

        when(mediaFileService.getFilePath(1L)).thenReturn(inputFile);

        when(ffprobeService.probeMetadata(inputFile))
                .thenReturn(new MediaMetadata(
                        MediaType.VIDEO,
                        "h264",
                        null,
                        1280,
                        720,
                        null,
                        null,
                        5.0
                ));

        IOException originalException = new IOException("FFmpeg failed");

        doAnswer(invocation -> {
            Files.writeString(outputFile, "incomplete video");
            throw originalException;
        }).when(ffmpegService).transcode(inputFile, outputFile);

        IOException thrownException = assertThrows(
                IOException.class,
                () -> handler.handle(
                        new MediaTranscodingJob(1L, inputFile.toString())
                )
        );

        assertTrue(thrownException == originalException);
        assertTrue(Files.exists(inputFile));
    }
}