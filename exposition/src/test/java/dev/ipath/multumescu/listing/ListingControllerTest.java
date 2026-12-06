package dev.ipath.multumescu.listing;

import dev.ipath.multumescu.account.AccountProvisioning;
import dev.ipath.multumescu.account.api.SecurityConfiguration;
import dev.ipath.multumescu.listing.api.ListingController;
import org.springframework.context.annotation.Import;
import dev.ipath.multumescu.listing.application.ListingUseCases;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ListingController.class)
@Import(SecurityConfiguration.class)
class ListingControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ListingUseCases listings;
    @MockitoBean
    private AccountProvisioning accounts;
    @MockitoBean
    private dev.ipath.multumescu.account.AccountProfiles profiles;
    @MockitoBean
    private dev.ipath.multumescu.account.EmailCredentials credentials;

    @Test
    void rejectsBlankTitleBeforeCallingTheUseCase() throws Exception {
        mvc.perform(post("/api/v1/listings")
                        .with(user("00000000-0000-0000-0000-000000000001")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" ","description":"A sturdy chair","category":"Furniture",
                                 "condition":"GOOD","priceCredits":20,"locality":"Bucharest"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("title"));
        verifyNoInteractions(listings);
    }
}
