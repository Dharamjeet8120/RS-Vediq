package com.rsvediq.repository;

import com.rsvediq.entity.Media;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MediaRepository extends JpaRepository<Media, Long> {

    /** Metadata only (no image bytes) for the media library list. */
    @Query("select new com.rsvediq.repository.MediaInfo(m.id, m.fileName, m.contentType, m.sizeBytes, m.altText, m.createdAt) "
            + "from Media m where (:q is null or lower(m.fileName) like lower(concat('%', :q, '%'))) order by m.id desc")
    Page<MediaInfo> findInfo(@Param("q") String q, Pageable pageable);

    @Query("select coalesce(sum(m.sizeBytes), 0) from Media m")
    long totalBytes();

    @Query("select new com.rsvediq.repository.MediaInfo(m.id, m.fileName, m.contentType, m.sizeBytes, m.altText, m.createdAt) "
            + "from Media m where m.id in :ids")
    List<MediaInfo> findInfoByIds(@Param("ids") List<Long> ids);
}
