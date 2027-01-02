package ba.evento.manager.controller;

import ba.evento.manager.Main;
import ba.evento.manager.dao.CityDao;
import ba.evento.manager.dao.ClientDao;
import ba.evento.manager.model.City;
import ba.evento.manager.model.Client;
import ba.evento.manager.model.ReportFilter;
import ba.evento.manager.model.ReportType;
import ba.evento.manager.model.SalesGrouping;
import ba.evento.manager.service.ReportService;
import ba.evento.manager.service.Session;
import ba.evento.manager.util.DateInputs;
import ba.evento.manager.util.Dialogs;
import ba.evento.manager.util.ExcelExporter;
import ba.evento.manager.util.Formats;
import ba.evento.manager.util.PdfExporter;
import ba.evento.manager.util.TabularReport;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class ReportsController {

    private static final City ALL_CITIES = new City(0, "Svi gradovi");
    private static final Client ALL_CLIENTS = new Client(0, "Svi klijenti", null);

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
    private ComboBox<City> cityBox;
    @FXML
    private Node clientRow;
    @FXML
    private ComboBox<Client> clientBox;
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
    private BarChart<String, Number> chart;
    @FXML
    private CategoryAxis categories;
    @FXML
    private Button pdfButton;
    @FXML
    private Button excelButton;
    @FXML
    private Label notesLabel;

    private final ReportService reportService = new ReportService();
    private TabularReport current;
    private int chartGroups;

    @FXML
    private void initialize() {
        typeBox.getItems().setAll(ReportType.values());
        typeBox.setValue(ReportType.MONTHLY_PROMOTIONS);

        YearMonth now = YearMonth.now();
        for (int i = 0; i < 24; i++) {
            monthBox.getItems().add(now.minusMonths(i));
        }
        monthBox.setValue(now);
        monthBox.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(YearMonth month) {
                return month == null ? "" : Formats.month(month);
            }

            @Override
            public YearMonth fromString(String text) {
                return null;
            }
        });

        fromPicker.setValue(now.atDay(1));
        toPicker.setValue(now.atEndOfMonth());

        cityBox.getItems().add(ALL_CITIES);
        cityBox.getItems().addAll(new CityDao().findAll());
        cityBox.setValue(ALL_CITIES);
        if (!Session.isManager()) {
            // koordinator vidi izvjestaje samo za svoj grad
            cityBox.getItems().stream().filter(c -> c.id() == Session.user().cityId())
                    .findFirst().ifPresent(cityBox::setValue);
            cityBox.setDisable(true);
        }

        clientBox.getItems().add(ALL_CLIENTS);
        clientBox.getItems().addAll(new ClientDao().findAll());
        clientBox.setValue(ALL_CLIENTS);

        groupingBox.getItems().setAll(SalesGrouping.values());
        groupingBox.setValue(SalesGrouping.PRODUCT);

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(List<Object> item, boolean empty) {
                super.updateItem(item, empty);
                boolean totals = !empty && current != null && current.hasTotalsRow()
                        && getIndex() == table.getItems().size() - 1;
                if (totals) {
                    if (!getStyleClass().contains("totals-row")) {
                        getStyleClass().add("totals-row");
                    }
                } else {
                    getStyleClass().remove("totals-row");
                }
            }
        });
        DateInputs.setup(fromPicker);
        DateInputs.setup(toPicker);
        categories.widthProperty().addListener((obs, old, width) -> limitBarWidth());
        table.setPlaceholder(new Label("Nema podataka za izabrane uslove."));

        typeBox.valueProperty().addListener((obs, old, now2) -> updateFilterVisibility());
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

    @FXML
    private void onShow() {
        ReportType type = typeBox.getValue();
        LocalDate from;
        LocalDate to;
        if (type.usesMonth()) {
            from = monthBox.getValue().atDay(1);
            to = monthBox.getValue().atEndOfMonth();
        } else {
            from = DateInputs.commit(fromPicker);
            to = DateInputs.commit(toPicker);
        }
        if (from == null || to == null || to.isBefore(from)) {
            Dialogs.warning(table.getScene() == null ? null : table.getScene().getWindow(),
                    "Unesite ispravan period u formatu " + DateInputs.FORMAT_HINT
                            + " (datum \"od\" mora biti prije datuma \"do\").");
            return;
        }
        City city = cityBox.getValue();
        Client client = clientBox.getValue();
        ReportFilter filter = new ReportFilter(from, to,
                city == null || city.id() == 0 ? null : city.id(),
                city == null || city.id() == 0 ? null : city.name(),
                client == null || client.id() == 0 ? null : client.id(),
                client == null || client.id() == 0 ? null : client.name(),
                groupingBox.getValue());

        Dialogs.run(null, () -> display(reportService.build(type, filter)));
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
            // kratke kolone (klijent, grad, status) ostaju cijele, a u malom prozoru se sužavaju duge
            column.setMinWidth(width <= 110 ? width : 100);
            // datumi i brojevi imaju poznatu širinu; višak prostora dobijaju kolone s tekstom
            if (isDateColumn(report, i) || report.numericColumns().contains(i)) {
                column.setMinWidth(width);
                column.setMaxWidth(width);
            }
            table.getColumns().add(column);
        }
        table.getItems().setAll(report.rows());
        table.refresh();

        showChart(report);
        pdfButton.setDisable(report.isEmpty());
        excelButton.setDisable(report.isEmpty());
    }

    private void showChart(TabularReport report) {
        boolean hasChart = !report.chartColumns().isEmpty() && !report.isEmpty();
        show(chart, hasChart);
        chart.getData().clear();
        if (!hasChart) {
            return;
        }
        List<List<Object>> rows = report.hasTotalsRow()
                ? report.rows().subList(0, report.rows().size() - 1) : report.rows();
        List<String> labels = axisLabels(rows);
        chartGroups = labels.size();
        for (int column : report.chartColumns()) {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName(report.headers().get(column));
            for (int i = 0; i < rows.size(); i++) {
                series.getData().add(new XYChart.Data<>(labels.get(i), (Number) rows.get(i).get(column)));
            }
            chart.getData().add(series);
            // stubac postoji tek kad je serija dodana u grafikon
            for (int i = 0; i < rows.size(); i++) {
                Node bar = series.getData().get(i).getNode();
                Tooltip tooltip = new Tooltip(TabularReport.text(rows.get(i).get(0)) + "\n"
                        + series.getName() + ": " + rows.get(i).get(column) + " kom");
                tooltip.setShowDelay(Duration.millis(150));
                Tooltip.install(bar, tooltip);
            }
        }
        limitBarWidth();
    }

    private static List<String> axisLabels(List<List<Object>> rows) {
        List<String> labels = new ArrayList<>();
        for (List<Object> row : rows) {
            String full = TabularReport.text(row.get(0));
            String label = wrap(full.length() > 36 ? full.substring(0, 35).strip() + "…" : full);
            int copy = 2;
            String unique = label;
            while (labels.contains(unique)) {
                unique = label + " (" + copy++ + ")";
            }
            labels.add(unique);
        }
        return labels;
    }

    private static String wrap(String text) {
        StringBuilder result = new StringBuilder();
        int lineLength = 0;
        for (String word : text.split(" ")) {
            if (lineLength > 0 && lineLength + 1 + word.length() > 12) {
                result.append('\n');
                lineLength = 0;
            } else if (lineLength > 0) {
                result.append(' ');
                lineLength++;
            }
            result.append(word);
            lineLength += word.length();
        }
        return result.toString();
    }

    private void limitBarWidth() {
        if (chartGroups == 0 || categories.getWidth() <= 0) {
            return;
        }
        double slot = categories.getWidth() / chartGroups;
        int series = Math.max(1, chart.getData().size());
        double bars = series * 24 + (series - 1) * chart.getBarGap();
        chart.setCategoryGap(Math.max(slot * 0.25, slot - bars));
    }

    @FXML
    private void onExportPdf() {
        export("pdf", "PDF dokument", "*.pdf", file ->
                PdfExporter.export(current, Session.user().fullName(), file.toPath()));
    }

    @FXML
    private void onExportExcel() {
        export("xlsx", "Excel dokument", "*.xlsx", file -> ExcelExporter.export(current, file.toPath()));
    }

    private interface Writer {
        void write(File file) throws IOException;
    }

    private void export(String extension, String description, String pattern, Writer writer) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj izvještaj");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(description, pattern));
        chooser.setInitialFileName(fileName(current.title()) + "-" + LocalDate.now() + "." + extension);
        File file = chooser.showSaveDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            writer.write(file);
        } catch (IOException e) {
            Dialogs.error(table.getScene().getWindow(), "Izvoz nije uspio: " + e.getMessage());
            return;
        }
        if (Dialogs.confirm(table.getScene().getWindow(), "Izvoz završen",
                "Izvještaj je sačuvan:\n" + file.getAbsolutePath() + "\n\nOtvoriti ga sada?")) {
            Main.openFile(file.toPath());
        }
    }


    private static boolean isDateColumn(TabularReport report, int index) {
        return !report.isEmpty() && report.rows().get(0).get(index) instanceof LocalDate;
    }

    private static double columnWidth(TabularReport report, int index) {
        int longest = report.headers().get(index).length();
        for (List<Object> row : report.rows()) {
            if (index < row.size()) {
                longest = Math.max(longest, TabularReport.text(row.get(index)).length());
            }
        }
        return Math.max(64, Math.min(220, longest * 7.2 + 26));
    }

    private static String fileName(String title) {
        List<String> parts = new ArrayList<>(List.of(title.toLowerCase().split("[^a-z0-9]+")));
        parts.removeIf(String::isEmpty);
        return parts.isEmpty() ? "izvjestaj" : String.join("-", parts);
    }
}
