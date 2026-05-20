package com.sportclub.controller;

import com.sportclub.model.Section;
import com.sportclub.model.Trainer;
import com.sportclub.service.ExportService;
import com.sportclub.service.ReportService;
import com.sportclub.service.SectionService;
import com.sportclub.service.TrainerService;
import com.sportclub.util.AlertUtil;
import com.sportclub.util.AnimationUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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
import javafx.util.StringConverter;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class SectionController {

    @FXML
    private VBox rootContainer;
    @FXML
    private TableView<Section> sectionsTable;
    @FXML
    private TableColumn<Section, Integer> colId;
    @FXML
    private TableColumn<Section, String> colName;
    @FXML
    private TableColumn<Section, String> colSportType;
    @FXML
    private TableColumn<Section, Double> colMonthlyPrice;
    @FXML
    private TableColumn<Section, String> colTrainer;

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Trainer> trainerFilterCombo;
    @FXML
    private Button addButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;

    @FXML
    private Label totalSectionsMetricLabel;
    @FXML
    private Label filteredSectionsMetricLabel;
    @FXML
    private Label averagePriceMetricLabel;
    @FXML
    private Label estimatedIncomeMetricLabel;

    private final SectionService sectionService = new SectionService();
    private final TrainerService trainerService = new TrainerService();
    private final ReportService reportService = new ReportService();
    private final ExportService exportService = new ExportService();
    private final ObservableList<Section> tableData = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        configureTable();
        configureTrainerFilter();
        loadTrainerFilterData();
        refreshTable();

        sectionsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> setEditMode(selected != null));
        sectionsTable.setRowFactory(table -> {
            TableRow<Section> row = new TableRow<>();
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
        Section section = showSectionPopup(null);
        if (section == null) {
            return;
        }
        try {
            sectionService.create(section);
            refreshTable();
            AlertUtil.showInfo("Section Added", "Section added successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Add Section Error", e.getMessage());
        }
    }

    @FXML
    private void handleEdit() {
        Section selected = sectionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Edit Section", "Select a section first.");
            return;
        }
        Section updated = showSectionPopup(selected);
        if (updated == null) {
            return;
        }
        try {
            sectionService.update(updated);
            refreshTable();
            AlertUtil.showInfo("Section Updated", "Section updated successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Update Section Error", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Section selected = sectionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Delete Section", "Select a section first.");
            return;
        }
        if (!AlertUtil.showConfirmation("Delete Section", "Are you sure you want to delete this section?")) {
            return;
        }
        try {
            sectionService.delete(selected.getId());
            refreshTable();
            AlertUtil.showInfo("Section Deleted", "Section deleted successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Delete Section Error", e.getMessage());
        }
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        trainerFilterCombo.getSelectionModel().selectFirst();
        refreshTable();
    }

    @FXML
    private void handleExportCsv() {
        exportService.exportSections(List.copyOf(sectionsTable.getItems()), exportService.defaultExportPath("sections"));
    }

    private void configureTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colSportType.setCellValueFactory(new PropertyValueFactory<>("sportType"));
        colMonthlyPrice.setCellValueFactory(new PropertyValueFactory<>("monthlyPrice"));
        colTrainer.setCellValueFactory(new PropertyValueFactory<>("trainerName"));
        sectionsTable.setItems(tableData);
    }

    private void configureTrainerFilter() {
        trainerFilterCombo.setConverter(trainerConverter());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshTable());
        trainerFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> refreshTable());
    }

    private void loadTrainerFilterData() {
        List<Trainer> trainers = trainerService.getAll();
        Trainer all = new Trainer(0, "All", "Trainers", "", "", "");
        ObservableList<Trainer> filterData = FXCollections.observableArrayList();
        filterData.add(all);
        filterData.addAll(trainers);
        trainerFilterCombo.setItems(filterData);
        trainerFilterCombo.getSelectionModel().selectFirst();
    }

    private void refreshTable() {
        String query = searchField.getText();
        Trainer trainer = trainerFilterCombo.getValue();
        Integer trainerId = trainer != null && trainer.getId() > 0 ? trainer.getId() : null;
        tableData.setAll(sectionService.searchAndFilter(query, trainerId));
        AnimationUtil.animateTableRefresh(sectionsTable);
        updateMetrics();
    }

    private Section showSectionPopup(Section existing) {
        boolean editMode = existing != null;
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        Window owner = rootContainer.getScene() == null ? null : rootContainer.getScene().getWindow();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(editMode ? "Edit Section" : "Add Section");

        Label titleLabel = new Label(editMode ? "Edit Section" : "Create Section");
        titleLabel.getStyleClass().add("popup-title");
        Label subtitleLabel = new Label("Configure section details and assign a trainer.");
        subtitleLabel.getStyleClass().add("page-subtitle");

        TextField nameField = new TextField(editMode ? existing.getName() : "");
        TextField sportTypeField = new TextField(editMode ? existing.getSportType() : "");
        TextField monthlyPriceField = new TextField(editMode ? String.format("%.2f", existing.getMonthlyPrice()) : "");
        ComboBox<Trainer> trainerCombo = new ComboBox<>(FXCollections.observableArrayList(trainerService.getAll()));
        trainerCombo.setConverter(trainerConverter());
        if (editMode) {
            trainerCombo.getItems().stream()
                    .filter(t -> t.getId() == existing.getTrainerId())
                    .findFirst()
                    .ifPresent(trainerCombo::setValue);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Name"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Sport Type"), 0, 1);
        grid.add(sportTypeField, 1, 1);
        grid.add(new Label("Monthly Price"), 0, 2);
        grid.add(monthlyPriceField, 1, 2);
        grid.add(new Label("Trainer"), 0, 3);
        grid.add(trainerCombo, 1, 3);
        grid.getStyleClass().add("popup-grid");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);

        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("secondary-button");
        Button saveButton = new Button(editMode ? "Save Changes" : "Add Section");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        AnimationUtil.attachHoverMotion(saveButton);
        AnimationUtil.attachHoverMotion(cancelButton);

        AtomicReference<Section> result = new AtomicReference<>();
        saveButton.setOnAction(event -> {
            try {
                double price = Double.parseDouble(monthlyPriceField.getText().trim());
                Trainer trainerValue = trainerCombo.getValue();
                if (trainerValue == null) {
                    throw new IllegalArgumentException("Trainer selection is required.");
                }
                Section section = new Section();
                if (editMode) {
                    section.setId(existing.getId());
                }
                section.setName(nameField.getText().trim());
                section.setSportType(sportTypeField.getText().trim());
                section.setMonthlyPrice(price);
                section.setTrainerId(trainerValue.getId());
                section.setTrainerName(trainerValue.getFullName());
                result.set(section);
                stage.close();
            } catch (NumberFormatException ex) {
                errorLabel.setText("Monthly price must be a valid number.");
            } catch (Exception ex) {
                errorLabel.setText(ex.getMessage());
            }
        });
        cancelButton.setOnAction(event -> stage.close());

        HBox actions = new HBox(10, cancelButton, saveButton);
        actions.getStyleClass().add("popup-actions");

        VBox popupRoot = new VBox(10, titleLabel, subtitleLabel, grid, errorLabel, actions);
        popupRoot.getStyleClass().add("popup-root");

        Scene scene = new Scene(popupRoot, 500, 400);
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
        List<Section> all = sectionService.getAll();
        totalSectionsMetricLabel.setText(String.valueOf(all.size()));
        filteredSectionsMetricLabel.setText(String.valueOf(tableData.size()));

        double avgPrice = tableData.stream().mapToDouble(Section::getMonthlyPrice).average().orElse(0);
        averagePriceMetricLabel.setText(String.format("%.2f", avgPrice));
        estimatedIncomeMetricLabel.setText(String.format("%.2f", reportService.getEstimatedMonthlyIncome()));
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

    private StringConverter<Trainer> trainerConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Trainer trainer) {
                return trainer == null ? "" : trainer.getFullName();
            }

            @Override
            public Trainer fromString(String string) {
                return null;
            }
        };
    }
}
