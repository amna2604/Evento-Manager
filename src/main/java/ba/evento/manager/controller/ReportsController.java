package ba.evento.manager.controller;

import ba.evento.manager.Main;
import ba.evento.manager.dao.StatsDao;
import ba.evento.manager.model.ReportFilter;
import ba.evento.manager.model.ReportType;
import ba.evento.manager.model.SalesGrouping;
import ba.evento.manager.model.User;
import ba.evento.manager.service.ReportService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.PdfExporter;
import ba.evento.manager.util.TabularReport;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class ReportsController {

    private static final StatsDao.Option ALL_CITIES = new StatsDao.Option(0, "Svi gradovi");
    private static final StatsDao.Option ALL_CLIENTS = new StatsDao.Option(0, "Svi klijenti");

    @FXML
    private ComboBox<ReportType> typeBox;
    @FXML
    private Node monthRow;
    @FXML
    private ComboBox<YearMonth> monthBox;
    @FXML
    private Node periodRow;
    @FXML
    private DatePicker fromPicker;
    @FXML
    private DatePicker toPicker;
    @FXML
    private Node cityRow;
    @FXML
    private ComboBox<StatsDao.Option> cityBox;
    @FXML
    private Node clientRow;
    @FXML
    private ComboBox<StatsDao.Option> clientBox;
    @FXML
    private Node groupingRow;
    @FXML
    private ComboBox<SalesGrouping> groupingBox;
    @FXML
    private Label titleLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private TableView<List<Object>> table;
    @FXML
    private Button pdfButton;
    @FXML
    private Label notesLabel;

    private final ReportService reportService = new ReportService();
    private final StatsDao statsDao = new StatsDao();
    private TabularReport current;

    @FXML
    private void initialize() {
        typeBox.getItems().setAll(ReportType.values());
        typeBox.setValue(ReportType.MONTHLY_PROMOTIONS);

        // zadnja 24 mjeseca, prikazana kao "Decembar 2026"
        YearMonth now = YearMonth.now();
        for (int i = 0; i < 24; i++) {
            monthBox.getItems().add(now.minusMonths(i));
        }
        monthBox.setValue(now);
        monthBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(YearMonth month) {
                return month == null ? "" : TabularReport.month(month);
            }

            @Override
            public YearMonth fromString(String text) {
                return null;
            }
        });

        fromPicker.setValue(now.atDay(1));
        toPicker.setValue(now.atEndOfMonth());

        cityBox.getItems().add(ALL_CITIES);
        cityBox.getItems().addAll(statsDao.findCities());
        cityBox.setValue(ALL_CITIES);
        User user = Session.user();
        if (!user.isManager()) {
            // koordinator vidi izvjestaje samo za svoj grad
            cityBox.getItems().stream().filter(c -> user.cityId() != null && c.id() == user.cityId())
                    .findFirst().ifPresent(cityBox::setValue);
            cityBox.setDisable(true);
        }

        clientBox.getItems().add(ALL_CLIENTS);
        clientBox.getItems().addAll(statsDao.findClients());
        clientBox.setValue(ALL_CLIENTS);

        groupingBox.getItems().setAll(SalesGrouping.values());
        groupingBox.setValue(SalesGrouping.PRODUCT);

        // zadnji red (ukupno) dobija posebnu klasu da bude podebljan
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(List<Object> item, boolean empty) {
                super.updateItem(item, empty);
                boolean totals = !empty && current != null && current.hasTotalsRow()
                        && getIndex() == table.getItems().size() - 1;
                getStyleClass().remove("totals-row");
                if (totals) {
                    getStyleClass().add("totals-row");
                }
            }
        });
        table.setPlaceholder(new Label("Nema podataka za izabrane uslove."));

        typeBox.valueProperty().addListener((obs, old, type) -> updateFilterVisibility());
        updateFilterVisibility();
        onShow();
    }

    private void updateFilterVisibility() {
        ReportType type = typeBox.getValue();
        show(monthRow, type.usesMonth());
        show(periodRow, type.usesPeriod());
        show(cityRow, type.usesCity());
        show(clientRow, type.usesClient());
        show(groupingRow, type.usesGrouping());
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private Window window() {
        return table.getScene() == null ? null : table.getScene().getWindow();
    }

    @FXML
    private void onShow() {
        ReportType type = typeBox.getValue();
        LocalDate from;
        LocalDate to;
        if (type.usesMonth()) {
            from = monthBox.getValue().atDay(1);
            to = monthBox.getValue().atEndOfMonth();
        } else {
            from = fromPicker.getValue();
            to = toPicker.getValue();
        }
        if (from == null || to == null || to.isBefore(from)) {
            Dialogs.warning(window(), "Izaberite ispravan period (datum \"od\" mora biti prije datuma \"do\").");
            return;
        }
        StatsDao.Option city = cityBox.getValue();
        StatsDao.Option client = clientBox.getValue();
        boolean anyCity = city == null || city.id() == 0;
        boolean anyClient = client == null || client.id() == 0;
        ReportFilter filter = new ReportFilter(from, to,
                anyCity ? null : city.id(), anyCity ? null : city.name(),
                anyClient ? null : client.id(), anyClient ? null : client.name(),
                groupingBox.getValue());

        Dialogs.run(window(), () -> display(reportService.build(type, filter)));
    }

    private void display(TabularReport report) {
        current = report;
        titleLabel.setText(report.title());
        subtitleLabel.setText(report.subtitle());
        notesLabel.setText(String.join("\n", report.notes()));
        show(notesLabel, !report.notes().isEmpty());

        table.getColumns().clear();
        for (int i = 0; i < report.headers().size(); i++) {
            int index = i;
            TableColumn<List<Object>, String> column = new TableColumn<>(report.headers().get(i));
            column.setSortable(false);
            column.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                    index < c.getValue().size() ? TabularReport.text(c.getValue().get(index)) : ""));
            if (report.numericColumns().contains(i)) {
                column.getStyleClass().add("numeric");
            }
            double width = columnWidth(report, i);
            column.setPrefWidth(width);
            column.setMinWidth(width * 0.8);
            table.getColumns().add(column);
        }
        table.getItems().setAll(report.rows());
        table.refresh();
        pdfButton.setDisable(report.isEmpty());
    }

    @FXML
    private void onExportPdf() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj izvještaj");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dokument", "*.pdf"));
        chooser.setInitialFileName(fileName(current.title()) + "-" + LocalDate.now() + ".pdf");
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        try {
            PdfExporter.export(current, Session.user().fullName(), file.toPath());
        } catch (IOException e) {
            Dialogs.error(window(), "Izvoz nije uspio: " + e.getMessage());
            return;
        }
        if (Dialogs.confirm(window(), "Izvoz završen",
                "Izvještaj je sačuvan:\n" + file.getAbsolutePath() + "\n\nOtvoriti ga sada?")) {
            Main.openFile(file.toPath());
        }
    }

    private static double columnWidth(TabularReport report, int index) {
        int longest = report.headers().get(index).length();
        for (List<Object> row : report.rows()) {
            if (index < row.size()) {
                longest = Math.max(longest, TabularReport.text(row.get(index)).length());
            }
        }
        return Math.max(64, Math.min(220, longest * 6.4 + 24));
    }

    static String fileName(String title) {
        String ascii = title.toLowerCase()
                .replace("č", "c").replace("ć", "c").replace("š", "s").replace("ž", "z").replace("đ", "dj");
        List<String> parts = new ArrayList<>(List.of(ascii.split("[^a-z0-9]+")));
        parts.removeIf(String::isEmpty);
        return parts.isEmpty() ? "izvjestaj" : String.join("-", parts);
    }
}
