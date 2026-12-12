package pl.mkowalik.guestflow.auth.account;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;


import pl.mkowalik.guestflow.auth.account.enums.AccountRole;
import pl.mkowalik.guestflow.auth.account.exceptions.AccountConflictException;


@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {
    private static final String USERNAME = "test@test.pl";
    private static final String PASSWORD = "12345678Test";
    private static final String MOCK_HASH = "MOCKHASH123";

    @InjectMocks
    AccountService accountService;

    @Captor
    ArgumentCaptor<Account> accountCaptor;

    // Dependency Injections
    @Mock
    AccountRepository accountRepository;
    @Mock
    PasswordEncoder passwordEncoder;

    // ---------- createAndSaveAccount ----------

    @ParameterizedTest
    @EnumSource(AccountRole.class)
    void createAndSaveAccount_savesAndReturnsAccount_whenUsernameIsNew(AccountRole role) {
        given(accountRepository.existsByUsername(USERNAME))
            .willReturn(false);
        
        given(passwordEncoder.encode(PASSWORD))
            .willReturn(MOCK_HASH); 
        
        Account saved = accountService.createAndSaveAccount(USERNAME, PASSWORD, role);
        
        then(accountRepository).should().save(saved);

        assertThat(saved.getUsername()).isEqualTo(USERNAME);

        assertThat(saved.getPasswordHash()).isEqualTo(MOCK_HASH);

        assertThat(saved.getRole()).isEqualTo(role);
    }

    @ParameterizedTest
    @EnumSource(AccountRole.class)
    void create_throwsConflict_whenUserNameAlreadyExist(AccountRole role) {
        given(accountRepository.existsByUsername(USERNAME))
            .willReturn(true);
        
        String errorMessage = String.format("Account with userName: %s already exists.",USERNAME);
        assertThatThrownBy(() -> accountService.createAndSaveAccount(USERNAME, PASSWORD, role))
            .isInstanceOf(AccountConflictException.class)
            .hasMessage(errorMessage);
        
        then(accountRepository).should(never()).save(any());
    }

    // ---------- loadUserByUsername ----------
    @ParameterizedTest
    @EnumSource(AccountRole.class)
    void loadUserByUsername_returnsUserDetails_whenAccountExists(AccountRole role) {
        Account account = new Account(USERNAME, MOCK_HASH, role);
        
        given(accountRepository.findByUsername(USERNAME))
            .willReturn(Optional.of(account));
        
        UserDetails rUserDetails = accountService.loadUserByUsername(USERNAME);

        assertThat(rUserDetails.getUsername()).isEqualTo(USERNAME);
        assertThat(rUserDetails.getPassword()).isEqualTo(MOCK_HASH);
        assertThat(rUserDetails.getAuthorities())
            .extracting("authority")
            .contains("ROLE_" + role.name());
    }

    @Test
    void loadUserByUsername_throwsNotFound_whenAccountNotFound() {        
        given(accountRepository.findByUsername(USERNAME))
            .willReturn(Optional.empty());
        
        String errorMessage = String.format("Account with userName: %s does not exist.",USERNAME);
        assertThatThrownBy(() -> accountService.loadUserByUsername(USERNAME))
            .isInstanceOf(UsernameNotFoundException.class)
            .hasMessage(errorMessage);
    }

}
