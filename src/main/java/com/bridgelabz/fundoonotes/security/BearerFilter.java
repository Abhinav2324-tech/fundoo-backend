/*
 * Reads bearer credentials from HTTP requests and establishes authentication
 * when the credentials are accepted.
 */
package com.bridgelabz.fundoonotes.security;

import com.bridgelabz.fundoonotes.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class BearerFilter extends OncePerRequestFilter {
    private final TokenService tokens;

    public BearerFilter(TokenService tokens) {
        // Store the values needed by the bearer filter.
        this.tokens = tokens;
    }

    public static String readToken(HttpServletRequest request) {
        // Look up the header used by this operation.
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return header.substring(7);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Read the credentials for this request before continuing through the filter chain.
        tokens.authenticate(readToken(request)).ifPresent(id -> {
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(id, null, List.of()));
            SecurityContextHolder.setContext(context);
        });
        chain.doFilter(request, response);
    }
}
