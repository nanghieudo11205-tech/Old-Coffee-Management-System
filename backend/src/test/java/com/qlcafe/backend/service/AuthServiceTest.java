package com.qlcafe.backend.service;

import com.qlcafe.backend.dto.AuthRequest;
import com.qlcafe.backend.dto.AuthResponse;
import com.qlcafe.backend.dto.GoogleAuthRequest;
import com.qlcafe.backend.entity.Account;
import com.qlcafe.backend.repository.AccountRepository;
import com.qlcafe.backend.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_shouldEncodePasswordAndAssignStaffRole() {
        AuthRequest request = new AuthRequest();
        request.setUsername("nhanvien1");
        request.setPassword("Secret123@");

        when(accountRepository.findByUsername("nhanvien1")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret123@")).thenReturn("$2a$10$encoded");

        authService.register(request);

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        assertEquals("nhanvien1", captor.getValue().getUsername());
        assertEquals("$2a$10$encoded", captor.getValue().getPassword());
        assertEquals("STAFF", captor.getValue().getRole());
    }

    @Test
    void register_shouldThrowWhenUsernameAlreadyExists() {
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("123456");

        when(accountRepository.findByUsername("admin")).thenReturn(Optional.of(new Account()));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> authService.register(request));

        assertEquals("Username already exists", ex.getMessage());
    }

    @Test
    void login_shouldReturnJwtAndUserRole() {
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("Admin109205@");

        Authentication auth = mock(Authentication.class);
        Account account = new Account(1, "admin", "$2a$10$hash", "ADMIN");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token-xyz");
        when(accountRepository.findByUsername("admin")).thenReturn(Optional.of(account));

        AuthResponse response = authService.login(request);

        assertEquals("jwt-token-xyz", response.getToken());
        assertEquals("admin", response.getUsername());
        assertEquals("ADMIN", response.getRole());
    }

    @Test
    void loginWithGoogle_shouldThrowWhenTokenBlank() {
        GoogleAuthRequest request = new GoogleAuthRequest("   ");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> authService.loginWithGoogle(request)
        );

        assertEquals("Google ID token không được để trống", ex.getMessage());
    }
}
