package ba.evento.manager.controller;

import ba.evento.manager.dao.ReportDao;
import ba.evento.manager.model.Promotion;
import ba.evento.manager.model.PromotionStatus;
import ba.evento.manager.model.Report;
import ba.evento.manager.model.ReportStatus;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Chips;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.Validators;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Kartica "Zavrsni izvjestaj": koordinator pise i predaje, menadzer odobrava ili vraca na doradu. */
public class ReportTabController {

    @FXML
    private HBox statusBox;
    @FXML
    private Label infoLabel;
    @FXML
    private TextArea summaryArea;
    @FXML
    private VBox commentBox;
    @FXML
    private Label commentLabel;
    @FXML
    private Button saveButton;
    @FXML
    private Button submitButton;
    @FXML
    private Button approveButton;
    @FXML
    private Button returnButton;

    private final ReportDao dao = new ReportDao();
    private Promotion promotion;
    private Runnable onChanged = () -> { };

    void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    void show(Promotion promotion, boolean editable) {
        this.promotion = promotion;
        Report report = dao.findByPromotion(promotion.id()).orElse(null);
        ReportStatus status = report == null ? ReportStatus.NACRT : report.status();

        statusBox.getChildren().setAll(Chips.report(status));
        summaryArea.setText(report == null || report.summary() == null ? "" : report.summary());

        boolean canWrite = editable && status.isEditable();
        summaryArea.setEditable(canWrite);
        boolean canReview = Session.isManager() && status.canBeReviewed();
        setVisible(canWrite, saveButton, submitButton);
        setVisible(canReview, approveButton, returnButton);
        submitButton.setDisable(promotion.status() != PromotionStatus.U_TOKU);

        StringBuilder info = new StringBuilder();
        if (promotion.status() == PromotionStatus.PLANIRANA && canWrite) {
            info.append("Izvještaj se može predati kad promocija počne (dugme \"Započni promociju\"). ");
        }
        if (promotion.status() == PromotionStatus.ZAVRSENA) {
            info.append("Izvještaj je odobren, promocija je završena.  ");
        }
        if (report != null && report.submittedAt() != null) {
            info.append("Predan: ").append(Formats.dateTime(report.submittedAt())).append(".  ");
        }
        if (report != null && report.reviewedAt() != null && report.reviewerName() != null) {
            info.append("Pregledao: ").append(report.reviewerName())
                    .append(" (").append(Formats.dateTime(report.reviewedAt())).append(").");
        }
        infoLabel.setText(info.toString());

        boolean hasComment = report != null && !Validators.isBlank(report.managerComment());
        commentBox.setVisible(hasComment);
        commentBox.setManaged(hasComment);
        commentLabel.setText(hasComment ? report.managerComment() : "");
    }

    private static void setVisible(boolean visible, Button... buttons) {
        for (Button b : List.of(buttons)) {
            b.setVisible(visible);
            b.setManaged(visible);
        }
    }

    @FXML
    private void onSave() {
        Dialogs.run(summaryArea.getScene().getWindow(), () -> {
            dao.saveSummary(promotion.id(), Session.user().id(), summaryArea.getText());
            onChanged.run();
        });
    }

    @FXML
    private void onSubmit() {
        if (Validators.isBlank(summaryArea.getText())) {
            Dialogs.warning(summaryArea.getScene().getWindow(), "Upišite izvještaj prije predaje.");
            return;
        }
        if (!Dialogs.confirm(summaryArea.getScene().getWindow(), "Predaja izvještaja",
                "Predati izvještaj menadžeru na odobrenje? Nakon predaje ga više nije moguće mijenjati. "
                        + "Promocija se smatra završenom kad menadžer odobri izvještaj.")) {
            return;
        }
        Dialogs.run(summaryArea.getScene().getWindow(), () -> {
            dao.saveSummary(promotion.id(), Session.user().id(), summaryArea.getText());
            dao.submit(promotion.id());
            onChanged.run();
        });
    }

    @FXML
    private void onApprove() {
        Dialogs.run(summaryArea.getScene().getWindow(), () -> {
            dao.review(promotion.id(), ReportStatus.ODOBREN, Session.user().id(), null);
            onChanged.run();
        });
    }

    @FXML
    private void onReturn() {
        Dialogs.prompt(summaryArea.getScene().getWindow(), "Vraćanje na doradu",
                "Šta koordinator treba ispraviti?", "").ifPresent(comment -> {
            if (Validators.isBlank(comment)) {
                Dialogs.warning(summaryArea.getScene().getWindow(), "Unesite komentar za koordinatora.");
                return;
            }
            Dialogs.run(summaryArea.getScene().getWindow(), () -> {
                dao.review(promotion.id(), ReportStatus.VRACEN, Session.user().id(), comment.trim());
                onChanged.run();
            });
        });
    }
}
