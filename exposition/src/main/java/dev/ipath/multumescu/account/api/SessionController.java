package dev.ipath.multumescu.account.api;

import java.net.URI;
import dev.ipath.multumescu.wallet.CreditRuleSettings;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class SessionController {
    private final CreditRuleSettings rules;

    SessionController(CreditRuleSettings rules) {
        this.rules = rules;
    }

    @GetMapping("/me")
    ResponseEntity<AccountResponse> me(Authentication authentication) {
        String picture = authentication.getPrincipal() instanceof OidcUser user ? user.getPicture() : null;
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new AccountResponse(UUID.fromString(authentication.getName()), googlePicture(picture),
                        rules.isAdministrator(UUID.fromString(authentication.getName()))));
    }

    private static String googlePicture(String picture) {
        if (picture == null) {
            return null;
        }
        try {
            URI uri = URI.create(picture);
            String host = uri.getHost();
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getUserInfo() == null
                    && host != null && (host.equals("googleusercontent.com") || host.endsWith(".googleusercontent.com"))) {
                return picture;
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return null;
    }

    @GetMapping("/csrf")
    ResponseEntity<CsrfResponse> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CsrfResponse(token.getHeaderName(), token.getToken()));
    }

    record AccountResponse(UUID id, String picture, boolean administrator) {}
    record CsrfResponse(String headerName, String token) {}
}
