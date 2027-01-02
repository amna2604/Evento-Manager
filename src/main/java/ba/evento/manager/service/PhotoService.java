package ba.evento.manager.service;

import ba.evento.manager.dao.PhotoDao;
import ba.evento.manager.model.Photo;
import ba.evento.manager.util.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

public class PhotoService {

    private final PhotoDao photoDao = new PhotoDao();

    public void add(long promotionId, Path source, String caption) throws IOException {
        String fileName = UUID.randomUUID() + extensionOf(source);
        Files.copy(source, AppPaths.photosDir().resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        photoDao.insert(promotionId, fileName, caption, Session.user().id());
    }

    public Path fileOf(Photo photo) {
        return AppPaths.photosDir().resolve(photo.fileName());
    }

    public void delete(Photo photo) {
        photoDao.delete(photo.id());
        try {
            Files.deleteIfExists(fileOf(photo));
        } catch (IOException ignored) {

        }
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : ".jpg";
    }
}
