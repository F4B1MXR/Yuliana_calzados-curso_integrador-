package com.example.avance_n2.services;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Sube las imágenes de productos a Cloudinary tras validar su tipo y tamaño.
 */
@Service
public class ProductoImagenStorageService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final Cloudinary cloudinary;

    @Autowired
    public ProductoImagenStorageService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {
        this(createCloudinary(cloudName, apiKey, apiSecret));
    }

    ProductoImagenStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public String guardar(MultipartFile imagen) throws IOException {
        if (imagen == null || imagen.isEmpty()) {
            return null;
        }

        if (imagen.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                "La imagen no puede superar los 5 MB"
            );
        }

        byte[] contenido = imagen.getBytes();
        detectarExtension(contenido);

        if (cloudinary == null) {
            throw new IllegalStateException(
                "Cloudinary no está configurado. Define CLOUDINARY_CLOUD_NAME, "
                    + "CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET."
            );
        }

        Map<?, ?> resultado = cloudinary.uploader().upload(
            contenido,
            ObjectUtils.asMap(
                "folder", "productos",
                "public_id", UUID.randomUUID().toString(),
                "overwrite", false,
                "resource_type", "image"
            )
        );
        Object urlSegura = resultado.get("secure_url");
        if (!(urlSegura instanceof String url) || !StringUtils.hasText(url)) {
            throw new IOException(
                "Cloudinary no devolvió una URL segura para la imagen."
            );
        }

        return url;
    }

    private static Cloudinary createCloudinary(
            String cloudName,
            String apiKey,
            String apiSecret) {
        if (!StringUtils.hasText(cloudName)
                || !StringUtils.hasText(apiKey)
                || !StringUtils.hasText(apiSecret)) {
            return null;
        }

        return new Cloudinary(ObjectUtils.asMap(
            "cloud_name", cloudName,
            "api_key", apiKey,
            "api_secret", apiSecret,
            "secure", true
        ));
    }

    private String detectarExtension(byte[] contenido) {
        if (esPng(contenido)) {
            return ".png";
        }
        if (esJpeg(contenido)) {
            return ".jpg";
        }
        if (esWebp(contenido)) {
            return ".webp";
        }

        throw new IllegalArgumentException(
            "El archivo debe ser una imagen PNG, JPG o WEBP válida"
        );
    }

    private boolean esPng(byte[] contenido) {
        byte[] firma = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        };
        if (contenido.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (contenido[i] != firma[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean esJpeg(byte[] contenido) {
        return contenido.length >= 3
            && (contenido[0] & 0xFF) == 0xFF
            && (contenido[1] & 0xFF) == 0xD8
            && (contenido[2] & 0xFF) == 0xFF;
    }

    private boolean esWebp(byte[] contenido) {
        return contenido.length >= 12
            && contenido[0] == 'R'
            && contenido[1] == 'I'
            && contenido[2] == 'F'
            && contenido[3] == 'F'
            && contenido[8] == 'W'
            && contenido[9] == 'E'
            && contenido[10] == 'B'
            && contenido[11] == 'P';
    }
}
