package pl.mkowalik.guestflow.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import pl.mkowalik.guestflow.auth.account.AccountService;
import pl.mkowalik.guestflow.auth.account.enums.AccountRole;
import pl.mkowalik.guestflow.auth.jwt.JwtService;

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
    AccountService accountService;

    @BeforeEach
    void createAccount() {
        accountService.createAndSaveAccount(USERNAME, PASSWORD, AccountRole.SPONSOR);
    }

    // ---------- token ----------

    @Test
    void request_returns401_whenTokenIsExpired() throws Exception {
        String token = jwtService.generateToken(Map.of(), USERNAME, -60_000);

        mockMvc.perform(get("/sponsor/1").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
}
