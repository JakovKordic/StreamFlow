package com.streamflow.backend.kafka;

import com.streamflow.backend.kafka.dto.MediaTranscodingJob;
import com.streamflow.backend.media.MediaMetadata;
import com.streamflow.backend.service.FfmpegService;
import com.streamflow.backend.service.FfprobeService;
import com.streamflow.backend.service.MediaFileService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.never;

public class MediaTranscodingJobHandlerTest {
    @Test
    void shouldHandleTranscodingJobSuccessfully() throws Exception {
        FfmpegService ffmpegService = mock(FfmpegService.class);
        FfprobeService ffprobeService = mock(FfprobeService.class);
        MediaFileService mediaFileService = mock(MediaFileService.class);

        MediaTranscodingJobHandler handler = new MediaTranscodingJobHandler(
                ffmpegService,
                mediaFileService,
                ffprobeService
        );

        Path inputFile = Path.of("/tmp/original.mp4");

        when(mediaFileService.getFilePath(1L))
                .thenReturn(inputFile);

        Path outputFile = Path.of("/tmp/original-transcoded.mp4");

        when(ffprobeService.probeMetadata(outputFile))
                .thenReturn(new MediaMetadata("h264", 1280, 720, 5.0));

        MediaTranscodingJob job = new MediaTranscodingJob(
                1L,
                inputFile.toString()
        );

        handler.handle(job);

        verify(ffmpegService).transcode(inputFile, outputFile);
        verify(ffprobeService).probeMetadata(outputFile);
        verify(mediaFileService).completeProcessing(1L, outputFile);
    }

    @Test
    void shouldMarkMediaAsFailedWhenFfmpegFails() throws Exception {
        FfmpegService ffmpegService = mock(FfmpegService.class);
        FfprobeService ffprobeService = mock(FfprobeService.class);
        MediaFileService mediaFileService = mock(MediaFileService.class);

        MediaTranscodingJobHandler handler = new MediaTranscodingJobHandler(
                ffmpegService,
                mediaFileService,
                ffprobeService
        );

        Path inputFile = Path.of("/tmp/original.mp4");

        when(mediaFileService.getFilePath(1L))
                .thenReturn(inputFile);

        Path outputFile = Path.of("/tmp/original-transcoded.mp4");

        MediaTranscodingJob job = new MediaTranscodingJob(
                1L,
                inputFile.toString()
        );

        doThrow(new IOException("FFmpeg failed"))
                .when(ffmpegService).transcode(inputFile, outputFile);

        assertThrows(IOException.class, () -> handler.handle(job));

        verify(mediaFileService, never()).failProcessing(1L);
        verifyNoInteractions(ffprobeService);
        verify(mediaFileService, never()).completeProcessing(1L, outputFile);
    }

    @Test
    void shouldMarkMediaAsFailedWhenFfprobeFails() throws Exception {
        FfmpegService ffmpegService = mock(FfmpegService.class);
        FfprobeService ffprobeService = mock(FfprobeService.class);
        MediaFileService mediaFileService = mock(MediaFileService.class);

        MediaTranscodingJobHandler handler = new MediaTranscodingJobHandler(
                ffmpegService,
                mediaFileService,
                ffprobeService
        );

        Path inputFile = Path.of("/tmp/original.mp4");

        when(mediaFileService.getFilePath(1L))
                .thenReturn(inputFile);

        Path outputFile = Path.of("/tmp/original-transcoded.mp4");

        MediaTranscodingJob job = new MediaTranscodingJob(
                1L,
                inputFile.toString()
        );

        when(ffprobeService.probeMetadata(outputFile))
                .thenThrow(new IOException("Invalid video output"));

        assertThrows(IOException.class, () -> handler.handle(job));

        verify(ffmpegService).transcode(inputFile, outputFile);
        verify(mediaFileService, never()).failProcessing(1L);
        verify(mediaFileService, never()).completeProcessing(1L, outputFile);
    }

    @Test
    void shouldMarkMediaAsFailedWhenProcessingIsInterrupted() throws Exception {
        FfmpegService ffmpegService = mock(FfmpegService.class);
        FfprobeService ffprobeService = mock(FfprobeService.class);
        MediaFileService mediaFileService = mock(MediaFileService.class);

        MediaTranscodingJobHandler handler = new MediaTranscodingJobHandler(
                ffmpegService,
                mediaFileService,
                ffprobeService
        );

        Path inputFile = Path.of("/tmp/original.mp4");

        when(mediaFileService.getFilePath(1L))
                .thenReturn(inputFile);

        Path outputFile = Path.of("/tmp/original-transcoded.mp4");

        MediaTranscodingJob job = new MediaTranscodingJob(
                1L,
                inputFile.toString()
        );

        doThrow(new InterruptedException("Processing interrupted"))
                .when(ffmpegService).transcode(inputFile, outputFile);

        try {
            assertThrows(
                    InterruptedException.class,
                    () -> handler.handle(job)
            );

            verify(mediaFileService, never()).failProcessing(1L);
            verifyNoInteractions(ffprobeService);
            verify(mediaFileService, never())
                    .completeProcessing(1L, outputFile);

            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
