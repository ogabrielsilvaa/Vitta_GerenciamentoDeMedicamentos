package com.vitta.vittaBackend.service.storage;

public enum PastaImagem {
    USERS("users"),
    MEDICATIONS("medications");

    private final String nome;

    PastaImagem(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }
}
