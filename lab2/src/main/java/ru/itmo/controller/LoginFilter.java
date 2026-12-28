package ru.itmo.controller;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class LoginFilter extends OncePerRequestFilter {
    private final Map<String,String> accounts;

    public LoginFilter(@Value("${ADMIN_PASSWORD:admin-demo}") String admin,
                       @Value("${USER1_PASSWORD:user1-demo}") String first,
                       @Value("${USER2_PASSWORD:user2-demo}") String second) {
        accounts = Map.of("admin", admin, "user1", first, "user2", second);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.startsWith("Basic ")) {
            for (var account : accounts.entrySet()) {
                String pair = account.getKey() + ":" + account.getValue();
                if (auth.substring(6).equals(Base64.getEncoder().encodeToString(pair.getBytes(StandardCharsets.UTF_8)))) {
                    req.setAttribute("username", account.getKey());
                    chain.doFilter(req, res);
                    return;
                }
            }
        }
        res.setStatus(401);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":\"проверь данные\"}");
    }
}
