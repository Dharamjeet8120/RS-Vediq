package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A single editable website text or setting (heading, paragraph, phone number,
 * image...). Grouped by page in the admin panel. Settings with
 * {@code publicVisible = false} (e.g. the notification email) are never sent
 * to the public website.
 */
@Entity
@Table(name = "site_settings")
public class SiteSetting {

    @Id
    @Column(name = "setting_key", length = 80)
    private String settingKey;

    @Column(name = "setting_value", columnDefinition = "TEXT")
    private String value;

    /** Hindi version (website language switch). Empty = English is shown. */
    @Column(name = "setting_value_hi", columnDefinition = "TEXT")
    private String valueHi;

    @Column(name = "group_name", nullable = false, length = 40)
    private String groupName;

    @Column(nullable = false, length = 120)
    private String label;

    /** TEXT, TEXTAREA, LINES, IMAGE, IMAGES, EMAIL, URL, BOOLEAN */
    @Column(name = "input_type", nullable = false, length = 20)
    private String inputType = "TEXT";

    @Column(length = 300)
    private String help;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "public_visible", nullable = false)
    private boolean publicVisible = true;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

    public String getKey() { return settingKey; }
    public void setKey(String key) { this.settingKey = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getValueHi() { return valueHi; }
    public void setValueHi(String valueHi) { this.valueHi = valueHi; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getInputType() { return inputType; }
    public void setInputType(String inputType) { this.inputType = inputType; }
    public String getHelp() { return help; }
    public void setHelp(String help) { this.help = help; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isPublicVisible() { return publicVisible; }
    public void setPublicVisible(boolean publicVisible) { this.publicVisible = publicVisible; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
