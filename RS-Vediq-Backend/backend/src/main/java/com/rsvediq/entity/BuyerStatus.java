package com.rsvediq.entity;

/** PENDING = registered, waiting for approval; APPROVED = can see prices; BLOCKED = no access; LEAD = added by the team. */
public enum BuyerStatus {
    PENDING,
    APPROVED,
    BLOCKED,
    LEAD
}
