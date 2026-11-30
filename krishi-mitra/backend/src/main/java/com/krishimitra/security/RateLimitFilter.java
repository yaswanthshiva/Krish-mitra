package com.krishimitra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Fixed-window, per-client rate limiter (in-memory; use Redis/bucket4j when running several instances). */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final class Window { final long start; final AtomicInteger count = new AtomicInteger();
        Window(long s) { start = s; } }

    private final int perMinute;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(int perMinute) { this.perMinute = perMinute; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) { return !req.getRequestURI().startsWith("/api/"); }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long now = System.currentTimeMillis();
        if (windows.size() > 10_000) windows.values().removeIf(w -> now - w.start > 60_000);
        String fwd = req.getHeader("X-Forwarded-For");
        String client = (fwd != null && !fwd.isBlank()) ? fwd.split(",")[0].trim() : req.getRemoteAddr();
        Window w = windows.compute(client, (k, old) -> (old == null || now - old.start >= 60_000) ? new Window(now) : old);
        if (w.count.incrementAndGet() > perMinute) {
            res.setStatus(429);
            res.setContentType("application/json");
            res.getWriter().write("{\"success\":false,\"error\":\"Too many requests. Please wait a minute and try again.\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
