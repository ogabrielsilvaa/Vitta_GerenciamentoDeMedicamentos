package com.vitta.vittaBackend.service.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /**
     * Valida e envia a imagem, devolvendo o identificador que deve ser salvo no banco.
     */
    String enviarImagem(MultipartFile arquivo, PastaImagem pasta);

    /**
     * Gera a URL de exibição da imagem. A URL é assinada e não deve ser salva no banco.
     */
    String gerarUrlExibicao(String publicId);

    void excluirImagem(String publicId);
}
