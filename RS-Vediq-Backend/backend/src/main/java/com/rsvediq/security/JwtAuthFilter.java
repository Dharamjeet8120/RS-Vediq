package com.rsvediq.security;

import com.rsvediq.entity.AdminUser;
import com.rsvediq.repository.AdminUserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Reads "Authorization: Bearer <token>", checks it and that the admin still
 * exists, is active and has not changed password since the token was issued.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final AdminUserRepository admins;
    private final com.rsvediq.repository.BuyerRepository buyers;

    public JwtAuthFilter(JwtService jwt, AdminUserRepository admins, com.rsvediq.repository.BuyerRepository buyers) {
        this.jwt = jwt;
        this.admins = admins;
        this.buyers = buyers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/admin") && !path.startsWith("/api/auth") && !path.startsWith("/api/buyer");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwt.parse(header.substring(7).strip()).ifPresent(claims -> authenticate(claims, request));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Claims claims, HttpServletRequest request) {
        long id;
        try {
            id = Long.parseLong(claims.getSubject());
        } catch (NumberFormatException e) {
            return;
        }
        Integer version = claims.get("ver", Integer.class);
        String typ = claims.get("typ", String.class);
        if ("buyer".equals(typ)) {
            com.rsvediq.entity.Buyer b = buyers.findById(id).orElse(null);
            if (b != null && b.getStatus() != com.rsvediq.entity.BuyerStatus.BLOCKED && version != null && version == b.getTokenVersion()) {
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        new BuyerPrincipal(b.getId(), b.getEmail()), null, List.of(new SimpleGrantedAuthority("ROLE_BUYER"))));
            }
            return;
        }
        if (typ != null) {
            return; // e.g. a 2-step challenge token is not a login
        }
        AdminUser user = admins.findById(id).orElse(null);
        if (user == null || !user.isActive() || version == null || version != user.getTokenVersion()) {
            return;
        }
        AdminPrincipal principal = new AdminPrincipal(user.getId(), user.getEmail(), user.getName(), user.getRole());
        var auth = new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()), new SimpleGrantedAuthority("ROLE_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(auth);
        request.setAttribute("adminEmail", user.getEmail());
    }
}
