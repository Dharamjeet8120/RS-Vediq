package com.rsvediq.service;

import com.rsvediq.entity.Media;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.repository.MediaInfo;
import com.rsvediq.repository.MediaRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.repository.SiteSettingRepository;
import com.rsvediq.util.ImageOptimizer;
import com.rsvediq.util.Texts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Image library: upload, list, rename alt text, delete (only when not in use). */
@Service
public class MediaService {

    private final MediaRepository repo;
    private final ProductRepository products;
    private final DesignRepository designs;
    private final SiteSettingRepository settings;
    private final ActivityService activity;
    private final long maxBytes;

    public MediaService(MediaRepository repo, ProductRepository products, DesignRepository designs,
                        SiteSettingRepository settings, ActivityService activity,
                        @Value("${app.media.max-bytes:5242880}") long maxBytes) {
        this.repo = repo;
        this.products = products;
        this.designs = designs;
        this.settings = settings;
        this.activity = activity;
        this.maxBytes = maxBytes;
    }

    @Transactional
    public Media upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose an image to upload");
        }
        try {
            Media m = store(file.getBytes(), file.getOriginalFilename(), null);
            activity.record("UPLOAD", "Media", m.getId(), m.getFileName());
            return m;
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the uploaded file");
        }
    }

    /** Saves image bytes after checking size and real file type. Also used by the first-run seeder. */
    @Transactional
    public Media store(byte[] bytes, String originalName, String altText) {
        if (bytes.length == 0) {
            throw ApiException.badRequest("The file is empty");
        }
        if (bytes.length > maxBytes) {
            throw ApiException.badRequest("File is too large. Maximum is " + (maxBytes / (1024 * 1024)) + " MB");
        }
        String type = detectType(bytes);
        if (type == null) {
            throw ApiException.badRequest("Only JPG, PNG, WEBP, GIF images or PDF files are allowed");
        }
        bytes = ImageOptimizer.optimise(bytes, type);
        String name = Texts.fileName(originalName);
        String ext = switch (type) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            case "image/gif" -> "gif";
            case "application/pdf" -> "pdf";
            default -> "jpg";
        };
        int dot = name.lastIndexOf('.');
        name = (dot > 0 ? name.substring(0, dot) : name) + "." + ext;
        Media m = new Media();
        m.setFileName(name);
        m.setContentType(type);
        m.setSizeBytes(bytes.length);
        m.setAltText(Texts.clip(altText, 200));
        m.setData(bytes);
        return repo.save(m);
    }

    public Page<MediaInfo> list(String q, int page, int size) {
        return repo.findInfo(Texts.clean(q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200)));
    }

    public long totalBytes() {
        return repo.totalBytes();
    }

    @Transactional(readOnly = true)
    public Media get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Image"));
    }

    @Transactional
    public MediaInfo updateAlt(Long id, String altText) {
        Media m = get(id);
        m.setAltText(Texts.clip(altText, 200));
        return new MediaInfo(m.getId(), m.getFileName(), m.getContentType(), m.getSizeBytes(), m.getAltText(), m.getCreatedAt());
    }

    /** Where an image is used (products, designs, website settings). */
    public List<String> usage(Long id) {
        Media m = get(id);
        String url = m.getUrl();
        List<String> used = new ArrayList<>();
        products.findAll().stream().filter(p -> url.equals(p.getImageUrl()))
                .forEach(p -> used.add("Product: " + p.getName()));
        designs.findAll().stream().filter(d -> url.equals(d.getImageUrl()))
                .forEach(d -> used.add("Design: " + d.getCode()));
        settings.findAll().stream().filter(s -> s.getValue() != null && s.getValue().contains(url))
                .forEach(s -> used.add("Website setting: " + s.getLabel()));
        return used;
    }

    @Transactional
    public void delete(Long id, boolean force) {
        Media m = get(id);
        List<String> used = usage(id);
        if (!used.isEmpty() && !force) {
            throw ApiException.conflict("This image is in use (" + String.join(", ", used.subList(0, Math.min(3, used.size())))
                    + (used.size() > 3 ? " and " + (used.size() - 3) + " more" : "") + "). Replace it there first.");
        }
        repo.delete(m);
        activity.record("DELETE", "Media", id, m.getFileName());
    }

    /** Detects the format from the first bytes, so a renamed .exe can never pass as an image. */
    static String detectType(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') {
            return "image/gif";
        }
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') {
            return "application/pdf";
        }
        return null;
    }
}
