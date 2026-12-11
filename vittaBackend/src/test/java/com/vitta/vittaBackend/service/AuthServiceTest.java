package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.auth.LoginDTORequest;
import com.vitta.vittaBackend.dto.response.auth.LoginDTOResponse;
import com.vitta.vittaBackend.dto.response.user.UserDTOResponse;
import com.vitta.vittaBackend.entity.User;
import com.vitta.vittaBackend.security.UserDetailsImpl;
import com.vitta.vittaBackend.service.security.JwtTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Deve autenticar com e-mail normalizado e devolver token e dados do usuário")
    void shouldLoginWithNormalizedEmail() {
        User user = new User();
        user.setId(1);
        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(jwtTokenService.generateToken(userDetails)).thenReturn("token.jwt");
        UserDTOResponse userResponse = new UserDTOResponse(1, "João", "11999999999", "joao@email.com", null);
        when(userService.toResponse(user)).thenReturn(userResponse);

        LoginDTOResponse response = authService.login(new LoginDTORequest(" Joao@Email.com ", "senha1234"));

        assertEquals("token.jwt", response.token());
        assertEquals(userResponse, response.user());
        verify(authenticationManager).authenticate(argThat(auth -> "joao@email.com".equals(auth.getPrincipal())));
    }

    @Test
    @DisplayName("Credenciais inválidas não geram token")
    void shouldNotGenerateTokenWithBadCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("inválidas"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginDTORequest("joao@email.com", "errada")));
        verifyNoInteractions(jwtTokenService);
    }
}
