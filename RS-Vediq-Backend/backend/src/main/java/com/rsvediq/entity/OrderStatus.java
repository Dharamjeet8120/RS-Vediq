package com.rsvediq.entity;

/** Order journey shown to the buyer on the tracking page. */
public enum OrderStatus {
    SAMPLE("Sample stage"),
    CONFIRMED("Order confirmed"),
    IN_PRODUCTION("In production"),
    QUALITY_CHECK("Quality check"),
    PACKED("Packed"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
