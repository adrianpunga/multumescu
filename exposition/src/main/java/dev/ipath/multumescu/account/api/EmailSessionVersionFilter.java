package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.EmailCredentials;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class EmailSessionVersionFilter extends OncePerRequestFilter {
    public static final String VERSION_ATTRIBUTE = "multumescu.emailSessionVersion";
    private final EmailCredentials credentials;

    public EmailSessionVersionFilter(EmailCredentials credentials) {
        this.credentials = credentials;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var session = request.getSession(false);
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (session != null && authentication != null
                && session.getAttribute(VERSION_ATTRIBUTE) instanceof Long version
                && !credentials.sessionIsCurrent(UUID.fromString(authentication.getName()), version)) {
            session.invalidate();
            SecurityContextHolder.clearContext();
        }
        chain.doFilter(request, response);
    }
}

