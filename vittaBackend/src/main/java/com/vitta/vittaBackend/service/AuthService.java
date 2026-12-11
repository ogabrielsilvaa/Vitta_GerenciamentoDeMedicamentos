package com.vitta.vittaBackend.service;

import com.vitta.vittaBackend.dto.request.auth.LoginDTORequest;
import com.vitta.vittaBackend.dto.response.auth.LoginDTOResponse;
import com.vitta.vittaBackend.security.UserDetailsImpl;
import com.vitta.vittaBackend.service.security.JwtTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Login com e-mail e senha. Credenciais inválidas ou conta {@code INACTIVE} geram
 * {@code AuthenticationException}, que a API devolve como 401.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final UserService userService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            UserService userService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.userService = userService;
    }

    public LoginDTOResponse login(LoginDTORequest request) {
        String email = UserService.normalizeEmail(request.email());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        String token = jwtTokenService.generateToken(userDetails);
        return new LoginDTOResponse(token, userService.toResponse(userDetails.getUser()));
    }
}
