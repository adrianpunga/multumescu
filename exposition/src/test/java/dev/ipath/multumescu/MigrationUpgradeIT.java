package dev.ipath.multumescu;

import java.sql.DriverManager;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class MigrationUpgradeIT {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @Test
    void upgradesNamespaceOnlyDatabaseWithoutLosingHistoryOrExistingData() throws Exception {
        try (var connection = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var liquibase = new Liquibase("db/changelog/db.changelog-master.yaml",
                     new ClassLoaderResourceAccessor(), new JdbcConnection(connection))) {
            liquibase.update(1, new Contexts(), new LabelExpression());
            String checksum;
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE TABLE multumescu.upgrade_probe (value text NOT NULL)");
                statement.execute("INSERT INTO multumescu.upgrade_probe VALUES ('preserve-me')");
                connection.commit();
                try (var rows = statement.executeQuery("SELECT md5sum FROM public.databasechangelog")) {
                    assertTrue(rows.next());
                    checksum = rows.getString(1);
                    assertFalse(rows.next());
                }
            }
            liquibase.update(18, new Contexts(), new LabelExpression());
            try (var statement = connection.createStatement()) {
                statement.execute("INSERT INTO multumescu.app_user (id, identity_issuer, identity_subject, identity_email) VALUES ('11111111-1111-1111-1111-111111111111', 'urn:upgrade', 'legacy', 'legacy@example.invalid')");
                statement.execute("INSERT INTO multumescu.wallet_entry (id, account_id, amount) VALUES ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111', 500)");
                connection.commit();
            }
            liquibase.update(new Contexts(), new LabelExpression());
            liquibase.update(new Contexts(), new LabelExpression());
            try (var statement = connection.createStatement()) {
                try (var rows = statement.executeQuery("SELECT count(*) FROM public.databasechangelog")) {
                    assertTrue(rows.next());
                    assertEquals(22, rows.getInt(1));
                }
                try (var rows = statement.executeQuery("SELECT md5sum FROM public.databasechangelog WHERE id='0001-create-application-schema'")) {
                    assertTrue(rows.next());
                    assertEquals(checksum, rows.getString(1));
                }
                try (var rows = statement.executeQuery("SELECT value FROM multumescu.upgrade_probe")) {
                    assertTrue(rows.next());
                    assertEquals("preserve-me", rows.getString(1));
                }
                try (var rows = statement.executeQuery("SELECT amount, operation, reference_id FROM multumescu.wallet_entry WHERE id='22222222-2222-2222-2222-222222222222'")) {
                    assertTrue(rows.next());
                    assertEquals(500, rows.getLong(1));
                    assertEquals("LEGACY", rows.getString(2));
                    assertNull(rows.getObject(3));
                }
                try (var rows = statement.executeQuery("SELECT identity_email, contact_email FROM multumescu.app_user WHERE id='11111111-1111-1111-1111-111111111111'")) {
                    assertTrue(rows.next());
                    assertEquals("legacy@example.invalid", rows.getString(1));
                    assertNull(rows.getString(2));
                }
                statement.executeQuery("SELECT id FROM multumescu.listing LIMIT 1").close();
                statement.executeQuery("SELECT id FROM multumescu.listing_photo LIMIT 1").close();
            }
        }
    }
}
