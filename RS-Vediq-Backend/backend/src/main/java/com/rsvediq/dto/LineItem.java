package com.rsvediq.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** One row of a quotation or order. */
public record LineItem(String code, String description, BigDecimal qty, String unit, BigDecimal rate) {

    public BigDecimal amount() {
        if (qty == null || rate == null) {
            return BigDecimal.ZERO;
        }
        return qty.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
