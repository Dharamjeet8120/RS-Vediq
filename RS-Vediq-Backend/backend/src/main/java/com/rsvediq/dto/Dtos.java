package com.rsvediq.dto;

import com.rsvediq.entity.AdminRole;
import com.rsvediq.entity.EnquiryStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** All request bodies used by the API, in one place. */
public final class Dtos {

    private Dtos() {
    }

    // ---------- auth ----------

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 72, message = "New password must be 8-72 characters") String newPassword) {
    }

    public record ProfileRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String name) {
    }

    // ---------- admin users ----------

    public record AdminUserRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Size(max = 72, message = "Password can be at most 72 characters") String password,
            @NotNull(message = "Role is required") AdminRole role,
            Boolean active) {
    }

    // ---------- catalogue ----------

    public record CategoryRequest(
            @NotBlank(message = "Name is required") @Size(max = 60) String name,
            @Size(max = 80) String slug,
            Integer sortOrder,
            Boolean active) {
    }

    public record ProductRequest(
            @NotBlank(message = "Product name is required") @Size(max = 120) String name,
            @Size(max = 140) String slug,
            @Size(max = 1000, message = "Description can be at most 1000 characters") String description,
            @Size(max = 200) String material,
            @Size(max = 200) String sizes,
            @Size(max = 200) String packing,
            @Size(max = 500) String imageUrl,
            Boolean imageFit,
            Boolean featured,
            Integer sortOrder,
            Boolean active,
            List<Long> categoryIds,
            @Size(max = 12, message = "At most 12 extra photos per product") List<@Size(max = 500) String> gallery,
            @DecimalMin(value = "0", message = "Price cannot be negative") BigDecimal priceInr,
            @DecimalMin(value = "0", message = "Price cannot be negative") BigDecimal priceUsd,
            @Size(max = 30) String priceUnit,
            @Size(max = 100) String moq,
            @Size(max = 160) String nameHi,
            @Size(max = 1500) String descriptionHi) {
    }

    public record DesignGroupRequest(
            @NotBlank(message = "Group name is required") @Size(max = 80) String name,
            @Size(max = 100) String slug,
            Integer sortOrder,
            Boolean active) {
    }

    public record DesignRequest(
            @NotBlank(message = "Design code is required") @Size(max = 30) String code,
            @NotNull(message = "Choose a design group") Long groupId,
            @NotBlank(message = "Image is required") @Size(max = 500) String imageUrl,
            @Size(max = 150) String title,
            @Size(max = 200) String colours,
            Integer sortOrder,
            Boolean active) {
    }

    public record ContentItemRequest(
            @NotBlank(message = "Section is required") @Size(max = 40) String section,
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @Size(max = 2000) String body,
            @Size(max = 40) String icon,
            @Size(max = 80) String linkLabel,
            @Size(max = 300) String linkUrl,
            Integer sortOrder,
            Boolean active,
            @Size(max = 300) String titleHi,
            @Size(max = 3000) String bodyHi) {
    }

    /** New order of ids; position in the list becomes sort order. */
    public record ReorderRequest(@NotEmpty(message = "Nothing to reorder") List<Long> ids) {
    }

    public record IdsRequest(@NotEmpty(message = "Select at least one item") List<Long> ids) {
    }

    public record BulkActiveRequest(@NotEmpty(message = "Select at least one item") List<Long> ids,
                                    @NotNull Boolean active) {
    }

    /** values = English texts, valuesHi = Hindi texts (optional). */
    public record SettingsUpdateRequest(@NotNull Map<String, String> values, Map<String, String> valuesHi) {
    }

    public record MediaUpdateRequest(@Size(max = 200) String altText) {
    }

    // ---------- enquiries ----------

    /** Public quote form. "website" is a hidden honeypot field - real people leave it empty. */
    public record EnquiryRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 120, message = "Name is too long") String name,
            @Size(max = 150) String company,
            @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Size(max = 30) String phone,
            @Size(max = 150) String location,
            @Size(max = 60) String inquiryType,
            @Size(max = 150) String product,
            @Size(max = 60) String quantity,
            @Size(max = 4000, message = "Message is too long (max 4000 characters)") String message,
            String website,
            @Size(max = 100, message = "Too many items in the enquiry list") List<CartItem> items,
            String kind) {
    }

    /** followUpDate: "yyyy-MM-dd", empty string clears it, null leaves it unchanged. */
    public record EnquiryUpdateRequest(EnquiryStatus status, @Size(max = 4000) String adminNotes, String followUpDate) {
    }

    public record EnquiryBulkStatusRequest(@NotEmpty List<Long> ids, @NotNull EnquiryStatus status) {
    }

    // ---------- buyers (website accounts / CRM) ----------

    public record BuyerRegisterRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 120) String name,
            @Size(max = 150) String company,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Phone / WhatsApp is required") @Size(max = 30) String phone,
            @Size(max = 150) String location,
            @NotBlank(message = "Choose a password") @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
            String website) {
    }

    public record BuyerLoginRequest(@NotBlank(message = "Email is required") String email,
                                    @NotBlank(message = "Password is required") String password) {
    }

    public record BuyerProfileRequest(@NotBlank(message = "Name is required") @Size(max = 120) String name,
                                      @Size(max = 150) String company, @Size(max = 30) String phone,
                                      @Size(max = 150) String location, @Size(max = 30) String gstNumber,
                                      @Size(max = 500) String address) {
    }

    public record BuyerAdminRequest(
            @NotBlank(message = "Name is required") @Size(max = 120) String name,
            @Size(max = 150) String company,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @Size(max = 30) String phone, @Size(max = 150) String location, @Size(max = 30) String gstNumber,
            @Size(max = 500) String address, com.rsvediq.entity.BuyerStatus status,
            @Size(max = 200) String tags, @Size(max = 4000) String notes,
            @Size(max = 72) String password) {
    }

    // ---------- quotations & orders ----------

    public record QuotationRequest(
            Long buyerId, Long enquiryId,
            @NotBlank(message = "Buyer name is required") @Size(max = 120) String buyerName,
            @Size(max = 150) String buyerCompany,
            @Email(message = "Enter a valid email") @Size(max = 150) String buyerEmail,
            @Size(max = 30) String buyerPhone, @Size(max = 500) String buyerAddress,
            @Size(max = 3) String currency,
            @NotEmpty(message = "Add at least one item") @Size(max = 100) List<@Valid LineItem> items,
            @DecimalMin("0") BigDecimal discountPct, @DecimalMin("0") BigDecimal taxPct, @DecimalMin("0") BigDecimal shipping,
            @Size(max = 40) String priceTerms, @Size(max = 4000) String terms,
            LocalDate validUntil, com.rsvediq.entity.QuotationStatus status) {
    }

    public record OrderRequest(
            Long buyerId, Long quotationId,
            @NotBlank(message = "Buyer name is required") @Size(max = 120) String buyerName,
            @Size(max = 150) String buyerCompany,
            @Email(message = "Enter a valid email") @Size(max = 150) String buyerEmail,
            @Size(max = 30) String buyerPhone, @Size(max = 500) String shipTo,
            @Size(max = 100) List<@Valid LineItem> items,
            @Size(max = 3) String currency,
            @DecimalMin("0") BigDecimal amount, @DecimalMin("0") BigDecimal amountPaid,
            com.rsvediq.entity.OrderStatus status, @Size(max = 300) String statusNote,
            LocalDate orderDate, LocalDate expectedDispatch, LocalDate dispatchedOn,
            @Size(max = 120) String transporter, @Size(max = 80) String trackingNumber, @Size(max = 300) String trackingUrl,
            @Size(max = 1000) String buyerNote, @Size(max = 4000) String notes) {
    }

    // ---------- blog ----------

    public record PostRequest(@NotBlank(message = "Title is required") @Size(max = 200) String title,
                              @Size(max = 200) String slug, @Size(max = 500) String excerpt,
                              @Size(max = 100000, message = "Article is too long") String body,
                              @Size(max = 500) String coverImage, Boolean published) {
    }

    // ---------- two-step login ----------

    public record TwoFactorLoginRequest(@NotBlank String challenge, @NotBlank(message = "Enter the 6-digit code") String code) {
    }

    public record TotpCodeRequest(@NotBlank(message = "Enter the 6-digit code") String code) {
    }
}
