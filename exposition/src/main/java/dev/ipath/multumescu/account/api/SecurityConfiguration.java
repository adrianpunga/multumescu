package dev.ipath.multumescu.account.api;

import dev.ipath.multumescu.account.AccountProvisioning;
import dev.ipath.multumescu.account.AccountProfiles;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain applicationSecurity(HttpSecurity http,
            ObjectProvider<ClientRegistrationRepository> registrations, AccountProvisioning accounts, AccountProfiles profiles, dev.ipath.multumescu.account.EmailCredentials credentials) {
        var trust = new AuthenticationTrustResolverImpl();
        http.addFilterAfter(new EmailSessionVersionFilter(credentials), org.springframework.security.web.context.SecurityContextHolderFilter.class);
        http.requestCache(cache -> cache.disable())
                .authorizeHttpRequests(auth -> {
                    auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/email/*").permitAll()
                        .requestMatchers("/error", "/oauth2/authorization/google", "/login/oauth2/code/google").permitAll()
                        .requestMatchers("/api/v1/listings/mine").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/reservation-requests/availability").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/api/v1/listings", "/api/v1/listings/*", "/api/v1/listings/*/photos/**", "/api/v1/auth/csrf", "/api/v1/listing-price-options").permitAll()
                        .anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> problem(response, 401))
                        .accessDeniedHandler((request, response, exception) -> problem(response,
                                trust.isAuthenticated(SecurityContextHolder.getContext().getAuthentication()) ? 403 : 401)))
                .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)));
        if (registrations.getIfAvailable() != null) {
            var oidc = new OidcUserService();
            http.oauth2Login(login -> login
                    .defaultSuccessUrl("/", true)
                    .failureHandler((request, response, exception) -> problem(response, 401))
                    .userInfoEndpoint(info -> info.oidcUserService(request -> {
                        var user = oidc.loadUser(request);
                        String displayName = user.getFullName();
                        var accountId = accounts.findOrCreate(user.getIssuer().toExternalForm(), user.getSubject(),
                                displayName == null || displayName.isBlank() ? null : displayName.strip());
                        if (Boolean.TRUE.equals(user.getEmailVerified()) && user.getEmail() != null) {
                            profiles.recordIdentityEmail(accountId, user.getEmail());
                        }
                        var claims = new java.util.HashMap<String, Object>();
                        claims.put("multumescu_account_id", accountId.toString());
                        if (user.getPicture() != null) {
                            claims.put("picture", user.getPicture());
                        }
                        return new DefaultOidcUser(user.getAuthorities(), user.getIdToken(),
                                new OidcUserInfo(claims),
                                "multumescu_account_id");
                    })));
        }
        return http.build();
    }

    private static void problem(HttpServletResponse response, int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        String title = status == 401 ? "Unauthorized" : "Forbidden";
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d}
                """.formatted(title, status));
    }
}
