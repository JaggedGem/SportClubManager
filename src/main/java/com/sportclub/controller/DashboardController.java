package com.sportclub.controller;

import com.sportclub.model.Member;
import com.sportclub.model.ReportRow;
import com.sportclub.model.Section;
import com.sportclub.model.Trainer;
import com.sportclub.service.MemberService;
import com.sportclub.service.ReportService;
import com.sportclub.service.SectionService;
import com.sportclub.service.TrainerService;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class DashboardController {

    @FXML
    private VBox rootContainer;
    @FXML
    private Label totalMembersLabel;
    @FXML
    private Label totalTrainersLabel;
    @FXML
    private Label totalSectionsLabel;
    @FXML
    private Label estimatedIncomeLabel;
    @FXML
    private Label topSectionLabel;
    @FXML
    private Label topTrainerLabel;
    @FXML
    private Label refreshTimeLabel;

    @FXML
    private BarChart<String, Number> membersBySectionChart;
    @FXML
    private PieChart membershipPieChart;
    @FXML
    private TableView<ReportRow> workloadTable;
    @FXML
    private VBox activityFeedBox;
    @FXML
    private Button refreshButton;

    private final ReportService reportService = new ReportService();
    private final MemberService memberService = new MemberService();
    private final TrainerService trainerService = new TrainerService();
    private final SectionService sectionService = new SectionService();
    private final ObservableList<ReportRow> workloadRows = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        rebuildWorkloadColumns();
        refreshDashboard();
        playAnimations();
    }

    @FXML
    private void handleRefresh() {
        refreshDashboard();
    }

    private void refreshDashboard() {
        try {
            loadPrimaryMetrics();
            loadMembersBySectionChart();
            loadMembershipPieChart();
            loadWorkloadTable();
            loadTopHighlights();
            loadActivityFeed();
            refreshTimeLabel.setText("Updated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        } catch (Exception e) {
            AlertUtil.showError("Dashboard Error", e.getMessage());
        }
    }

    private void loadPrimaryMetrics() {
        totalMembersLabel.setText(String.valueOf(reportService.getTotalMembers()));
        totalTrainersLabel.setText(String.valueOf(reportService.getTotalTrainers()));
        totalSectionsLabel.setText(String.valueOf(reportService.getTotalSections()));
        estimatedIncomeLabel.setText(String.format("%.2f", reportService.getEstimatedMonthlyIncome()));
    }

    private void loadMembersBySectionChart() {
        ReportService.ReportData data = reportService.generateReport(ReportService.ReportType.MEMBERS_BY_SECTION);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Members");
        for (ReportRow row : data.rows()) {
            String section = row.getValue("Section");
            int members = parseInt(row.getValue("Number of Members"));
            series.getData().add(new XYChart.Data<>(section, members));
        }
        membersBySectionChart.getData().setAll(series);
    }

    private void loadMembershipPieChart() {
        ReportService.ReportData data = reportService.generateReport(ReportService.ReportType.MEMBERSHIP_DISTRIBUTION);
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (ReportRow row : data.rows()) {
            String type = row.getValue("Membership Type");
            int count = parseInt(row.getValue("Number of Members"));
            pieData.add(new PieChart.Data(type, count));
        }
        membershipPieChart.setData(pieData);
    }

    private void loadWorkloadTable() {
        ReportService.ReportData data = reportService.generateReport(ReportService.ReportType.TRAINERS_WORKLOAD);
        workloadRows.setAll(data.rows());
        workloadTable.setItems(workloadRows);
        AnimationUtil.animateTableRefresh(workloadTable);
    }

    private void loadTopHighlights() {
        ReportService.ReportData incomeData = reportService.generateReport(ReportService.ReportType.INCOME_BY_SECTION);
        String sectionHighlight = "-";
        if (!incomeData.rows().isEmpty()) {
            ReportRow top = incomeData.rows().getFirst();
            sectionHighlight = top.getValue("Section") + " (" + top.getValue("Estimated Monthly Income") + ")";
        }
        topSectionLabel.setText(sectionHighlight);

        ReportService.ReportData workloadData = reportService.generateReport(ReportService.ReportType.TRAINERS_WORKLOAD);
        String trainerHighlight = "-";
        if (!workloadData.rows().isEmpty()) {
            ReportRow top = workloadData.rows().getFirst();
            trainerHighlight = top.getValue("Trainer") + " (" + top.getValue("Number of Members") + " members)";
        }
        topTrainerLabel.setText(trainerHighlight);
    }

    private void loadActivityFeed() {
        activityFeedBox.getChildren().clear();

        List<Member> recentMembers = memberService.getAll().stream()
                .sorted(Comparator.comparingInt(Member::getId).reversed())
                .limit(4)
                .toList();
        for (Member member : recentMembers) {
            activityFeedBox.getChildren().add(activityLabel("New member profile: " + member.getFullName() + " -> " + member.getSectionName()));
        }

        List<Section> recentSections = sectionService.getAll().stream()
                .sorted(Comparator.comparingInt(Section::getId).reversed())
                .limit(2)
                .toList();
        for (Section section : recentSections) {
            activityFeedBox.getChildren().add(activityLabel("Section lineup active: " + section.getName() + " (" + section.getTrainerName() + ")"));
        }

        List<Trainer> recentTrainers = trainerService.getAll().stream()
                .sorted(Comparator.comparingInt(Trainer::getId).reversed())
                .limit(2)
                .toList();
        for (Trainer trainer : recentTrainers) {
            activityFeedBox.getChildren().add(activityLabel("Coach profile online: " + trainer.getFullName() + " | " + trainer.getSpecialization()));
        }
        AnimationUtil.animateStyledNodes(rootContainer, "activity-item");
    }

    private Label activityLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("activity-item");
        label.setWrapText(true);
        return label;
    }

    private void rebuildWorkloadColumns() {
        workloadTable.getColumns().clear();
        addColumn("Trainer");
        addColumn("Specialization");
        addColumn("Number of Sections");
        addColumn("Number of Members");
    }

    private void addColumn(String title) {
        TableColumn<ReportRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getValue(title)));
        column.setPrefWidth(150);
        workloadTable.getColumns().add(column);
    }

    private int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private void playAnimations() {
        AnimationUtil.animateViewEntrance(rootContainer);
        AnimationUtil.animateStyledNodes(rootContainer, "summary-card");
        AnimationUtil.animateStyledNodes(rootContainer, "card");
        AnimationUtil.attachHoverToSelector(rootContainer, ".summary-card");
        AnimationUtil.attachHoverMotion(refreshButton);
    }
}
