package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.MediaUpdateRequest;
import com.rsvediq.dto.Views.PageView;
import com.rsvediq.entity.Media;
import com.rsvediq.repository.MediaInfo;
import com.rsvediq.service.MediaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Image library. */
@RestController
@RequestMapping("/api/admin/media")
public class AdminMediaController {

    private final MediaService media;

    public AdminMediaController(MediaService media) {
        this.media = media;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "60") int size) {
        PageView<MediaInfo> p = PageView.of(media.list(q, page, size), m -> m);
        return Map.of("page", p, "totalBytes", media.totalBytes());
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MediaInfo> upload(@RequestPart("files") List<MultipartFile> files) {
        List<MediaInfo> out = new ArrayList<>();
        for (MultipartFile f : files) {
            Media m = media.upload(f);
            out.add(new MediaInfo(m.getId(), m.getFileName(), m.getContentType(), m.getSizeBytes(), m.getAltText(), m.getCreatedAt()));
        }
        return out;
    }

    @PutMapping("/{id}")
    public MediaInfo update(@PathVariable Long id, @Valid @RequestBody MediaUpdateRequest req) {
        return media.updateAlt(id, req.altText());
    }

    @GetMapping("/{id}/usage")
    public Map<String, Object> usage(@PathVariable Long id) {
        return Map.of("usedIn", media.usage(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        media.delete(id, force);
    }
}
