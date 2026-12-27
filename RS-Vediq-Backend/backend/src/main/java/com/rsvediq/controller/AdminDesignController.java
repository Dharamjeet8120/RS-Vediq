package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.BulkActiveRequest;
import com.rsvediq.dto.Dtos.DesignGroupRequest;
import com.rsvediq.dto.Dtos.DesignRequest;
import com.rsvediq.dto.Dtos.IdsRequest;
import com.rsvediq.dto.Dtos.ReorderRequest;
import com.rsvediq.dto.Views.DesignGroupView;
import com.rsvediq.dto.Views.DesignView;
import com.rsvediq.service.DesignService;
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

import java.util.List;
import java.util.Map;

/** Design catalogue: groups and designs. */
@RestController
@RequestMapping("/api/admin")
public class AdminDesignController {

    private final DesignService service;

    public AdminDesignController(DesignService service) {
        this.service = service;
    }

    // ---- groups ----

    @GetMapping("/design-groups")
    public List<DesignGroupView> groups() {
        return service.listGroups();
    }

    @PostMapping("/design-groups")
    @ResponseStatus(HttpStatus.CREATED)
    public DesignGroupView createGroup(@Valid @RequestBody DesignGroupRequest req) {
        return service.createGroup(req);
    }

    @PutMapping("/design-groups/{id}")
    public DesignGroupView updateGroup(@PathVariable Long id, @Valid @RequestBody DesignGroupRequest req) {
        return service.updateGroup(id, req);
    }

    @DeleteMapping("/design-groups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long id) {
        service.deleteGroup(id);
    }

    @PutMapping("/design-groups/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderGroups(@Valid @RequestBody ReorderRequest req) {
        service.reorderGroups(req.ids());
    }

    // ---- designs ----

    @GetMapping("/designs")
    public List<DesignView> designs(@RequestParam(required = false) Long groupId) {
        return service.list(groupId);
    }

    @GetMapping("/designs/next-code")
    public Map<String, String> nextCode() {
        return Map.of("code", service.nextCode());
    }

    @PostMapping("/designs")
    @ResponseStatus(HttpStatus.CREATED)
    public DesignView create(@Valid @RequestBody DesignRequest req) {
        return service.create(req);
    }

    @PostMapping(value = "/designs/upload", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public List<DesignView> upload(@RequestParam Long groupId, @RequestPart("files") List<MultipartFile> files) {
        return service.bulkUpload(groupId, files);
    }

    @PutMapping("/designs/{id}")
    public DesignView update(@PathVariable Long id, @Valid @RequestBody DesignRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/designs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/designs/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMany(@Valid @RequestBody IdsRequest req) {
        service.deleteMany(req.ids());
    }

    @PutMapping("/designs/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void active(@Valid @RequestBody BulkActiveRequest req) {
        service.setActive(req.ids(), req.active());
    }

    @PutMapping("/designs/move")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void move(@RequestParam Long groupId, @Valid @RequestBody IdsRequest req) {
        service.move(req.ids(), groupId);
    }

    @PutMapping("/designs/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@Valid @RequestBody ReorderRequest req) {
        service.reorder(req.ids());
    }
}
