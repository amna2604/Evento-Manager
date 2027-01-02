package ba.evento.manager.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

/** Okrugla fotografija osobe; ako je nema, prikazuju se inicijali. */
public final class Avatars {

    private Avatars() {
    }

    public static StackPane of(String photo, String fullName, double size) {
        Path file = photo == null ? null : AppPaths.profilePhotosDir().resolve(photo);
        return ofFile(file, fullName, size);
    }

    public static StackPane ofFile(Path file, String fullName, double size) {
        StackPane box = new StackPane();
        box.setMinSize(size, size);
        box.setMaxSize(size, size);
        if (file != null && Files.exists(file)) {
            // trostruka veličina, da slika bude oštra i na ekranima visoke rezolucije
            Image image = new Image(file.toUri().toString(), size * 3, size * 3, true, true);
            if (!image.isError()) {
                box.getChildren().add(cropped(image, size));
                return box;
            }
        }
        Label initials = new Label(initials(fullName));
        initials.getStyleClass().add("avatar");
        initials.setStyle("-fx-alignment: center; -fx-background-radius: " + size / 2
                + "; -fx-font-size: " + Math.round(size * 0.36) + "px;");
        initials.setMinSize(size, size);
        initials.setMaxSize(size, size);
        box.getChildren().add(initials);
        return box;
    }

    /** Kvadratni isječak iz sredine slike, izrezan u krug, tako da se slika ne razvlači. */
    private static ImageView cropped(Image image, double size) {
        double side = Math.min(image.getWidth(), image.getHeight());
        ImageView view = new ImageView(image);
        view.setViewport(new Rectangle2D((image.getWidth() - side) / 2, (image.getHeight() - side) / 2, side, side));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setClip(new Circle(size / 2, size / 2, size / 2));
        return view;
    }

    static String initials(String fullName) {
        StringBuilder sb = new StringBuilder();
        for (String part : (fullName == null ? "" : fullName).trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.toString();
    }

    /** Ćelija tabele: fotografija i pored nje ime. */
    public static <S> TableCell<S, String> nameCell(Function<S, String> photo) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                S row = empty || getTableRow() == null ? null : getTableRow().getItem();
                setText(empty ? null : name);
                setGraphic(row == null ? null : of(photo.apply(row), name, 28));
                setGraphicTextGap(10);
            }
        };
    }
}
