package com.vitta.vittaBackend.controller;

import com.vitta.vittaBackend.config.ApiErrorResponses;
import com.vitta.vittaBackend.dto.request.auth.LoginDTORequest;
import com.vitta.vittaBackend.dto.response.auth.LoginDTOResponse;
import com.vitta.vittaBackend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login e sessão.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Entrar", description = "Recebe e-mail e senha e devolve o token JWT (válido por 30 dias) com os dados do usuário. Envie o token no header `Authorization: Bearer <token>`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login feito.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = LoginDTOResponse.class))),
            @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION),
            @ApiResponse(responseCode = "401", ref = ApiErrorResponses.INVALID_CREDENTIALS)
    })
    public ResponseEntity<LoginDTOResponse> login(@RequestBody @Valid LoginDTORequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
