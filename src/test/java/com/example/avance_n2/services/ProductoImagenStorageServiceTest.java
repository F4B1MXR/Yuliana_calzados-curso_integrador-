package com.example.avance_n2.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class ProductoImagenStorageServiceTest {

    @Test
    void uploadsValidJpegToProductsFolderAndReturnsSecureUrl() throws Exception {
        Cloudinary cloudinary = mock(Cloudinary.class);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(
            Map.of("secure_url", "https://res.cloudinary.com/demo/image/upload/productos/item.jpg")
        );
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(cloudinary);
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.jpg",
            "image/jpeg",
            new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00
            }
        );

        String imageUrl = service.guardar(image);

        assertEquals(
            "https://res.cloudinary.com/demo/image/upload/productos/item.jpg",
            imageUrl
        );
        verify(uploader).upload(any(byte[].class), org.mockito.ArgumentMatchers.argThat(
            params -> "productos".equals(params.get("folder"))
        ));
    }

    @Test
    void rejectsFilesThatAreNotSupportedImages() {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(null);
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.jpg",
            "image/jpeg",
            "not an image".getBytes()
        );

        assertThrows(IllegalArgumentException.class, () -> service.guardar(image));
    }

    @Test
    void acceptsValidPng() throws Exception {
        Cloudinary cloudinary = mock(Cloudinary.class);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(
            Map.of("secure_url", "https://res.cloudinary.com/demo/image/upload/productos/item.png")
        );
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(cloudinary);
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.png",
            "image/png",
            new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
            }
        );

        assertTrue(service.guardar(image).endsWith(".png"));
    }

    @Test
    void acceptsValidWebp() throws Exception {
        Cloudinary cloudinary = mock(Cloudinary.class);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(
            Map.of("secure_url", "https://res.cloudinary.com/demo/image/upload/productos/item.webp")
        );
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(cloudinary);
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

        assertTrue(service.guardar(image).endsWith(".webp"));
    }

    @Test
    void emptyImageReturnsNullWithoutCloudinaryCredentials() throws Exception {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(null);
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
            new ProductoImagenStorageService(null);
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

    @Test
    void reportsMissingCloudinaryConfigurationWhenUploadingValidImage() {
        ProductoImagenStorageService service =
            new ProductoImagenStorageService(null);
        MockMultipartFile image = new MockMultipartFile(
            "imagen",
            "producto.jpg",
            "image/jpeg",
            new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00
            }
        );

        IllegalStateException error = assertThrows(
            IllegalStateException.class,
            () -> service.guardar(image)
        );

        assertTrue(error.getMessage().contains("CLOUDINARY_API_SECRET"));
    }
}
