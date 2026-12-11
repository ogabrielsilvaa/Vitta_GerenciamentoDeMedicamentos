package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.auth.LoginDTORequest;
import com.vitta.vittaBackend.dto.response.auth.AuthDTOResponse;
import com.vitta.vittaBackend.entity.User;
import com.vitta.vittaBackend.security.UserDetailsImpl;
import com.vitta.vittaBackend.service.security.JwtTokenService;
import com.vitta.vittaBackend.service.security.RefreshTokenService;
import com.vitta.vittaBackend.service.security.RefreshTokenService.Rotation;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Login, renovação e logout. Cada login abre uma sessão nova (access token + refresh token).
 * Credenciais inválidas ou conta {@code INACTIVE} no login geram {@code AuthenticationException} (401).
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            UserService userService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.userService = userService;
    }

    public AuthDTOResponse login(LoginDTORequest request) {
        String email = UserService.normalizeEmail(request.email());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = ((UserDetailsImpl) authentication.getPrincipal()).getUser();

        UUID sessionId = UUID.randomUUID();
        String refreshToken = refreshTokenService.issue(user, sessionId);
        return response(user, sessionId, refreshToken);
    }

    /** @throws com.vitta.vittaBackend.exception.SessionExpiredException se o refresh token não valer mais */
    public AuthDTOResponse refresh(String refreshToken) {
        Rotation rotation = refreshTokenService.rotate(refreshToken);
        return response(rotation.user(), rotation.sessionId(), rotation.refreshToken());
    }

    /** Encerra a sessão do refresh token; token desconhecido ou já encerrado não gera erro. */
    public void logout(String refreshToken) {
        refreshTokenService.revokeSession(refreshToken);
    }

    private AuthDTOResponse response(User user, UUID sessionId, String refreshToken) {
        String accessToken = jwtTokenService.generateToken(user, sessionId);
        return new AuthDTOResponse(accessToken, refreshToken, userService.toResponse(user));
    }
}
