package ba.evento.manager.service;

import ba.evento.manager.util.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

public class ProfilePhotoService {

    public String store(Path source) {
        String name = source.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String fileName = UUID.randomUUID() + (dot >= 0 ? name.substring(dot) : ".jpg");
        try {
            Files.copy(source, AppPaths.profilePhotosDir().resolve(fileName));
        } catch (IOException e) {
            throw new IllegalArgumentException("Fotografiju nije moguće kopirati: " + e.getMessage());
        }
        return fileName;
    }

    public void delete(String fileName) {
        if (fileName == null) {
            return;
        }
        try {
            Files.deleteIfExists(AppPaths.profilePhotosDir().resolve(fileName));
        } catch (IOException ignored) {
            // zaostali fajl ne smeta radu aplikacije
        }
    }
}
