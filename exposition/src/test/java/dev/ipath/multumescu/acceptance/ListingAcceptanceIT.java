package dev.ipath.multumescu.acceptance;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListingAcceptanceIT {
    @Test
    void runsListingAcceptanceScenarios() {
        byte status = Main.run(new String[]{
                "--glue", "dev.ipath.multumescu.acceptance",
                "--plugin", "pretty",
                "--plugin", "junit:target/cucumber/listing.xml",
                "classpath:features/listing"
        }, getClass().getClassLoader());
        assertEquals(0, status, "Cucumber acceptance scenarios must pass");
    }
}
