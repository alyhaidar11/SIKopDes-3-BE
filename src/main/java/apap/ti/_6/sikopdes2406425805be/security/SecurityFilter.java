package apap.ti._6.sikopdes2406425805be.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final byte[] apiKey;

    public SecurityFilter(JwtService jwtService, @Value("${app.security.api-key}") String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("API_KEY wajib diisi di .env");
        }
        this.jwtService = jwtService;
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getServletPath();

        if (path.equals("/api/internal") || path.startsWith("/api/internal/")) {
            if (!apiKeyValid(request.getHeader(API_KEY_HEADER))) {
                writeUnauthorized(response, "API key tidak ada atau tidak valid");
                return;
            }
        } else if (path.startsWith("/api/")) {
            Optional<AuthUser> user = authenticate(request.getHeader(HttpHeaders.AUTHORIZATION));
            if (user.isEmpty()) {
                writeUnauthorized(response, "Token tidak ada atau tidak valid");
                return;
            }
            request.setAttribute(AuthUser.REQUEST_ATTRIBUTE, user.get());
        }

        chain.doFilter(request, response);
    }

    private Optional<AuthUser> authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? Optional.empty() : jwtService.parse(token);
    }

    private boolean apiKeyValid(String header) {
        // MessageDigest.isEqual = perbandingan waktu-konstan
        return header != null && MessageDigest.isEqual(apiKey, header.getBytes(StandardCharsets.UTF_8));
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        response.getWriter().write(
                "{\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase() + "\""
                + ",\"message\":\"" + message + "\""
                + ",\"timestamp\":\"" + LocalDateTime.now() + "\"}");
    }
}