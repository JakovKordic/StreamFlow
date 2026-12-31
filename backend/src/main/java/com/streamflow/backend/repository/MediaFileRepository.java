package com.streamflow.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.streamflow.backend.media.MediaFile;

import java.util.List;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {

    List<MediaFile> findAllByContentTypeStartingWith(String contentTypePrefix);

}
