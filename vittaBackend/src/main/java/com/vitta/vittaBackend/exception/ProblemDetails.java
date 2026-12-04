package com.vitta.vittaBackend.exception;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

public final class ProblemDetails {

    private ProblemDetails() {
    }

    public static ProblemDetail of(HttpStatusCode status, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title(status));
        return problem;
    }

    public static ProblemDetail of(HttpStatusCode status) {
        return of(status, defaultDetail(status));
    }

    public static String title(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Dados inválidos";
            case 401 -> "Não autenticado";
            case 403 -> "Acesso negado";
            case 404 -> "Não encontrado";
            case 405 -> "Ação não permitida";
            case 409 -> "Conflito";
            case 413 -> "Arquivo muito grande";
            case 415 -> "Formato não suportado";
            case 422 -> "Operação não permitida";
            default -> status.is5xxServerError() ? "Erro interno" : "Erro na requisição";
        };
    }

    public static String defaultDetail(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Algum dado enviado é inválido. Confira as informações e tente novamente.";
            case 401 -> "Você precisa entrar na sua conta para continuar.";
            case 403 -> "Você não tem permissão para fazer isso.";
            case 404 -> "Não encontramos o que você procurou.";
            case 405 -> "Esta ação não está disponível.";
            case 413 -> "O arquivo enviado é grande demais.";
            case 415 -> "O formato do arquivo enviado não é aceito.";
            default -> status.is5xxServerError()
                    ? "Ocorreu um erro inesperado. Tente novamente em alguns instantes."
                    : "Não foi possível concluir a ação. Tente novamente.";
        };
    }
}
