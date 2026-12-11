package com.vitta.vittaBackend.dto.response.user;

import com.vitta.vittaBackend.entity.User;

/** Resumo do usuário usado dentro das respostas de outras entidades. */
public record UserSummaryDTOResponse(
        Integer id,
        String name
) {

    public static UserSummaryDTOResponse of(User user) {
        return new UserSummaryDTOResponse(user.getId(), user.getName());
    }
}
