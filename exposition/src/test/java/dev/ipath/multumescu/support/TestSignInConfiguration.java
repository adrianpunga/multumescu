package dev.ipath.multumescu.support;

import dev.ipath.multumescu.account.AccountProvisioning;
import dev.ipath.multumescu.account.AccountProfiles;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.session.web.http.SessionRepositoryFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@TestConfiguration(proxyBeanMethods = false)
public class TestSignInConfiguration {

    @Bean
    FilterRegistrationBean<Filter> testSignIn(ObjectProvider<AccountProvisioning> accounts, ObjectProvider<AccountProfiles> profiles) {
        // Replace only the external identity provider. Application requests still use
        // the production security chain, session repository and CSRF checks.
        Filter filter = (request, response, chain) -> {
            var httpRequest = (HttpServletRequest) request;
            var httpResponse = (HttpServletResponse) response;
            String subject = httpRequest.getParameter("subject");
            var accountId = accounts.getObject().findOrCreate("https://accounts.google.com", subject);
            var profile = profiles.getObject();
            profile.recordIdentityEmail(accountId, subject + "@example.invalid");
            profile.update(accountId, new AccountProfiles.Details("Test", subject, "", "", "", "", ""), null);
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    accountId.toString(), null, List.of()));
            new HttpSessionSecurityContextRepository().saveContext(context, httpRequest, httpResponse);
            httpResponse.setStatus(204);
        };
        var registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/__test/login");
        registration.setOrder(SessionRepositoryFilter.DEFAULT_ORDER + 1);
        return registration;
    }
}
