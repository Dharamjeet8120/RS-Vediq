package com.rsvediq.controller;

import com.rsvediq.entity.Media;
import com.rsvediq.service.MediaService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/** Serves stored images: /media/{id}/{file-name}. Images never change, so browsers may cache them for a year. */
@RestController
public class MediaFileController {

    private final MediaService media;

    public MediaFileController(MediaService media) {
        this.media = media;
    }

    @GetMapping("/media/{id}/{name:.+}")
    public ResponseEntity<byte[]> file(@PathVariable Long id, @PathVariable String name,
                                       @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        String etag = "\"m" + id + "\"";
        CacheControl cc = CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable();
        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(cc).build();
        }
        Media m = media.get(id);
        boolean pdf = "application/pdf".equals(m.getContentType());
        ResponseEntity.BodyBuilder res = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(m.getContentType()))
                .cacheControl(cc)
                .eTag(etag)
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", "inline; filename=\"" + m.getFileName() + "\"");
        if (!pdf) {
            // an image opened directly can never run scripts (PDFs need the browser's own viewer)
            res.header("Content-Security-Policy", "default-src 'none'; sandbox");
        }
        return res.body(m.getData());
    }
}
