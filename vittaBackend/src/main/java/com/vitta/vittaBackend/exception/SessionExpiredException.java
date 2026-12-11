package com.vitta.vittaBackend.exception;

import org.springframework.http.HttpStatus;

/** Refresh token inexistente, expirado, revogado ou reusado: a pessoa precisa entrar de novo (401). */
public class SessionExpiredException extends ApiException {

    public SessionExpiredException() {
        super(HttpStatus.UNAUTHORIZED, "Sua sessão expirou. Entre na sua conta novamente.");
    }
}
