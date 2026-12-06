package dev.ipath.multumescu;

import dev.ipath.multumescu.account.AccountProvisioning;
import dev.ipath.multumescu.listing.domain.ItemCondition;
import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.ListingRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.UUID;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@Testcontainers
class DatabaseInitializationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private SpringLiquibase liquibase;

    @Autowired
    private ListingRepository listings;

    @Autowired
    private AccountProvisioning accounts;

    @Test
    void repeatedExternalSignInReturnsTheSameLocalAccount() {
        String issuer = "https://accounts.google.com";
        String subject = UUID.randomUUID().toString();
        UUID account = accounts.findOrCreate(issuer, subject);

        assertEquals(account, accounts.findOrCreate(issuer, subject));
        assertEquals(1, jdbc.queryForObject("""
                SELECT count(*) FROM multumescu.app_user
                WHERE identity_issuer = ? AND identity_subject = ?
                """, Integer.class, issuer, subject));
    }

    @Test
    void listingAdapterPersistsAndRehydratesTheDomainModel() {
        Instant now = Instant.parse("2026-11-11T10:00:00Z");
        Listing listing = new Listing(UUID.randomUUID(), accounts.findOrCreate("test", "listing-owner"), "Chair", "A sturdy chair",
                "Furniture", ItemCondition.GOOD, 20, "Bucharest", 0, now, now);
        assertEquals(listing, listings.create(listing));
        assertEquals(listing, listings.findById(listing.id()).orElseThrow());
    }

    @Test
    void initializesPostgresAndJpaWithListingTable() {
        assertTrue(entityManagerFactory.isOpen());
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.schemata WHERE schema_name = 'multumescu'",
                Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'multumescu' AND table_name = 'listing'",
                Integer.class));
    }

    @Test
    void secondMigrationRunDoesNotReapplyChanges() throws Exception {
        liquibase.afterPropertiesSet();
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM public.databasechangelog WHERE id = '0001-create-application-schema'",
                Integer.class));
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM public.databasechangeloglock WHERE locked = true",
                Integer.class));
    }
}
