package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.PostRequest;
import com.rsvediq.entity.Post;
import com.rsvediq.service.BackupService;
import com.rsvediq.service.PostService;
import com.rsvediq.util.Json;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** News articles and website backup / restore. */
@RestController
@RequestMapping("/api/admin")
public class AdminBlogBackupController {

    private final PostService posts;
    private final BackupService backup;

    public AdminBlogBackupController(PostService posts, BackupService backup) {
        this.posts = posts;
        this.backup = backup;
    }

    @GetMapping("/posts")
    public List<Post> posts() {
        return posts.list();
    }

    @GetMapping("/posts/{id}")
    public Post post(@PathVariable Long id) {
        return posts.get(id);
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public Post create(@Valid @RequestBody PostRequest req) {
        return posts.save(null, req);
    }

    @PutMapping("/posts/{id}")
    public Post update(@PathVariable Long id, @Valid @RequestBody PostRequest req) {
        return posts.save(id, req);
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        posts.delete(id);
    }

    /** Download a JSON backup. full=true also includes buyers, enquiries, quotations and orders. */
    @GetMapping("/backup")
    public ResponseEntity<byte[]> download(@RequestParam(defaultValue = "false") boolean full) {
        byte[] body = Json.write(backup.export(full)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rsvediq-backup-" + LocalDate.now() + ".json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    /** Main admin only (SecurityConfig). */
    @PostMapping("/backup/restore")
    public Map<String, Object> restore(@RequestBody Map<String, Object> body) {
        return backup.restore(body);
    }
}
