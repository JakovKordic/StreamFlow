package com.streamflow.backend.controller;

import com.streamflow.backend.exception.MediaFileNotFoundException;
import com.streamflow.backend.service.MediaFileService;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.doThrow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;

@WebMvcTest(MediaFileController.class)
class MediaFileControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private MediaFileService mediaFileService;

    @Test
    void shouldReturnAcceptedWhenProcessingStarts() throws Exception {
        mockMvc.perform(post("/api/v1/media/1/process"))
                .andExpect(status().isAccepted());

        verify(mediaFileService).startProcessing(1L);
    }

    @Test
    void shouldReturnNotFoundWhenMediaFileDoesNotExist() throws Exception {
        org.mockito.Mockito.doThrow(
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
}