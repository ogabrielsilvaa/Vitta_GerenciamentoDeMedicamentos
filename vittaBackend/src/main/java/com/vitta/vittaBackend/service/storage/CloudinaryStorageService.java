package com.vitta.vittaBackend.service.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.vitta.vittaBackend.exception.BusinessRuleException;
import com.vitta.vittaBackend.exception.UnsupportedFileTypeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Service
public class CloudinaryStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryStorageService.class);

    private static final String TIPO_ENTREGA = "authenticated";
    private static final String TIPO_RECURSO = "image";
    private static final int LADO_MAXIMO_ARMAZENADO = 1600;
    private static final int LADO_MAXIMO_EXIBIDO = 800;

    private static final byte[] ASSINATURA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] ASSINATURA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] ASSINATURA_RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ASSINATURA_WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final Cloudinary cloudinary;
    private final String pastaRaiz;

    public CloudinaryStorageService(Cloudinary cloudinary, @Value("${storage.pasta-raiz}") String pastaRaiz) {
        this.cloudinary = cloudinary;
        this.pastaRaiz = pastaRaiz;
    }

    @Override
    public String enviarImagem(MultipartFile arquivo, PastaImagem pasta) {
        byte[] conteudo = lerConteudo(arquivo);
        validarFormato(conteudo);

        String pastaDestino = pastaRaiz + "/" + pasta.getNome();
        Map<String, Object> opcoes = Map.of(
                "public_id", pastaDestino + "/" + UUID.randomUUID(),
                "asset_folder", pastaDestino,
                "type", TIPO_ENTREGA,
                "resource_type", TIPO_RECURSO,
                "overwrite", false,
                "transformation", new Transformation<>()
                        .width(LADO_MAXIMO_ARMAZENADO).height(LADO_MAXIMO_ARMAZENADO).crop("limit")
        );

        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(conteudo, opcoes);
            return (String) resultado.get("public_id");
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Falha ao enviar a imagem para o Cloudinary", e);
        }
    }

    @Override
    public String gerarUrlExibicao(String publicId) {
        return cloudinary.url()
                .secure(true)
                .signed(true)
                .type(TIPO_ENTREGA)
                .resourceType(TIPO_RECURSO)
                .transformation(new Transformation<>()
                        .width(LADO_MAXIMO_EXIBIDO).height(LADO_MAXIMO_EXIBIDO).crop("limit")
                        .quality("auto").fetchFormat("auto"))
                .generate(publicId);
    }

    @Override
    public void excluirImagem(String publicId) {
        Map<String, Object> opcoes = Map.of(
                "type", TIPO_ENTREGA,
                "resource_type", TIPO_RECURSO,
                "invalidate", true
        );

        try {
            Map<?, ?> resultado = cloudinary.uploader().destroy(publicId, opcoes);
            if (!"ok".equals(resultado.get("result"))) {
                log.warn("Imagem {} não foi excluída do Cloudinary: {}", publicId, resultado.get("result"));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Falha ao excluir a imagem do Cloudinary", e);
        }
    }

    private byte[] lerConteudo(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessRuleException("Nenhuma foto foi enviada.");
        }
        try {
            return arquivo.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler o arquivo enviado", e);
        }
    }

    private void validarFormato(byte[] conteudo) {
        boolean jpeg = comecaCom(conteudo, ASSINATURA_JPEG, 0);
        boolean png = comecaCom(conteudo, ASSINATURA_PNG, 0);
        boolean webp = comecaCom(conteudo, ASSINATURA_RIFF, 0) && comecaCom(conteudo, ASSINATURA_WEBP, 8);

        if (!jpeg && !png && !webp) {
            throw new UnsupportedFileTypeException("Envie uma foto no formato JPG, PNG ou WebP.");
        }
    }

    private static boolean comecaCom(byte[] conteudo, byte[] assinatura, int posicao) {
        if (conteudo.length < posicao + assinatura.length) {
            return false;
        }
        return Arrays.equals(conteudo, posicao, posicao + assinatura.length, assinatura, 0, assinatura.length);
    }
}
