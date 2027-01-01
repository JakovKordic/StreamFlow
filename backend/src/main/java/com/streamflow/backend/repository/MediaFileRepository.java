package com.streamflow.backend.repository;

import com.streamflow.backend.media.MediaFile;
import com.streamflow.backend.media.MediaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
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

    List<MediaFile> findAllByMediaStatusAndWorkerLastHeartbeatAtBefore(
            MediaStatus status,
            LocalDateTime cutoff
    );

    List<MediaFile> findAllByMediaStatusAndWorkerLastHeartbeatAtIsNullAndProcessingStartedAtBefore(
            MediaStatus status,
            LocalDateTime cutoff
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
    UPDATE MediaFile mediaFile
    SET mediaFile.workerLastHeartbeatAt = :heartbeatTimestamp
    WHERE mediaFile.id = :mediaFileId
      AND mediaFile.mediaStatus = :processingStatus
    """)
    int updateWorkerHeartbeatIfMediaFileIsProcessing(
            @Param("mediaFileId") Long mediaFileId,
            @Param("processingStatus") MediaStatus processingStatus,
            @Param("heartbeatTimestamp") LocalDateTime heartbeatTimestamp
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
    UPDATE MediaFile mediaFile
    SET mediaFile.mediaStatus = :failedStatus,
        mediaFile.processingStartedAt = null,
        mediaFile.workerLastHeartbeatAt = null
    WHERE mediaFile.id = :mediaFileId
      AND mediaFile.mediaStatus = :processingStatus
      AND mediaFile.workerLastHeartbeatAt < :heartbeatCutoff
    """)
    int markAsFailedIfWorkerHeartbeatExpired(
            @Param("mediaFileId") Long mediaFileId,
            @Param("processingStatus") MediaStatus processingStatus,
            @Param("failedStatus") MediaStatus failedStatus,
            @Param("heartbeatCutoff") LocalDateTime heartbeatCutoff
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
    UPDATE MediaFile mediaFile
    SET mediaFile.mediaStatus = :failedStatus,
        mediaFile.processingStartedAt = null,
        mediaFile.workerLastHeartbeatAt = null
    WHERE mediaFile.id = :mediaFileId
      AND mediaFile.mediaStatus = :processingStatus
      AND mediaFile.workerLastHeartbeatAt IS NULL
      AND mediaFile.processingStartedAt < :processingCutoff
    """)
    int markAsFailedIfJobWasNeverClaimed(
            @Param("mediaFileId") Long mediaFileId,
            @Param("processingStatus") MediaStatus processingStatus,
            @Param("failedStatus") MediaStatus failedStatus,
            @Param("processingCutoff") LocalDateTime processingCutoff
    );
}
