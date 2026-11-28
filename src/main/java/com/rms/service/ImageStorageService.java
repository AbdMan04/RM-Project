package com.rms.service;

import com.rms.exception.ValidationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Validates and stores resource images outside the web application folder.
 * Checks: maximum 5 MB, allowed extension, allowed content type, and the file
 * really starts with a JPEG / PNG / GIF signature (a renamed .exe is rejected).
 * Files get a random name, so user-supplied names never reach the file system.
 */
public class ImageStorageService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif");
    private static final Set<String> CONTENT_TYPES = Set.of("image/jpeg", "image/pjpeg", "image/png", "image/gif");
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|gif)$");

    private final Path directory;

    public ImageStorageService(Path directory) {
        this.directory = directory;
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create upload folder " + directory, e);
        }
    }

    public Path getDirectory() {
        return directory;
    }

    /** Validates the upload and saves it; returns the stored file name. */
    public String store(ImageUpload upload) {
        if (upload.size() > MAX_BYTES) {
            throw new ValidationException("The image is too large. The maximum size is 5 MB.");
        }
        String original = upload.fileName() == null ? "" : upload.fileName();
        String extension = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!EXTENSIONS.contains(extension)) {
            throw new ValidationException("Only JPG, PNG or GIF images are allowed.");
        }
        String contentType = upload.contentType() == null ? "" : upload.contentType().toLowerCase(Locale.ROOT);
        if (!CONTENT_TYPES.contains(contentType)) {
            throw new ValidationException("The uploaded file is not a supported image type.");
        }

        byte[] bytes;
        try (InputStream in = upload.content()) {
            bytes = in.readNBytes((int) MAX_BYTES + 1);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded image", e);
        }
        if (bytes.length == 0) {
            throw new ValidationException("The uploaded image is empty.");
        }
        if (bytes.length > MAX_BYTES) {
            throw new ValidationException("The image is too large. The maximum size is 5 MB.");
        }
        String detected = detectFormat(bytes);
        if (detected == null) {
            throw new ValidationException("The uploaded file is not a valid JPG, PNG or GIF image.");
        }

        String storedName = UUID.randomUUID() + "." + detected;
        try {
            Files.write(directory.resolve(storedName), bytes);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the image", e);
        }
        return storedName;
    }

    /** Returns the file only for names this service generated (prevents path traversal). */
    public Optional<Path> resolve(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return Optional.empty();
        }
        Path file = directory.resolve(storedName);
        return Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    public void delete(String storedName) {
        resolve(storedName).ifPresent(file -> {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // an orphaned image file is harmless
            }
        });
    }

    /** Identifies the image by its magic bytes; {@code null} when unknown. */
    static String detectFormat(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "png";
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return "gif";
        }
        return null;
    }

    public static String contentTypeOf(String storedName) {
        if (storedName.endsWith(".png")) {
            return "image/png";
        }
        if (storedName.endsWith(".gif")) {
            return "image/gif";
        }
        return "image/jpeg";
    }
}
