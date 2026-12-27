package com.rsvediq.service;

import com.rsvediq.dto.Dtos.DesignGroupRequest;
import com.rsvediq.dto.Dtos.DesignRequest;
import com.rsvediq.dto.Views.DesignGroupView;
import com.rsvediq.dto.Views.DesignView;
import com.rsvediq.entity.Design;
import com.rsvediq.entity.DesignGroup;
import com.rsvediq.entity.Media;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.DesignGroupRepository;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Design catalogue: groups and the numbered designs inside them. */
@Service
public class DesignService {

    private static final Pattern NUMBER_AT_END = Pattern.compile("(\\d+)$");

    private final DesignRepository designs;
    private final DesignGroupRepository groups;
    private final MediaService media;
    private final SettingService settings;
    private final ActivityService activity;

    public DesignService(DesignRepository designs, DesignGroupRepository groups, MediaService media,
                         SettingService settings, ActivityService activity) {
        this.designs = designs;
        this.groups = groups;
        this.media = media;
        this.settings = settings;
        this.activity = activity;
    }

    // ---------------- groups ----------------

    public List<DesignGroupView> listGroups() {
        return groups.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(g -> DesignGroupView.of(g, designs.countByDesignGroupId(g.getId()))).toList();
    }

    @Transactional
    public DesignGroupView createGroup(DesignGroupRequest req) {
        DesignGroup g = new DesignGroup();
        applyGroup(g, req, null);
        if (req.sortOrder() == null) {
            g.setSortOrder((int) groups.count() + 1);
        }
        groups.save(g);
        activity.record("CREATE", "Design group", g.getId(), g.getName());
        return DesignGroupView.of(g, 0);
    }

    @Transactional
    public DesignGroupView updateGroup(Long id, DesignGroupRequest req) {
        DesignGroup g = group(id);
        applyGroup(g, req, id);
        activity.record("UPDATE", "Design group", id, g.getName());
        return DesignGroupView.of(g, designs.countByDesignGroupId(id));
    }

    @Transactional
    public void deleteGroup(Long id) {
        DesignGroup g = group(id);
        long count = designs.countByDesignGroupId(id);
        if (count > 0) {
            throw ApiException.conflict("This group still has " + count + " design(s). Move or delete them first.");
        }
        groups.delete(g);
        activity.record("DELETE", "Design group", id, g.getName());
    }

    @Transactional
    public void reorderGroups(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int pos = i + 1;
            groups.findById(ids.get(i)).ifPresent(g -> g.setSortOrder(pos));
        }
        activity.record("REORDER", "Design group", null, ids.size() + " groups");
    }

    private void applyGroup(DesignGroup g, DesignGroupRequest req, Long id) {
        g.setName(req.name().strip());
        String slug = Texts.slugify(Texts.orDefault(req.slug(), req.name()));
        if (slug.isEmpty()) {
            throw ApiException.badRequest("Group name must contain letters or numbers");
        }
        if (id == null ? groups.existsBySlug(slug) : groups.existsBySlugAndIdNot(slug, id)) {
            throw ApiException.conflict("A group with this name already exists");
        }
        g.setSlug(slug);
        if (req.sortOrder() != null) {
            g.setSortOrder(req.sortOrder());
        }
        if (req.active() != null) {
            g.setActive(req.active());
        }
    }

    private DesignGroup group(Long id) {
        return groups.findById(id).orElseThrow(() -> ApiException.notFound("Design group"));
    }

    // ---------------- designs ----------------

    @Transactional(readOnly = true)
    public List<DesignView> list(Long groupId) {
        List<Design> list = groupId == null
                ? designs.findAllByOrderBySortOrderAscIdAsc()
                : designs.findByDesignGroupIdOrderBySortOrderAscIdAsc(groupId);
        return list.stream().map(DesignView::of).toList();
    }

    @Transactional
    public DesignView create(DesignRequest req) {
        Design d = new Design();
        apply(d, req, null);
        if (req.sortOrder() == null) {
            d.setSortOrder(designs.maxSortOrder() + 1);
        }
        designs.save(d);
        activity.record("CREATE", "Design", d.getId(), d.getCode());
        return DesignView.of(d);
    }

    @Transactional
    public DesignView update(Long id, DesignRequest req) {
        Design d = design(id);
        apply(d, req, id);
        activity.record("UPDATE", "Design", id, d.getCode());
        return DesignView.of(d);
    }

    @Transactional
    public void delete(Long id) {
        Design d = design(id);
        designs.delete(d);
        activity.record("DELETE", "Design", id, d.getCode());
    }

    @Transactional
    public void deleteMany(List<Long> ids) {
        List<Design> list = designs.findAllById(ids);
        designs.deleteAll(list);
        activity.record("DELETE", "Design", null, list.size() + " design(s)");
    }

    @Transactional
    public void setActive(List<Long> ids, boolean active) {
        designs.findAllById(ids).forEach(d -> d.setActive(active));
        activity.record(active ? "SHOW" : "HIDE", "Design", null, ids.size() + " design(s)");
    }

    @Transactional
    public void move(List<Long> ids, Long groupId) {
        DesignGroup g = group(groupId);
        designs.findAllById(ids).forEach(d -> d.setGroup(g));
        activity.record("MOVE", "Design", null, ids.size() + " design(s) to " + g.getName());
    }

    @Transactional
    public void reorder(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int pos = i + 1;
            designs.findById(ids.get(i)).ifPresent(d -> d.setSortOrder(pos));
        }
        activity.record("REORDER", "Design", null, ids.size() + " designs");
    }

    /**
     * Upload many photos at once: each becomes a new design in the chosen group
     * with the next free code (RSV-160, RSV-161, ...).
     */
    @Transactional
    public List<DesignView> bulkUpload(Long groupId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw ApiException.badRequest("Choose one or more images");
        }
        if (files.size() > 50) {
            throw ApiException.badRequest("Upload at most 50 images at a time");
        }
        DesignGroup g = group(groupId);
        int sort = designs.maxSortOrder();
        List<DesignView> created = new ArrayList<>();
        for (MultipartFile f : files) {
            Media m;
            try {
                m = media.store(f.getBytes(), f.getOriginalFilename(), null);
            } catch (IOException e) {
                throw ApiException.badRequest("Could not read " + f.getOriginalFilename());
            } catch (ApiException e) {
                throw ApiException.badRequest(f.getOriginalFilename() + ": " + e.getMessage());
            }
            Design d = new Design();
            d.setCode(nextCode());
            d.setGroup(g);
            d.setImageUrl(m.getUrl());
            d.setSortOrder(++sort);
            designs.saveAndFlush(d);
            created.add(DesignView.of(d));
        }
        activity.record("UPLOAD", "Design", null, created.size() + " design(s) to " + g.getName());
        return created;
    }

    /** Next free code after the highest number used so far, with the prefix from settings. */
    public String nextCode() {
        String prefix = settings.value("designs.code_prefix", "RSV-");
        int max = 100;
        for (String code : designs.findAllCodes()) {
            Matcher m = NUMBER_AT_END.matcher(code);
            if (m.find()) {
                try {
                    max = Math.max(max, Integer.parseInt(m.group(1)));
                } catch (NumberFormatException ignored) {
                    // codes with huge numbers are skipped
                }
            }
        }
        return prefix + (max + 1);
    }

    private void apply(Design d, DesignRequest req, Long id) {
        String code = req.code().strip().toUpperCase(Locale.ROOT).replaceAll("\\s+", "-");
        if (id == null ? designs.existsByCodeIgnoreCase(code) : designs.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict("Design code " + code + " is already used");
        }
        d.setCode(code);
        d.setGroup(group(req.groupId()));
        d.setImageUrl(req.imageUrl().strip());
        d.setTitle(Texts.clip(req.title(), 150));
        d.setColours(Texts.clip(req.colours(), 200));
        if (req.sortOrder() != null) {
            d.setSortOrder(req.sortOrder());
        }
        if (req.active() != null) {
            d.setActive(req.active());
        }
    }

    private Design design(Long id) {
        return designs.findById(id).orElseThrow(() -> ApiException.notFound("Design"));
    }
}
