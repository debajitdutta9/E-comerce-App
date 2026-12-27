package com.shopnest.api.security;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;
    private final JdbcTemplate jdbcTemplate;

    public JwtAuthenticationFilter(TokenService tokenService, JdbcTemplate jdbcTemplate) {
        this.tokenService = tokenService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = tokenService.parse(header.substring(7));
                Number userId = claims.get("uid", Number.class);
                Object roleClaim = claims.get("roles");
                if (userId == null || !(roleClaim instanceof Collection<?> roles)) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid access token.");
                    return;
                }
                List<String> statuses = jdbcTemplate.queryForList(
                        "SELECT status FROM users WHERE id = ?",
                        String.class,
                        userId.longValue());
                if (statuses.isEmpty() || !"ACTIVE".equals(statuses.getFirst())) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "This account is not active.");
                    return;
                }
                List<SimpleGrantedAuthority> authorities = roles.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                        .toList();
                var authentication = new UsernamePasswordAuthenticationToken(
                        userId.longValue(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException exception) {
                SecurityContextHolder.clearContext();
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired access token.");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
