package com.streamflow.backend.controller;

import com.streamflow.backend.exception.StoredFileNotFoundException;
import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.service.MediaFileService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.doThrow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.junit.jupiter.api.io.TempDir;

import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(MediaFileController.class)
class MediaFileControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private MediaFileService mediaFileService;
    @TempDir
    Path tempDir;

    @Test
    void shouldReturnAcceptedWhenProcessingStarts() throws Exception {
        mockMvc.perform(post("/api/v1/media/1/process"))
                .andExpect(status().isAccepted());

        verify(mediaFileService).startProcessing(1L);
    }

    @Test
    void shouldReturnNotFoundWhenMediaFileDoesNotExist() throws Exception {
        doThrow(
                new MediaFileNotFoundException("Media file not found with id: 999")
        ).when(mediaFileService).startProcessing(999L);

        mockMvc.perform(post("/api/v1/media/999/process"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Media file not found with id: 999"));
    }

    @Test
    void shouldReturnConflictWhenMediaFileIsNotInUploadedState() throws Exception {
        doThrow(new IllegalStateException(
                "Media file must be UPLOADED before processing."
        )).when(mediaFileService).startProcessing(1L);

        mockMvc.perform(post("/api/v1/media/1/process"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Media file must be UPLOADED before processing."));
    }

    @Test
    void shouldReturnCreatedWhenFileIsUploaded() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "video.mp4",
                "video/mp4",
                "test video content".getBytes()
        );

        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                19L,
                "generated-uuid"
        );

        when(mediaFileService.upload(any(MultipartFile.class)))
                .thenReturn(mediaFile);
        mockMvc.perform(
                multipart("/api/v1/media")
                        .file(file)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename").value("video.mp4"))
                .andExpect(jsonPath("$.contentType").value("video/mp4"))
                .andExpect(jsonPath("$.fileSize").value(19))
                .andExpect(jsonPath("$.mediaStatus").value("UPLOADED"));
    }

    @Test
    void shouldReturnBadRequestWhenFileTypeIsUnsupported() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        doThrow(new IllegalArgumentException("Unsupported file type."))
                .when(mediaFileService).upload(any(MultipartFile.class));
        mockMvc.perform(
                multipart("/api/v1/media")
                        .file(file)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unsupported file type."));
    }

    @Test
    void shouldReturnMediaFileWhenItExists() throws Exception {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileService.getMediaFile(1L))
                .thenReturn(mediaFile);

        mockMvc.perform(get("/api/v1/media/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("video.mp4"))
                .andExpect(jsonPath("$.contentType").value("video/mp4"))
                .andExpect(jsonPath("$.fileSize").value(1024))
                .andExpect(jsonPath("$.mediaStatus").value("UPLOADED"));
    }

    @Test
    void shouldReturnNotFoundWhenRetrievingNonexistentMediaFile() throws Exception {
        when(mediaFileService.getMediaFile(999L))
                .thenThrow(new MediaFileNotFoundException(
                        "Media file not found with id: 999"
                ));

        mockMvc.perform(get("/api/v1/media/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Media file not found with id: 999"));
    }

    @Test
    void shouldReturnAllMediaFiles() throws Exception {
        MediaFile firstFile = new MediaFile(
                "video1.mp4", "video/mp4", 1024L, "uuid-1"
        );
        MediaFile secondFile = new MediaFile(
                "video2.mp4", "video/mp4", 2048L, "uuid-2"
        );

        when(mediaFileService.getAllMediaFiles())
                .thenReturn(List.of(firstFile, secondFile));

        mockMvc.perform(get("/api/v1/media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value("video1.mp4"))
                .andExpect(jsonPath("$[0].contentType").value("video/mp4"))
                .andExpect(jsonPath("$[0].fileSize").value(1024))
                .andExpect(jsonPath("$[0].mediaStatus").value("UPLOADED"))
                .andExpect(jsonPath("$[1].filename").value("video2.mp4"))
                .andExpect(jsonPath("$[1].contentType").value("video/mp4"))
                .andExpect(jsonPath("$[1].fileSize").value(2048))
                .andExpect(jsonPath("$[1].mediaStatus").value("UPLOADED"));
    }

    @Test
    void shouldReturnEmptyListWhenNoMediaFilesExist() throws Exception {
        when(mediaFileService.getAllMediaFiles())
                .thenReturn(List.of());
        mockMvc.perform(get("/api/v1/media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldReturnMediaFileContent() throws Exception {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                19L,
                "generated-uuid"
        );

        Path filePath = tempDir.resolve("generated-uuid");
        Files.writeString(filePath, "test video content");

        when(mediaFileService.getMediaFile(1L))
                .thenReturn(mediaFile);

        when(mediaFileService.getFilePath(1L))
                .thenReturn(filePath);

        mockMvc.perform(get("/api/v1/media/1/content"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("video/mp4"))
                .andExpect(content().string("test video content"))
                .andExpect(header().string(
                        "Content-Disposition",
                        "inline; filename=\"video.mp4\""
                ));
    }

    @Test
    void shouldReturnPartialMediaFileContent() throws Exception {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                18L,
                "generated-uuid"
        );

        Path filePath = tempDir.resolve("generated-uuid");
        Files.writeString(filePath, "test video content");

        when(mediaFileService.getMediaFile(1L))
                .thenReturn(mediaFile);

        when(mediaFileService.getFilePath(1L))
                .thenReturn(filePath);

        mockMvc.perform(get("/api/v1/media/1/content")
                        .header(HttpHeaders.RANGE, "bytes=0-4"))
                .andExpect(status().isPartialContent())
                .andExpect(content().contentType("video/mp4"))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_RANGE,
                        "bytes 0-4/18"
                ))
                .andExpect(header().string(
                        HttpHeaders.ACCEPT_RANGES,
                        "bytes"
                ))
                .andExpect(content().bytes("test ".getBytes()));
    }

    @Test
    void shouldReturnNotFoundWhenRetrievingContentOfNonexistentMediaFile() throws Exception {
        when(mediaFileService.getMediaFile(999L))
                .thenThrow(new MediaFileNotFoundException(
                        "Media file not found with id: 999"
                ));

        mockMvc.perform(get("/api/v1/media/999/content"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Media file not found with id: 999"));
    }

    @Test
    void shouldReturnNotFoundWhenStoredFileDoesNotExist() throws Exception {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "generated-uuid"
        );

        when(mediaFileService.getMediaFile(1L))
                .thenReturn(mediaFile);

        when(mediaFileService.getFilePath(1L))
                .thenThrow(new StoredFileNotFoundException("Stored file not found."));

        mockMvc.perform(get("/api/v1/media/1/content"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Stored file not found."));
    }

    @Test
    void shouldReturnMediaFileThumbnail() throws Exception {
        Path thumbnailPath = tempDir.resolve("thumbnail.jpg");
        byte[] imageContent = "test thumbnail content".getBytes();
        Files.write(thumbnailPath, imageContent);

        when(mediaFileService.getThumbnailFilePath(1L))
                .thenReturn(thumbnailPath);

        mockMvc.perform(get("/api/v1/media/1/thumbnail"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(imageContent));
    }

    @Test
    void shouldReturnNotFoundWhenRetrievingThumbnailOfNonexistentMediaFile() throws Exception {
        when(mediaFileService.getThumbnailFilePath(999L))
                .thenThrow(new MediaFileNotFoundException(
                        "Media file not found with id: 999"
                ));

        mockMvc.perform(get("/api/v1/media/999/thumbnail"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Media file not found with id: 999"));
    }

    @Test
    void shouldReturnNotFoundWhenThumbnailDoesNotExist() throws Exception {
        when(mediaFileService.getThumbnailFilePath(1L))
                .thenThrow(new StoredFileNotFoundException(
                        "Thumbnail not found for media file: 1"
                ));

        mockMvc.perform(get("/api/v1/media/1/thumbnail"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Thumbnail not found for media file: 1"));
    }

    @Test
    void shouldReturnOnlyAudioFiles() throws Exception {
        MediaFile audioFile = new MediaFile(
                "audio.m4a",
                "audio/mp4",
                1024L,
                "uuid-audio"
        );

        when(mediaFileService.getMediaFilesByType(
                com.streamflow.backend.media.MediaType.AUDIO
        )).thenReturn(List.of(audioFile));

        mockMvc.perform(get("/api/v1/media")
                        .param("type", "AUDIO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].filename").value("audio.m4a"))
                .andExpect(jsonPath("$[0].contentType").value("audio/mp4"));

        verify(mediaFileService).getMediaFilesByType(
                com.streamflow.backend.media.MediaType.AUDIO
        );
    }

    @Test
    void shouldReturnOnlyVideoFiles() throws Exception {
        MediaFile videoFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                2048L,
                "uuid-video"
        );

        when(mediaFileService.getMediaFilesByType(
                com.streamflow.backend.media.MediaType.VIDEO
        )).thenReturn(List.of(videoFile));

        mockMvc.perform(get("/api/v1/media")
                        .param("type", "VIDEO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].filename").value("video.mp4"))
                .andExpect(jsonPath("$[0].contentType").value("video/mp4"));

        verify(mediaFileService).getMediaFilesByType(
                com.streamflow.backend.media.MediaType.VIDEO
        );
    }
}