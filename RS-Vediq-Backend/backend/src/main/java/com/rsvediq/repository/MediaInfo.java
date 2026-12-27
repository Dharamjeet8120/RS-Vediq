package com.rsvediq.repository;

import java.time.LocalDateTime;

/** Image metadata without the bytes. */
public record MediaInfo(Long id, String fileName, String contentType, long sizeBytes, String altText, LocalDateTime createdAt) {

    public String getUrl() {
        return "/media/" + id + "/" + fileName;
    }
}
