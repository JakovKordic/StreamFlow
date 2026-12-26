package com.streamflow.backend.service;


import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.repository.MediaFileRepository;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MediaFileServiceTest {
    @Mock
    private MediaFileRepository mediaFileRepository;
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

        when(mediaFileRepository.findById(1L))
                .thenReturn(Optional.of(mediaFile));

        mediaFileService.startProcessing(1L);

        assertEquals(MediaStatus.PROCESSING, mediaFile.getMediaStatus());

        verify(mediaFileRepository).findById(1L);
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
}
