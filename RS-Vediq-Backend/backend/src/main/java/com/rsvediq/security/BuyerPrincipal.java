package com.rsvediq.security;

/** A buyer logged in on the website (sees prices, own quotations and orders). */
public record BuyerPrincipal(Long id, String email) {
}
