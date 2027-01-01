package com.streamflow.backend.repository;

import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MediaFileRepositoryTest {
    @Autowired
    private MediaFileRepository mediaFileRepository;
    @Autowired
    private EntityManager entityManager;
    @Test
    void shouldSaveAndRetrieveMediaFile() {
        MediaFile mediaFile = new MediaFile(
                "video.mp4",
                "video/mp4",
                1024L,
                "/uploads/video.mp4"
        );

        MediaFile savedMediaFile = mediaFileRepository.save(mediaFile);
        entityManager.flush();
        entityManager.clear();

        assertTrue(savedMediaFile.getId() != null);
        assertEquals("video.mp4", savedMediaFile.getFilename());
        assertEquals(MediaStatus.UPLOADED, savedMediaFile.getMediaStatus());

        var retrievedMediaFile = mediaFileRepository.findById(savedMediaFile.getId());

        assertTrue(retrievedMediaFile.isPresent());
        assertEquals("video.mp4", retrievedMediaFile.get().getFilename());
    }
}