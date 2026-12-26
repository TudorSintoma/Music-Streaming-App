package com.tudor.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Stores uploads under a generated name with an extension derived from the content.
 * The client's file name is never used, because "../" in it could write anywhere on disk.
 */
@Service
public class ImageStorageService {

    private static final Map<String, String> EXTENSIONS = Map.of("jpeg", ".jpg", "png", ".png", "gif", ".gif");

    private final Path uploadDir;

    public ImageStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadDir = Path.of(uploadDir);
    }

    /** Returns the public path of the stored image. */
    public String saveAlbumCover(MultipartFile file) throws IOException {
        byte[] content = file.getBytes();
        String fileName = "cover-" + UUID.randomUUID() + detectExtension(content);
        Files.createDirectories(uploadDir);
        Files.write(uploadDir.resolve(fileName), content);
        return "/images/album/" + fileName;
    }

    private String detectExtension(byte[] content) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            String extension = readers.hasNext() ? EXTENSIONS.get(readers.next().getFormatName().toLowerCase()) : null;
            if (extension == null) {
                throw new IllegalArgumentException("Only JPEG, PNG and GIF images are allowed");
            }
            return extension;
        }
    }
}
