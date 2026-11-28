package com.rms.service;

import com.rms.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Image upload validation (5 MB limit)")
class ImageStorageServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @TempDir
    Path dir;

    private static ImageUpload upload(String name, String type, byte[] bytes) {
        return new ImageUpload(name, type, bytes.length, new ByteArrayInputStream(bytes));
    }

    @Test
    void storesAValidImageUnderARandomName() throws Exception {
        ImageStorageService images = new ImageStorageService(dir);
        String stored = images.store(upload("lab photo.PNG", "image/png", PNG));
        assertTrue(stored.matches("[0-9a-f-]{36}\\.png"));
        assertArrayEquals(PNG, Files.readAllBytes(dir.resolve(stored)));
        assertTrue(images.resolve(stored).isPresent());
    }

    @Test
    void rejectsImagesLargerThanFiveMegabytes() {
        ImageStorageService images = new ImageStorageService(dir);
        byte[] big = new byte[(int) ImageStorageService.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        ValidationException ex = assertThrows(ValidationException.class, () -> images.store(upload("big.png", "image/png", big)));
        assertTrue(ex.getMessage().contains("5 MB"));
    }

    @Test
    void acceptsExactlyFiveMegabytes() {
        ImageStorageService images = new ImageStorageService(dir);
        byte[] max = new byte[(int) ImageStorageService.MAX_BYTES];
        System.arraycopy(PNG, 0, max, 0, PNG.length);
        assertTrue(images.store(upload("max.png", "image/png", max)).endsWith(".png"));
    }

    @Test
    void rejectsFilesThatAreNotReallyImages() {
        ImageStorageService images = new ImageStorageService(dir);
        assertThrows(ValidationException.class, () -> images.store(upload("virus.png", "image/png", "MZ fake exe".getBytes())));
        assertThrows(ValidationException.class, () -> images.store(upload("doc.pdf", "application/pdf", PNG)));
        assertThrows(ValidationException.class, () -> images.store(upload("photo.png", "text/html", PNG)));
    }

    @Test
    void neverServesFilesOutsideTheUploadFolder() {
        ImageStorageService images = new ImageStorageService(dir);
        assertTrue(images.resolve("../../windows/win.ini").isEmpty());
        assertTrue(images.resolve("..\\secret.png").isEmpty());
    }
}
