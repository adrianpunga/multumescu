package dev.ipath.multumescu.config;

import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import dev.ipath.multumescu.listing.application.ListingPricePolicy;
import dev.ipath.multumescu.listing.application.ListingService;
import dev.ipath.multumescu.listing.domain.ListingRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {
    @Bean
    Clock clock() { return Clock.systemUTC(); }

    @Bean
    ListingService listingService(ListingRepository repository, Clock clock, ListingPricePolicy prices) {
        return new ListingService(repository, clock, prices);
    }

    @Bean
    ListingPricePolicy listingPricePolicy(
            @Value("${multumescu.listing.allowed-prices:0,10,50,100,500}") List<Long> values) {
        return new ListingPricePolicy(values);
    }
}
