package com.sportclub.controller;

import com.sportclub.model.ReportRow;
import com.sportclub.service.ExportService;
import com.sportclub.service.ReportService;
import com.sportclub.util.AlertUtil;
import com.sportclub.util.AnimationUtil;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

public class ReportController {

    @FXML
    private VBox rootContainer;
    @FXML
    private ComboBox<ReportService.ReportType> reportTypeCombo;
    @FXML
    private TableView<ReportRow> reportTable;
    @FXML
    private Label totalMembersLabel;
    @FXML
    private Label totalTrainersLabel;
    @FXML
    private Label totalSectionsLabel;
    @FXML
    private Label estimatedIncomeLabel;
    @FXML
    private BarChart<String, Number> reportBarChart;
    @FXML
    private PieChart reportPieChart;
    @FXML
    private Label reportInsightLabel;
    @FXML
    private Button generateButton;
    @FXML
    private Button exportButton;

    private final ReportService reportService = new ReportService();
    private final ExportService exportService = new ExportService();

    private List<String> currentHeaders = new ArrayList<>();
    private final ObservableList<ReportRow> currentRows = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        reportTypeCombo.getItems().setAll(ReportService.ReportType.values());
        reportTypeCombo.getSelectionModel().selectFirst();
        reportBarChart.managedProperty().bind(reportBarChart.visibleProperty());
        reportPieChart.managedProperty().bind(reportPieChart.visibleProperty());
        refreshSummaryCards();
        handleGenerateReport();
        playAnimations();
    }

    @FXML
    private void handleGenerateReport() {
        try {
            ReportService.ReportType type = reportTypeCombo.getValue();
            if (type == null) {
                throw new IllegalArgumentException("Select a report type.");
            }

            ReportService.ReportData reportData = reportService.generateReport(type);
            currentHeaders = reportData.columns();
            currentRows.setAll(reportData.rows());
            rebuildReportTable();
            renderCharts(type, reportData.rows());
            updateInsight(type);
            refreshSummaryCards();
        } catch (Exception e) {
            AlertUtil.showError("Report Error", e.getMessage());
        }
    }

    @FXML
    private void handleExportCurrentReport() {
        if (currentHeaders.isEmpty() || currentRows.isEmpty()) {
            AlertUtil.showError("Export Report", "Generate a report first.");
            return;
        }
        exportService.exportReport(currentHeaders, List.copyOf(currentRows), exportService.defaultExportPath("report"));
    }

    private void refreshSummaryCards() {
        totalMembersLabel.setText(String.valueOf(reportService.getTotalMembers()));
        totalTrainersLabel.setText(String.valueOf(reportService.getTotalTrainers()));
        totalSectionsLabel.setText(String.valueOf(reportService.getTotalSections()));
        estimatedIncomeLabel.setText(String.format("%.2f", reportService.getEstimatedMonthlyIncome()));
    }

    private void rebuildReportTable() {
        reportTable.getColumns().clear();
        for (String columnName : currentHeaders) {
            TableColumn<ReportRow, String> column = new TableColumn<>(columnName);
            column.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().getValue(columnName)));
            column.setPrefWidth(180);
            reportTable.getColumns().add(column);
        }
        reportTable.setItems(currentRows);
        AnimationUtil.animateTableRefresh(reportTable);
    }

    private void renderCharts(ReportService.ReportType type, List<ReportRow> rows) {
        reportBarChart.getData().clear();
        reportPieChart.getData().clear();
        reportBarChart.setVisible(true);
        reportPieChart.setVisible(false);

        switch (type) {
            case MEMBERS_BY_SECTION -> {
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (ReportRow row : rows) {
                    series.getData().add(new XYChart.Data<>(row.getValue("Section"), parseInt(row.getValue("Number of Members"))));
                }
                reportBarChart.getData().add(series);
            }
            case INCOME_BY_SECTION -> {
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (ReportRow row : rows) {
                    series.getData().add(new XYChart.Data<>(row.getValue("Section"), parseDouble(row.getValue("Estimated Monthly Income"))));
                }
                reportBarChart.getData().add(series);
            }
            case TRAINERS_WORKLOAD -> {
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (ReportRow row : rows) {
                    series.getData().add(new XYChart.Data<>(row.getValue("Trainer"), parseInt(row.getValue("Number of Members"))));
                }
                reportBarChart.getData().add(series);
            }
            case MEMBERSHIP_DISTRIBUTION -> {
                reportBarChart.setVisible(false);
                reportPieChart.setVisible(true);
                for (ReportRow row : rows) {
                    reportPieChart.getData().add(new PieChart.Data(
                            row.getValue("Membership Type"),
                            parseInt(row.getValue("Number of Members"))
                    ));
                }
            }
        }
    }

    private void updateInsight(ReportService.ReportType type) {
        if (currentRows.isEmpty()) {
            reportInsightLabel.setText("No data available for the selected report.");
            return;
        }

        String insight = switch (type) {
            case MEMBERS_BY_SECTION -> {
                ReportRow top = currentRows.stream()
                        .max((a, b) -> Integer.compare(parseInt(a.getValue("Number of Members")), parseInt(b.getValue("Number of Members"))))
                        .orElse(currentRows.getFirst());
                yield "Largest member concentration is in " + top.getValue("Section") + " with "
                        + top.getValue("Number of Members") + " active members.";
            }
            case INCOME_BY_SECTION -> {
                ReportRow top = currentRows.stream()
                        .max((a, b) -> Double.compare(parseDouble(a.getValue("Estimated Monthly Income")),
                                parseDouble(b.getValue("Estimated Monthly Income"))))
                        .orElse(currentRows.getFirst());
                yield "Highest projected monthly income is generated by " + top.getValue("Section")
                        + ": " + top.getValue("Estimated Monthly Income") + ".";
            }
            case TRAINERS_WORKLOAD -> {
                ReportRow top = currentRows.stream()
                        .max((a, b) -> Integer.compare(parseInt(a.getValue("Number of Members")), parseInt(b.getValue("Number of Members"))))
                        .orElse(currentRows.getFirst());
                yield "The most loaded trainer is " + top.getValue("Trainer")
                        + " with " + top.getValue("Number of Members") + " members across "
                        + top.getValue("Number of Sections") + " sections.";
            }
            case MEMBERSHIP_DISTRIBUTION -> {
                ReportRow top = currentRows.stream()
                        .max((a, b) -> Integer.compare(parseInt(a.getValue("Number of Members")), parseInt(b.getValue("Number of Members"))))
                        .orElse(currentRows.getFirst());
                yield "Dominant plan type is " + top.getValue("Membership Type")
                        + " with " + top.getValue("Number of Members") + " members.";
            }
        };
        reportInsightLabel.setText(insight);
    }

    private int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private double parseDouble(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private void playAnimations() {
        AnimationUtil.animateViewEntrance(rootContainer);
        AnimationUtil.animateStyledNodes(rootContainer, "summary-card");
        AnimationUtil.animateStyledNodes(rootContainer, "card");
        AnimationUtil.attachHoverToSelector(rootContainer, ".summary-card");
        AnimationUtil.attachHoverMotion(generateButton);
        AnimationUtil.attachHoverMotion(exportButton);
    }
}
