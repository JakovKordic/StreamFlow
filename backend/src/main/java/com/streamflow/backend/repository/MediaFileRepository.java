package com.streamflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.streamflow.backend.media.MediaStatus;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.streamflow.backend.media.MediaFile;

import java.util.List;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {

    List<MediaFile> findAllByContentTypeStartingWith(String contentTypePrefix);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE MediaFile m
        SET m.mediaStatus = :newStatus
        WHERE m.id = :id
        AND m.mediaStatus = :expectedStatus
        """)
    int updateStatusIfCurrentStatusMatches(
            @Param("id") Long id,
            @Param("expectedStatus") MediaStatus expectedStatus,
            @Param("newStatus") MediaStatus newStatus
    );
}
