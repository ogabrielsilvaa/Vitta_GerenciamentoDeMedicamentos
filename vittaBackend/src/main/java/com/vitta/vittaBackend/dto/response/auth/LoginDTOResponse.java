package com.vitta.vittaBackend.dto.response.auth;

import com.vitta.vittaBackend.dto.response.user.UserDTOResponse;
import io.swagger.v3.oas.annotations.media.Schema;

public record LoginDTOResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJ2aXR0YS1hcGkifQ.assinatura",
                description = "JWT para o header `Authorization: Bearer <token>`.")
        String token,

        UserDTOResponse user
) {
}
