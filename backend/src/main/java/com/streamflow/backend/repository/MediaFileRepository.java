package com.streamflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.streamflow.backend.media.MediaFile;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
}
