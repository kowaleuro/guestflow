package pl.mkowalik.guestflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import pl.mkowalik.guestflow.auth.jwt.JwtService;
import pl.mkowalik.guestflow.sponsor.SponsorService;
import pl.mkowalik.guestflow.sponsor.dto.CreateSponsorRequest;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // rolls back the account after each test
class AuthenticationTest {
    private static final String USERNAME = "sponsor@example.com";
    private static final String PASSWORD = "secret123";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtService;

    @Autowired
    SponsorService sponsorService;

    @Autowired
    AuthenticationManager authManager;

    Long sponsorId;

    @BeforeEach
    void createAccount() {
        sponsorId = sponsorService.create(
            new CreateSponsorRequest(USERNAME, USERNAME, PASSWORD)
            ).id();
        // account is created for the new sponsor
    }

    // ---------- login ----------
    @Test void authenticate_returnsAuthenticatedUser_whenPasswordIsCorrect() {
        Authentication result = authManager.authenticate(
            new UsernamePasswordAuthenticationToken(USERNAME, PASSWORD)
        );

        assertThat(result.isAuthenticated()).isTrue();

        assertThat(result.getName()).isEqualTo(USERNAME);

        // possibly returning null. Ignoring warning for test and skipping annotation
        assertThat(result.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .contains("ROLE_SPONSOR");

    }

    @Test void authenticate_returnsException_whenPasswordIsNotCorrect() throws Exception{
        assertThatThrownBy(() -> authManager.authenticate(
            new UsernamePasswordAuthenticationToken(USERNAME, "Incorrect_Password")))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Bad credentials");
    }

    @Test void authenticate_returnsException_whenUnknownUser() throws Exception{
        assertThatThrownBy(() -> authManager.authenticate(
            new UsernamePasswordAuthenticationToken("UknownUser", PASSWORD)))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessage("Bad credentials");
    }

    // ---------- token ----------

    @Test
    void request_returns200_whenTokenIsValid() throws Exception {
        String token = jwtService.generateToken(Map.of(), USERNAME, 60_000);

        mockMvc.perform(get("/sponsor/{id}",sponsorId).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void request_returns401_whenTokenIsExpired() throws Exception {
        String token = jwtService.generateToken(Map.of(), USERNAME, -60_000);

        mockMvc.perform(get("/sponsor/{id}",sponsorId).header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void request_returns401_whenNoToken() throws Exception {

        mockMvc.perform(get("/sponsor/{id}",sponsorId))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void request_returns401_whenMalformedAuthzHeader() throws Exception {
        String token = jwtService.generateToken(Map.of(), USERNAME, 60_000);

        mockMvc.perform(get("/sponsor/{id}",sponsorId).header("Authorization", "Bearer JWT" + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void request_returns401_whenMalformedToken() throws Exception {
        String token = jwtService.generateToken(Map.of(), USERNAME, 60_000);
        String malformedToken = String.join("123", token, "456");

        mockMvc.perform(get("/sponsor/{id}",sponsorId).header("Authorization", "Bearer " + malformedToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void request_returns401_whenIncorrectUsername() throws Exception {
        String token = jwtService.generateToken(Map.of(), "ghost_user@test.pl", 60_000);

        mockMvc.perform(get("/sponsor/{id}",sponsorId).header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

}
