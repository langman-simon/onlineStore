package com.hyperion.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageStorageServiceImplTest {

    @TempDir
    Path tempDir;

    private ImageStorageService imageStorageService;

    @BeforeEach
    void setUp() {
        imageStorageService = new ImageStorageServiceImpl(tempDir);
    }

    // Tests de validation des images et des formats autorisés

    @Test
    void shouldRejectNullImage() {
        assertThatThrownBy(() ->
                imageStorageService.saveProductImage(null)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.image.required");
    }

    @Test
    void shouldRejectEmptyImage() {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "product.png",
                "image/png",
                new byte[0]
        );

        assertThatThrownBy(() ->
                imageStorageService.saveProductImage(image)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.image.required");
    }

    @Test
    void shouldRejectUnsupportedImageFormat() {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "product.gif",
                "image/gif",
                new byte[]{1, 2, 3}
        );

        assertThatThrownBy(() ->
                imageStorageService.saveProductImage(image)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.image.format");
    }

    // Test de sauvegarde d'une image et de normalisation de son extension

    @Test
    void shouldSaveValidImage() {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "product.PNG",
                "image/png",
                new byte[]{1, 2, 3}
        );

        String path = imageStorageService.saveProductImage(image);

        assertThat(path)
                .startsWith("/uploads/weapons/")
                .endsWith(".png");

        String storedFilename = path.substring("/uploads/weapons/".length());
        assertThat(tempDir.resolve(storedFilename)).exists();
    }

    // Tests de sauvegarde des images sans extension

    @Test
    void shouldSaveImageWithoutExtension() {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "product",
                "image/png",
                new byte[]{1, 2, 3}
        );

        String path = imageStorageService.saveProductImage(image);
        String filename = path.substring("/uploads/weapons/".length());

        assertThat(filename).doesNotContain(".");
        assertThat(tempDir.resolve(filename)).exists();
    }

    @Test
    void shouldSaveImageWithoutOriginalFilename() {
        MultipartFile image = mock(MultipartFile.class);

        when(image.getOriginalFilename()).thenReturn(null);
        when(image.getContentType()).thenReturn("image/png");

        try {
            when(image.getInputStream()).thenReturn(
                    new java.io.ByteArrayInputStream(new byte[]{1, 2, 3})
            );
        } catch (IOException e) {
            throw new AssertionError(e);
        }

        String path = imageStorageService.saveProductImage(image);
        String filename = path.substring("/uploads/weapons/".length());

        assertThat(filename).doesNotContain(".");
        assertThat(tempDir.resolve(filename)).exists();
    }

    // Tests de gestion des erreurs liées au stockage des images

    @Test
    void shouldRejectInvalidUploadDirectory() throws IOException {
        Path file = Files.createFile(tempDir.resolve("invalid"));

        assertThatThrownBy(() ->
                new ImageStorageServiceImpl(file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("error.image.folder");
    }

    @Test
    void shouldHandleImageSaveFailure() throws IOException {
        MultipartFile image = mock(MultipartFile.class);

        when(image.getContentType()).thenReturn("image/png");
        when(image.getOriginalFilename()).thenReturn("product.png");
        when(image.getInputStream()).thenThrow(new IOException());

        assertThatThrownBy(() ->
                imageStorageService.saveProductImage(image))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("error.image.save");
    }
}
