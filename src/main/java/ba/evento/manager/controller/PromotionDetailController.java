package ba.evento.manager.controller;

import ba.evento.manager.dao.PromotionDao;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Theme;
import ba.evento.manager.util.ViewLoader;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class PromotionDetailController {

    @FXML
    private Label titleLabel;
    @FXML
    private Label metaLabel;
    @FXML
    private Label notesLabel;
    @FXML
    private HBox statusBox;
    @FXML
    private FlowPane actionsBox;
    @FXML
    private Button editButton;

    @FXML
    private SalesTabController salesController;
    @FXML
    private PromotersTabController promotersController;
    @FXML
    private EquipmentTabController equipmentController;
    @FXML
    private PhotosTabController photosController;
    @FXML
    private ReportTabController reportController;

    private final PromotionDao promotionDao = new PromotionDao();
    private Promotion promotion;
    private Stage stage;

    static void open(Window owner, long promotionId) {
        ViewLoader.Loaded<PromotionDetailController> loaded = ViewLoader.load("PromotionDetailView");
        PromotionDetailController controller = loaded.controller();

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        Theme.apply(loaded.root());
        stage.setScene(new Scene(loaded.root(), 1060, 740));
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        controller.stage = stage;
        controller.reportController.setOnChanged(controller::reload);
        controller.promotersController.setOnChanged(controller::reload);
        controller.reload(promotionId);
        stage.showAndWait();
    }

    private void reload() {
        reload(promotion.id());
    }

    private void reload(long id) {
        promotion = promotionDao.findById(id).orElseThrow();
        stage.setTitle(promotion.title());
        boolean editable = Session.canEdit(promotion);

        titleLabel.setText(promotion.title());
        metaLabel.setText(String.join("  ·  ",
                promotion.clientName(),
                promotion.cityName(),
                Formats.date(promotion.date()),
                promotion.location() == null ? "lokacija nije unesena" : promotion.location(),
                "Koordinator: " + (promotion.coordinatorName() == null ? "nije dodijeljen" : promotion.coordinatorName()),
                "Promotera: " + promotion.assignedPromoters() + " od " + promotion.requiredPromoters(),
                "Dnevnica: " + Formats.money(promotion.allowance())));
        boolean hasNotes = promotion.notes() != null;
        notesLabel.setText(hasNotes ? "Opis i napomene: " + promotion.notes() : "");
        notesLabel.setVisible(hasNotes);
        notesLabel.setManaged(hasNotes);

        statusBox.getChildren().setAll(Chips.status(promotion.status()));
        buildActions();
        editButton.setVisible(Session.isManager());
        editButton.setManaged(Session.isManager());

        salesController.show(promotion, editable);
        promotersController.show(promotion, editable);
        equipmentController.show(promotion, editable);
        photosController.show(promotion, editable);
        reportController.show(promotion, editable);
    }

    private void buildActions() {
        actionsBox.getChildren().clear();
        boolean allowed = Session.isManager() || Session.canEdit(promotion);
        if (!allowed) {
            return;
        }
        for (PromotionStatus next : promotion.status().allowedNext(Session.user().role())) {
            Button button = new Button(next.actionLabel());
            button.getStyleClass().add(next == PromotionStatus.OTKAZANA ? "danger" : "secondary");
            button.setOnAction(e -> changeStatus(next));
            actionsBox.getChildren().add(button);
        }
    }

    private void changeStatus(PromotionStatus next) {
        if (next == PromotionStatus.OTKAZANA || next == PromotionStatus.ZAVRSENA) {
            String question = next == PromotionStatus.ZAVRSENA
                    ? "Označiti promociju kao završenu? Nakon toga se može predati završni izvještaj."
                    : "Otkazati promociju? Otkazane promocije se ne računaju u izvještaje.";
            if (!Dialogs.confirm(stage, next.actionLabel(), question)) {
                return;
            }
        }
        Dialogs.run(stage, () -> {
            promotionDao.updateStatus(promotion.id(), next);
            reload();
        });
    }

    @FXML
    private void onEdit() {
        PromotionForm.show(stage, promotion).ifPresent(updated ->
                Dialogs.run(stage, () -> {
                    promotionDao.update(updated);
                    reload();
                }));
    }

    @FXML
    private void onClose() {
        stage.close();
    }
}
