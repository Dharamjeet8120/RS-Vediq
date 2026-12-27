package com.rsvediq.service;

import com.rsvediq.dto.Dtos.PostRequest;
import com.rsvediq.entity.Post;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.PostRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** News / blog articles. */
@Service
public class PostService {

    private final PostRepository repo;
    private final ActivityService activity;

    public PostService(PostRepository repo, ActivityService activity) {
        this.repo = repo;
        this.activity = activity;
    }

    public List<Post> list() {
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public Post get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Article"));
    }

    @Transactional
    public Post save(Long id, PostRequest req) {
        Post p = id == null ? new Post() : get(id);
        p.setTitle(req.title().strip());
        String slug = Texts.slugify(Texts.orDefault(req.slug(), req.title()));
        if (slug.isEmpty()) {
            throw ApiException.badRequest("Title must contain letters or numbers");
        }
        String base = slug;
        int n = 2;
        while (id == null ? repo.existsBySlug(slug) : repo.existsBySlugAndIdNot(slug, id)) {
            slug = base + "-" + n++;
        }
        p.setSlug(slug);
        p.setExcerpt(Texts.clip(req.excerpt(), 500));
        p.setBody(req.body() == null ? "" : req.body().replace("\r\n", "\n"));
        p.setCoverImage(Texts.clip(req.coverImage(), 500));
        boolean publish = Boolean.TRUE.equals(req.published());
        if (publish && !p.isPublished()) {
            p.setPublishedAt(LocalDateTime.now());
        }
        p.setPublished(publish);
        repo.save(p);
        activity.record(id == null ? "CREATE" : "UPDATE", "Article", p.getId(), p.getTitle() + (publish ? " (published)" : " (draft)"));
        return p;
    }

    @Transactional
    public void delete(Long id) {
        Post p = get(id);
        repo.delete(p);
        activity.record("DELETE", "Article", id, p.getTitle());
    }

    /** Website: published articles without the long body. */
    public List<Map<String, Object>> publicList() {
        return repo.findTop30ByPublishedTrueOrderByPublishedAtDesc().stream().map(p -> Map.<String, Object>of(
                "title", p.getTitle(), "slug", p.getSlug(), "excerpt", Texts.orDefault(p.getExcerpt(), ""),
                "coverImage", Texts.orDefault(p.getCoverImage(), ""), "publishedAt", String.valueOf(p.getPublishedAt()))).toList();
    }

    public Post publicGet(String slug) {
        return repo.findBySlugAndPublishedTrue(slug).orElseThrow(() -> ApiException.notFound("Article"));
    }
}
