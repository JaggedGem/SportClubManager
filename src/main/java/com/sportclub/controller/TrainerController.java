package com.sportclub.controller;

import com.sportclub.model.Trainer;
import com.sportclub.service.ExportService;
import com.sportclub.service.SectionService;
import com.sportclub.service.TrainerService;
import com.sportclub.util.AlertUtil;
import com.sportclub.util.AnimationUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class TrainerController {

    @FXML
    private VBox rootContainer;
    @FXML
    private TableView<Trainer> trainersTable;
    @FXML
    private TableColumn<Trainer, Integer> colId;
    @FXML
    private TableColumn<Trainer, String> colFirstName;
    @FXML
    private TableColumn<Trainer, String> colLastName;
    @FXML
    private TableColumn<Trainer, String> colEmail;
    @FXML
    private TableColumn<Trainer, String> colPhone;
    @FXML
    private TableColumn<Trainer, String> colSpecialization;

    @FXML
    private TextField searchField;
    @FXML
    private Button addButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;

    @FXML
    private Label totalTrainersMetricLabel;
    @FXML
    private Label filteredTrainersMetricLabel;
    @FXML
    private Label specializationsMetricLabel;
    @FXML
    private Label assignedTrainersMetricLabel;

    private final TrainerService trainerService = new TrainerService();
    private final SectionService sectionService = new SectionService();
    private final ExportService exportService = new ExportService();
    private final ObservableList<Trainer> tableData = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        configureTable();
        configureSearch();
        refreshTable();

        trainersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> setEditMode(selected != null));
        trainersTable.setRowFactory(table -> {
            TableRow<Trainer> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    handleEdit();
                }
            });
            return row;
        });

        setEditMode(false);
        playAnimations();
    }

    @FXML
    private void handleAdd() {
        Trainer trainer = showTrainerPopup(null);
        if (trainer == null) {
            return;
        }
        try {
            trainerService.create(trainer);
            refreshTable();
            AlertUtil.showInfo("Trainer Added", "Trainer added successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Add Trainer Error", e.getMessage());
        }
    }

    @FXML
    private void handleEdit() {
        Trainer selected = trainersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Edit Trainer", "Select a trainer first.");
            return;
        }
        Trainer updatedTrainer = showTrainerPopup(selected);
        if (updatedTrainer == null) {
            return;
        }
        try {
            trainerService.update(updatedTrainer);
            refreshTable();
            AlertUtil.showInfo("Trainer Updated", "Trainer updated successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Update Trainer Error", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Trainer selected = trainersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Delete Trainer", "Select a trainer first.");
            return;
        }
        if (!AlertUtil.showConfirmation("Delete Trainer", "Are you sure you want to delete this trainer?")) {
            return;
        }
        try {
            trainerService.delete(selected.getId());
            refreshTable();
            AlertUtil.showInfo("Trainer Deleted", "Trainer deleted successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Delete Trainer Error", e.getMessage());
        }
    }

    @FXML
    private void handleExportCsv() {
        exportService.exportTrainers(List.copyOf(trainersTable.getItems()), exportService.defaultExportPath("trainers"));
    }

    private void configureTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colFirstName.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        colLastName.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colSpecialization.setCellValueFactory(new PropertyValueFactory<>("specialization"));
        trainersTable.setItems(tableData);
    }

    private void configureSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshTable());
    }

    private void refreshTable() {
        tableData.setAll(trainerService.search(searchField.getText()));
        AnimationUtil.animateTableRefresh(trainersTable);
        updateMetrics();
    }

    private Trainer showTrainerPopup(Trainer existing) {
        boolean editMode = existing != null;
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        Window owner = rootContainer.getScene() == null ? null : rootContainer.getScene().getWindow();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(editMode ? "Edit Trainer" : "Add Trainer");

        Label titleLabel = new Label(editMode ? "Edit Trainer" : "Create Trainer");
        titleLabel.getStyleClass().add("popup-title");
        Label subtitleLabel = new Label("Set the trainer profile details.");
        subtitleLabel.getStyleClass().add("page-subtitle");

        TextField firstNameField = new TextField(editMode ? existing.getFirstName() : "");
        TextField lastNameField = new TextField(editMode ? existing.getLastName() : "");
        TextField emailField = new TextField(editMode ? existing.getEmail() : "");
        TextField phoneField = new TextField(editMode ? safe(existing.getPhone()) : "");
        phoneField.setPromptText("+373-69-123-456");
        TextField specializationField = new TextField(editMode ? safe(existing.getSpecialization()) : "");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("First Name"), 0, 0);
        grid.add(firstNameField, 1, 0);
        grid.add(new Label("Last Name"), 0, 1);
        grid.add(lastNameField, 1, 1);
        grid.add(new Label("Email"), 0, 2);
        grid.add(emailField, 1, 2);
        grid.add(new Label("Phone"), 0, 3);
        grid.add(phoneField, 1, 3);
        grid.add(new Label("Specialization"), 0, 4);
        grid.add(specializationField, 1, 4);
        grid.getStyleClass().add("popup-grid");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);

        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("secondary-button");
        Button saveButton = new Button(editMode ? "Save Changes" : "Add Trainer");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        AnimationUtil.attachHoverMotion(saveButton);
        AnimationUtil.attachHoverMotion(cancelButton);

        AtomicReference<Trainer> result = new AtomicReference<>();
        saveButton.setOnAction(event -> {
            Trainer trainer = new Trainer();
            if (editMode) {
                trainer.setId(existing.getId());
            }
            trainer.setFirstName(firstNameField.getText().trim());
            trainer.setLastName(lastNameField.getText().trim());
            trainer.setEmail(emailField.getText().trim());
            trainer.setPhone(phoneField.getText().trim());
            trainer.setSpecialization(specializationField.getText().trim());

            if (trainer.getFirstName().isBlank() || trainer.getLastName().isBlank()) {
                errorLabel.setText("First name and last name are required.");
                return;
            }

            result.set(trainer);
            stage.close();
        });
        cancelButton.setOnAction(event -> stage.close());

        HBox actions = new HBox(10, cancelButton, saveButton);
        actions.getStyleClass().add("popup-actions");

        VBox popupRoot = new VBox(10, titleLabel, subtitleLabel, grid, errorLabel, actions);
        popupRoot.getStyleClass().add("popup-root");

        Scene scene = new Scene(popupRoot, 500, 430);
        scene.getStylesheets().add(getClass().getResource("/com/sportclub/style.css").toExternalForm());
        stage.setScene(scene);
        stage.setOnShown(event -> AnimationUtil.animateViewEntrance(popupRoot));
        stage.showAndWait();
        return result.get();
    }

    private void setEditMode(boolean selected) {
        editButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
    }

    private void updateMetrics() {
        List<Trainer> all = trainerService.getAll();
        totalTrainersMetricLabel.setText(String.valueOf(all.size()));
        filteredTrainersMetricLabel.setText(String.valueOf(tableData.size()));

        long uniqueSpecializations = all.stream()
                .map(Trainer::getSpecialization)
                .filter(s -> s != null && !s.isBlank())
                .map(String::toLowerCase)
                .distinct()
                .count();
        specializationsMetricLabel.setText(String.valueOf(uniqueSpecializations));

        Set<Integer> assignedTrainerIds = new HashSet<>();
        sectionService.getAll().forEach(section -> assignedTrainerIds.add(section.getTrainerId()));
        assignedTrainersMetricLabel.setText(String.valueOf(assignedTrainerIds.size()));
    }

    private void playAnimations() {
        AnimationUtil.animateViewEntrance(rootContainer);
        AnimationUtil.animateStyledNodes(rootContainer, "summary-card");
        AnimationUtil.animateStyledNodes(rootContainer, "card");
        AnimationUtil.attachHoverToSelector(rootContainer, ".summary-card");
        AnimationUtil.attachHoverMotion(addButton);
        AnimationUtil.attachHoverMotion(editButton);
        AnimationUtil.attachHoverMotion(deleteButton);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
