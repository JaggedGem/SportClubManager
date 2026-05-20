package com.sportclub.controller;

import com.sportclub.service.ReportService;
import com.sportclub.util.AlertUtil;
import com.sportclub.util.AnimationUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;

public class MainController {

    @FXML
    private StackPane contentArea;
    @FXML
    private Label headerTitle;
    @FXML
    private Button dashboardNavButton;
    @FXML
    private Button membersNavButton;
    @FXML
    private Button trainersNavButton;
    @FXML
    private Button sectionsNavButton;
    @FXML
    private Button reportsNavButton;

    private final List<Button> navButtons = new java.util.ArrayList<>();
    private final ReportService reportService = new ReportService();

    @FXML
    private void initialize() {
        navButtons.add(dashboardNavButton);
        navButtons.add(membersNavButton);
        navButtons.add(trainersNavButton);
        navButtons.add(sectionsNavButton);
        navButtons.add(reportsNavButton);
        navButtons.forEach(AnimationUtil::attachHoverMotion);

        // Polymorphism demonstration requested by assignment.
        reportService.demonstratePolymorphism();

        loadCenterView("dashboard-view.fxml", "Dashboard", dashboardNavButton);
    }

    @FXML
    private void showDashboard() {
        loadCenterView("dashboard-view.fxml", "Dashboard", dashboardNavButton);
    }

    @FXML
    private void showMembers() {
        loadCenterView("members-view.fxml", "Members", membersNavButton);
    }

    @FXML
    private void showTrainers() {
        loadCenterView("trainers-view.fxml", "Trainers", trainersNavButton);
    }

    @FXML
    private void showSections() {
        loadCenterView("sections-view.fxml", "Sections", sectionsNavButton);
    }

    @FXML
    private void showReports() {
        loadCenterView("reports-view.fxml", "Reports", reportsNavButton);
    }

    private void loadCenterView(String fxmlFile, String title, Button activeButton) {
        try {
            Node view = FXMLLoader.load(getClass().getResource("/com/sportclub/" + fxmlFile));
            contentArea.getChildren().setAll(view);
            AnimationUtil.animateViewEntrance(view);
            headerTitle.setText(title);
            setActiveNavButton(activeButton);
        } catch (IOException e) {
            AlertUtil.showError("Navigation Error", "Could not load view: " + fxmlFile + "\n" + e.getMessage());
        }
    }

    private void setActiveNavButton(Button activeButton) {
        for (Button button : navButtons) {
            button.getStyleClass().remove("nav-button-active");
        }
        activeButton.getStyleClass().add("nav-button-active");
    }
}
