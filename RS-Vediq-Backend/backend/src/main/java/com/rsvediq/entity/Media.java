package com.rsvediq.entity;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

/**
 * Uploaded image, stored inside MySQL so it survives redeploys on hosts with
 * temporary disks (Render, Railway). Served at /media/{id}/{fileName}.
 */
@Entity
@Table(name = "media")
public class Media extends BaseEntity {

    @Column(name = "file_name", nullable = false, length = 150)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 60)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "alt_text", length = 200)
    private String altText;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;

    /** Public URL path of this image. */
    public String getUrl() {
        return "/media/" + getId() + "/" + fileName;
    }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getAltText() { return altText; }
    public void setAltText(String altText) { this.altText = altText; }
    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }
}
