package pl.mkowalik.guestflow.guest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;

import pl.mkowalik.guestflow.auth.account.AccountService;
import pl.mkowalik.guestflow.auth.config.SecurityConfiguration;
import pl.mkowalik.guestflow.auth.jwt.JwtService;
import pl.mkowalik.guestflow.guest.dto.CreateGuestRequest;
import pl.mkowalik.guestflow.guest.dto.ResponseGuest;
import pl.mkowalik.guestflow.guest.enums.GuestStatus;
import pl.mkowalik.guestflow.guest.enums.GuestType;
import pl.mkowalik.guestflow.guest.exceptions.GuestApprovedStatusConflictException;
import pl.mkowalik.guestflow.guest.exceptions.GuestConflictException;
import pl.mkowalik.guestflow.guest.exceptions.GuestNotFoundException;
import pl.mkowalik.guestflow.sponsor.dto.SponsorSummary;
import pl.mkowalik.guestflow.sponsor.exceptions.SponsorNotFoundException;

import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.List;

@WebMvcTest(GuestController.class)
@Import(SecurityConfiguration.class)
class GuestControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GuestService guestService;

    @MockitoBean
    JwtService jwtService;

    @MockitoBean
    AccountService accountService;

    private static final Long GUEST_ID    = 1L;
    private static final String GUEST_NAME  = "Jan Kowals";
    private static final String GUEST_EMAIL = "jano@example.com";
    private static final Long SPONSOR_ID    = 2L;
    private static final String SPONSOR_NAME  = "sponsor Sponsor";
    private static final String SPONSOR_EMAIL = "sponsor@example.com";
    private static final String BASE_URL = "http://localhost";

    // ---------- getById ----------

    @Test
    @WithMockUser(roles = "SPONSOR")
    void getGuestById_returns200AndJson_whenGuestExists() throws Exception {
        given(guestService.getById(GUEST_ID))
            .willReturn(new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.PENDING_APPROVAL));

        mockMvc.perform(get("/guest/{id}", GUEST_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(GUEST_ID))
            .andExpect(jsonPath("$.name").value(GUEST_NAME))
            .andExpect(jsonPath("$.email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));
    }

    @Test
    @WithMockUser(roles = "SPONSOR")
    void getGuestById_returns404AndProblemDetail_whenGuestDoesNotExist() throws Exception {
        given(guestService.getById(GUEST_ID))
            .willThrow(new GuestNotFoundException(GUEST_ID));

        String errorMessage = String.format("Guest user with id: %s does not exist.",GUEST_ID);
        mockMvc.perform(get("/guest/{id}", GUEST_ID))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Not Found"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    // ---------- getMe ----------
    @Test
    @WithMockUser(username = GUEST_EMAIL, roles = "GUEST")
    void getMe_returns200AndJson_whenMe() throws Exception {
        given(guestService.getByEmail(GUEST_EMAIL))
            .willReturn(new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.PENDING_APPROVAL));

        mockMvc.perform(get("/guest/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(GUEST_ID))
            .andExpect(jsonPath("$.name").value(GUEST_NAME))
            .andExpect(jsonPath("$.email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));
    }

    @Test
    @WithMockUser(username = GUEST_EMAIL, roles = "GUEST")
    void getMe_returns404AndProblemDetail_whenGuestDoesNotExist() throws Exception {
        given(guestService.getByEmail(GUEST_EMAIL))
            .willThrow(new GuestNotFoundException(GUEST_EMAIL));

        String errorMessage = String.format("Guest user with email: %s does not exist.",GUEST_EMAIL);
        mockMvc.perform(get("/guest/me"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Not Found"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    @Test
    void getMe_returns401_whenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/guest/me"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(guestService);
    }

    // ---------- register ----------

    @Test
    void postRegister_returns201AndJson_whenRegisteredAndSponsored() throws Exception {
        CreateGuestRequest request = new CreateGuestRequest(GUEST_NAME,GUEST_EMAIL,GuestType.SPONSORED, SPONSOR_EMAIL);
        given(guestService.register(request))
            .willReturn(new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.PENDING_APPROVAL, new SponsorSummary(SPONSOR_ID, SPONSOR_NAME, SPONSOR_EMAIL)));

        String jsonBody = String.format(
            """
                {
                "name": "%s", "email": "%s", "type": "%s", "sponsorEmail": "%s"
                }
            """,
            GUEST_NAME, GUEST_EMAIL, GuestType.SPONSORED, SPONSOR_EMAIL
        );
        mockMvc.perform(post("/guest")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonBody))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "%s/guest/%s".formatted(BASE_URL,GUEST_ID)))
            .andExpect(jsonPath("$.id").value(GUEST_ID))
            .andExpect(jsonPath("$.name").value(GUEST_NAME))
            .andExpect(jsonPath("$.email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
            .andExpect(jsonPath("$.sponsorSummary.id").value(SPONSOR_ID))
            .andExpect(jsonPath("$.sponsorSummary.name").value(SPONSOR_NAME))
            .andExpect(jsonPath("$.sponsorSummary.email").value(SPONSOR_EMAIL));
    }

    @Test
    void postRegister_returns201AndJson_whenRegistered() throws Exception {
        CreateGuestRequest request = new CreateGuestRequest(GUEST_NAME,GUEST_EMAIL,GuestType.SELF_REGISTERED);
        given(guestService.register(request))
            .willReturn(new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.PENDING_APPROVAL));

        String jsonBody = String.format(
            """
                {
                "name": "%s", "email": "%s", "type": "%s"
                }
            """,
            GUEST_NAME, GUEST_EMAIL, GuestType.SELF_REGISTERED
        );
        mockMvc.perform(post("/guest")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonBody))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "%s/guest/%s".formatted(BASE_URL,GUEST_ID)))
            .andExpect(jsonPath("$.id").value(GUEST_ID))
            .andExpect(jsonPath("$.name").value(GUEST_NAME))
            .andExpect(jsonPath("$.email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));
    }

    @Test
    void postRegister_returns409AndProblemDetail_whenConflict() throws Exception {
        CreateGuestRequest request = new CreateGuestRequest(GUEST_NAME,GUEST_EMAIL,GuestType.SELF_REGISTERED);
        given(guestService.register(request))
            .willThrow(new GuestConflictException(GUEST_EMAIL));
        
        String jsonBody = String.format(
            """
                {
                "name": "%s", "email": "%s", "type": "%s"
                }
            """,
            GUEST_NAME, GUEST_EMAIL, GuestType.SELF_REGISTERED
        ); 
        
        String errorMessage = String.format("Guest user with email: %s already exists.",GUEST_EMAIL);
        mockMvc.perform(post("/guest")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonBody))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.title").value("Conflict"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    @Test
    void postRegister_returns400andProblemDetail_whenEmailInvalid() throws Exception {
        String jsonBody = String.format(
            """
                {
                "name": "%s", "email": "%s", "type": "%s"
                }
            """,
            GUEST_NAME, "Test.test", GuestType.SELF_REGISTERED
        ); 

        mockMvc.perform(post("/guest")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(guestService);
    }
    

    // ---------- approve ----------

    @Test
    @WithMockUser(roles = "SPONSOR")
    void approve_returns200AndJson_whenStatusChangedToApproved() throws Exception {
        given(guestService.approve(GUEST_ID))
            .willReturn(new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.APPROVED));

        mockMvc.perform(post("/guest/{id}/approve", GUEST_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(GUEST_ID))
            .andExpect(jsonPath("$.name").value(GUEST_NAME))
            .andExpect(jsonPath("$.email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @WithMockUser(roles = "SPONSOR")
    void approve_returns404AndProblemDetail_whenGuestNotFound() throws Exception {
        given(guestService.approve(GUEST_ID))
            .willThrow(new GuestNotFoundException(GUEST_ID));

        String errorMessage = String.format("Guest user with id: %s does not exist.",GUEST_ID);
        
        mockMvc.perform(post("/guest/{id}/approve",GUEST_ID))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Not Found"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    @Test
    @WithMockUser(roles = "SPONSOR")
    void approve_returns409AndProblemDetail_whenGuestAlreadyApproved() throws Exception {
        given(guestService.approve(GUEST_ID))
            .willThrow(new GuestApprovedStatusConflictException(GUEST_ID));

        String errorMessage = String.format("Guest user with id: %s is already approved.",GUEST_ID);
        
        mockMvc.perform(post("/guest/{id}/approve",GUEST_ID))
            .andExpect(status().isConflict())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.title").value("Conflict"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    // ---------- getBySponsor ----------
    @Test
    @WithMockUser(roles = "SPONSOR")
    void getBySponsor_returns200AndJson_whenGuestsLinked() throws Exception {
        ResponseGuest g1 = new ResponseGuest(GUEST_ID, GUEST_NAME, GUEST_EMAIL, GuestStatus.PENDING_APPROVAL);
        ResponseGuest g2 = new ResponseGuest(GUEST_ID, GUEST_NAME, "jan2@test.pl", GuestStatus.PENDING_APPROVAL);
        List<ResponseGuest> guests = List.of(g1, g2);
        given(guestService.getBySponsor(SPONSOR_ID))
            .willReturn(guests);

        mockMvc.perform(get("/guest/getSponsored/{sponsorId}", SPONSOR_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].name").value(GUEST_NAME))
            .andExpect(jsonPath("$[0].email").value(GUEST_EMAIL))
            .andExpect(jsonPath("$[1].name").value(GUEST_NAME));
    }
    
    @Test
    @WithMockUser(roles = "SPONSOR")
    void getBySponsor_returns200AndJson_whenNoGuestsLinked() throws Exception {
        given(guestService.getBySponsor(SPONSOR_ID))
            .willReturn(new ArrayList<>());

        mockMvc.perform(get("/guest/getSponsored/{sponsorId}", SPONSOR_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "SPONSOR")
    void getBySponsor_returns404AndProblemDetail_whenSponsorNotFound() throws Exception {
        given(guestService.getBySponsor(SPONSOR_ID))
            .willThrow(new SponsorNotFoundException(SPONSOR_ID));

        String errorMessage = String.format("Sponsor with id: %s does not exist.",SPONSOR_ID);
        mockMvc.perform(get("/guest/getSponsored/{sponsorId}", SPONSOR_ID))
            .andExpect(status().isNotFound())
            .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Not Found"))
            .andExpect(jsonPath("$.detail").value(errorMessage));
    }
}
