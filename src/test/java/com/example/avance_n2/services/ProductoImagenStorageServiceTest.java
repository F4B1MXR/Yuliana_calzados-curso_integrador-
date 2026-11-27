package com.example.avance_n2.services;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class ProductoImagenStorageServiceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void storesValidJpegWithGeneratedName() throws Exception {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.jpg",
            "image/jpeg",
            new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00
            }
        );

        String publicPath = service.guardar(image);
        Path storedFile = tempDirectory.resolve(
            publicPath.substring("/uploads/productos/".length())
        );

        assertTrue(publicPath.startsWith("/uploads/productos/"));
        assertTrue(publicPath.endsWith(".jpg"));
        assertTrue(Files.exists(storedFile));
    }

    @Test
    void rejectsFilesThatAreNotSupportedImages() {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.jpg",
            "image/jpeg",
            "not an image".getBytes()
        );

        assertThrows(IllegalArgumentException.class, () -> service.guardar(image));
    }

    @Test
    void storesValidPngWithPngExtension() throws Exception {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.png",
            "image/png",
            new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
            }
        );

        String publicPath = service.guardar(image);

        assertTrue(publicPath.startsWith("/uploads/productos/"));
        assertTrue(publicPath.endsWith(".png"));
        assertTrue(Files.exists(
            tempDirectory.resolve(publicPath.substring(
                "/uploads/productos/".length()
            ))
        ));
    }

    @Test
    void storesValidWebpWithWebpExtension() throws Exception {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        byte[] webp = new byte[12];
        webp[0] = 'R';
        webp[1] = 'I';
        webp[2] = 'F';
        webp[3] = 'F';
        webp[8] = 'W';
        webp[9] = 'E';
        webp[10] = 'B';
        webp[11] = 'P';

        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.webp",
            "image/webp",
            webp
        );

        String publicPath = service.guardar(image);

        assertTrue(publicPath.endsWith(".webp"));
    }

    @Test
    void emptyImageReturnsNull() throws Exception {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "vacio.jpg",
            "image/jpeg",
            new byte[0]
        );

        assertTrue(service.guardar(image) == null);
    }

    @Test
    void rejectsImagesOverFiveMegabytes() {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(tempDirectory.toString());
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "grande.jpg",
            "image/jpeg",
            new byte[5 * 1024 * 1024 + 1]
        );

        IllegalArgumentException error = assertThrows(
            IllegalArgumentException.class,
            () -> service.guardar(image)
        );
        assertTrue(error.getMessage().contains("5 MB"));
    }
}
