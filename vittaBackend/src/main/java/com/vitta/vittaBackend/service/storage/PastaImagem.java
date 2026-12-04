package com.vitta.vittaBackend.service.storage;

public enum PastaImagem {
    USUARIOS("usuarios"),
    MEDICAMENTOS("medicamentos");

    private final String nome;

    PastaImagem(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }
}
