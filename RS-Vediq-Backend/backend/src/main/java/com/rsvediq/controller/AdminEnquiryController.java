package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.EnquiryBulkStatusRequest;
import com.rsvediq.dto.Dtos.EnquiryUpdateRequest;
import com.rsvediq.dto.Dtos.IdsRequest;
import com.rsvediq.dto.Views.PageView;
import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.EnquiryStatus;
import com.rsvediq.service.EnquiryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

@RestController
@RequestMapping("/api/admin/enquiries")
public class AdminEnquiryController {

    private final EnquiryService service;

    public AdminEnquiryController(EnquiryService service) {
        this.service = service;
    }

    @GetMapping
    public PageView<Enquiry> list(@RequestParam(required = false) EnquiryStatus status,
                                  @RequestParam(required = false) String q,
                                  @RequestParam(defaultValue = "false") boolean followUp,
                                  @RequestParam(required = false) String kind,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        if (followUp) {
            return PageView.of(service.followUpsDue(page, size), e -> e);
        }
        return PageView.of(service.search(status, kind, q, page, size), e -> e);
    }

    @GetMapping("/{id}")
    public Enquiry get(@PathVariable Long id) {
        return service.get(id);
    }

    @PatchMapping("/{id}")
    public Enquiry update(@PathVariable Long id, @Valid @RequestBody EnquiryUpdateRequest req) {
        return service.update(id, req);
    }

    @PutMapping("/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bulkStatus(@Valid @RequestBody EnquiryBulkStatusRequest req) {
        service.setStatus(req.ids(), req.status());
    }

    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Valid @RequestBody IdsRequest req) {
        service.delete(req.ids());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) EnquiryStatus status,
                                         @RequestParam(required = false) String q) {
        byte[] body = service.exportCsv(status, q).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"enquiries-" + LocalDate.now() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}
