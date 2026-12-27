package com.rsvediq.dto;

import java.time.LocalDateTime;

/** One step in an order's journey. */
public record HistoryEntry(String status, String label, LocalDateTime at, String note) {
}
