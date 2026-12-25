package com.streamflow.backend.media;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;

class MediaFileTest {
    private MediaFile mediaFile;

    @BeforeEach
    void setUp() {
        mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "/uploads/video.mp4"
        );
    }

    @Test
    void newMediaFileShouldHaveUploadedStatus() {
        assertEquals(MediaStatus.UPLOADED, mediaFile.getMediaStatus());
    }
    @Test
    void mediaFileShouldTransitionFromUploadedToProcessing() {
        mediaFile.markAsProcessing();
        assertEquals(MediaStatus.PROCESSING, mediaFile.getMediaStatus());
    }
    @Test
    void mediaFileShouldNotTransitionDirectlyFromUploadedToCompleted() {
        assertThrows(
                IllegalStateException.class,
                () -> mediaFile.markAsCompleted()
        );
    }
    @Test
    void mediaFileShouldTransitionFromProcessingToCompleted() {
        mediaFile.markAsProcessing();
        mediaFile.markAsCompleted();
        assertEquals(MediaStatus.COMPLETED, mediaFile.getMediaStatus());
    }
    @Test
    void mediaFileShouldTransitionFromProcessingToFailed() {
        mediaFile.markAsProcessing();
        mediaFile.markAsFailed();
        assertEquals(MediaStatus.FAILED, mediaFile.getMediaStatus());
    }
    @Test
    void mediaFileShouldNotTransitionDirectlyFromUploadedToFailed() {
        assertThrows(
                IllegalStateException.class,
                () -> mediaFile.markAsFailed()
        );
    }
    @Test
    void mediaFileShouldNotTransitionFromCompletedToProcessing() {
        mediaFile.markAsProcessing();
        mediaFile.markAsCompleted();
        assertThrows(
                IllegalStateException.class,
                () -> mediaFile.markAsProcessing()
        );
    }
    @Test
    void mediaFileShouldNotTransitionFromFailedToProcessing() {
        mediaFile.markAsProcessing();
        mediaFile.markAsFailed();
        assertThrows(
                IllegalStateException.class,
                () -> mediaFile.markAsProcessing()
        );
    }
}