package org.githubio.desktop_beleza.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import io.github.cdimascio.dotenv.Dotenv;

import java.io.File;
import java.io.IOException;
import java.util.Map;

public class CloudinaryService {

    private static final Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
    private final Cloudinary cloudinary;

    public CloudinaryService() {
        String cloudinaryUrl = obterConfig("CLOUDINARY_URL");
        if (cloudinaryUrl != null && !cloudinaryUrl.isBlank()) {
            this.cloudinary = new Cloudinary(cloudinaryUrl);
        } else {
            this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                    "cloud_name", obterConfig("CLOUDINARY_CLOUD_NAME"),
                    "api_key", obterConfig("CLOUDINARY_API_KEY"),
                    "api_secret", obterConfig("CLOUDINARY_API_SECRET"),
                    "secure", true
            ));
        }
    }

    public String uploadImagemProcedimento(File arquivo) throws IOException {
        if (arquivo == null || !arquivo.exists()) {
            throw new IOException("Arquivo de imagem não encontrado.");
        }

        Map<?, ?> resultado = cloudinary.uploader().upload(
                arquivo,
                ObjectUtils.asMap(
                        "folder", "senac_beleza/procedimentos",
                        "resource_type", "image"
                )
        );

        Object secureUrl = resultado.get("secure_url");
        if (secureUrl == null) {
            throw new IOException("O Cloudinary não retornou a URL da imagem.");
        }
        return secureUrl.toString();
    }

    private String obterConfig(String chave) {
        String valor = dotenv.get(chave);
        return (valor != null && !valor.isBlank()) ? valor : dotenv.get(chave);
    }
}