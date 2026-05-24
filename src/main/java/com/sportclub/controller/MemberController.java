package com.sportclub.controller;

import com.sportclub.model.Member;
import com.sportclub.model.MembershipType;
import com.sportclub.model.Section;
import com.sportclub.service.ExportService;
import com.sportclub.service.MemberService;
import com.sportclub.service.SectionService;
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

public class MemberController {

    @FXML
    private VBox rootContainer;
    @FXML
    private TableView<Member> membersTable;
    @FXML
    private TableColumn<Member, Integer> colId;
    @FXML
    private TableColumn<Member, String> colFirstName;
    @FXML
    private TableColumn<Member, String> colLastName;
    @FXML
    private TableColumn<Member, String> colEmail;
    @FXML
    private TableColumn<Member, String> colPhone;
    @FXML
    private TableColumn<Member, Integer> colAge;
    @FXML
    private TableColumn<Member, MembershipType> colMembership;
    @FXML
    private TableColumn<Member, String> colSection;

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Section> sectionFilterCombo;
    @FXML
    private ComboBox<String> membershipFilterCombo;
    @FXML
    private Button addButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;

    @FXML
    private Label totalMembersMetricLabel;
    @FXML
    private Label filteredMembersMetricLabel;
    @FXML
    private Label averageAgeMetricLabel;
    @FXML
    private Label premiumShareMetricLabel;

    private final MemberService memberService = new MemberService();
    private final SectionService sectionService = new SectionService();
    private final ExportService exportService = new ExportService();
    private final ObservableList<Member> tableData = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        configureTable();
        configureFilters();
        loadFilterSections();
        refreshTable();

        membersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> setEditMode(selected != null));
        membersTable.setRowFactory(table -> {
            TableRow<Member> row = new TableRow<>();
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
        Member newMember = showMemberPopup(null);
        if (newMember == null) {
            return;
        }
        try {
            memberService.create(newMember);
            refreshTable();
            AlertUtil.showInfo("Member Added", "Member added successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Add Member Error", e.getMessage());
        }
    }

    @FXML
    private void handleEdit() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Edit Member", "Select a member first.");
            return;
        }
        Member updatedMember = showMemberPopup(selected);
        if (updatedMember == null) {
            return;
        }
        try {
            memberService.update(updatedMember);
            refreshTable();
            AlertUtil.showInfo("Member Updated", "Member updated successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Update Member Error", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showError("Delete Member", "Select a member first.");
            return;
        }
        if (!AlertUtil.showConfirmation("Delete Member", "Are you sure you want to delete this member?")) {
            return;
        }
        try {
            memberService.delete(selected.getId());
            refreshTable();
            AlertUtil.showInfo("Member Deleted", "Member deleted successfully.");
        } catch (Exception e) {
            AlertUtil.showError("Delete Member Error", e.getMessage());
        }
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        sectionFilterCombo.getSelectionModel().selectFirst();
        membershipFilterCombo.getSelectionModel().selectFirst();
        refreshTable();
    }

    @FXML
    private void handleExportCsv() {
        exportService.exportMembers(List.copyOf(membersTable.getItems()), exportService.defaultExportPath("members"));
    }

    private void configureTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colFirstName.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        colLastName.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colAge.setCellValueFactory(new PropertyValueFactory<>("age"));
        colMembership.setCellValueFactory(new PropertyValueFactory<>("membershipType"));
        colSection.setCellValueFactory(new PropertyValueFactory<>("sectionName"));
        membersTable.setItems(tableData);
    }

    private void configureFilters() {
        membershipFilterCombo.getItems().add("All Types");
        for (MembershipType type : MembershipType.values()) {
            membershipFilterCombo.getItems().add(type.name());
        }
        membershipFilterCombo.getSelectionModel().selectFirst();

        sectionFilterCombo.setConverter(sectionConverter());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshTable());
        sectionFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> refreshTable());
        membershipFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> refreshTable());
    }

    private void loadFilterSections() {
        List<Section> sections = sectionService.getAll();
        Section allSections = new Section(0, "All Sections", "", 0, 0, "");
        ObservableList<Section> filterData = FXCollections.observableArrayList();
        filterData.add(allSections);
        filterData.addAll(sections);
        sectionFilterCombo.setItems(filterData);
        sectionFilterCombo.getSelectionModel().selectFirst();
    }

    private void refreshTable() {
        String query = searchField.getText();
        Section sectionFilter = sectionFilterCombo.getValue();
        Integer sectionId = sectionFilter != null && sectionFilter.getId() > 0 ? sectionFilter.getId() : null;

        String membershipValue = membershipFilterCombo.getValue();
        MembershipType membershipType = null;
        if (membershipValue != null && !"All Types".equals(membershipValue)) {
            membershipType = MembershipType.valueOf(membershipValue);
        }

        tableData.setAll(memberService.searchAndFilter(query, sectionId, membershipType));
        AnimationUtil.animateTableRefresh(membersTable);
        updateMetrics();
    }

    private Member showMemberPopup(Member existing) {
        boolean editMode = existing != null;
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        Window owner = rootContainer.getScene() == null ? null : rootContainer.getScene().getWindow();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(editMode ? "Edit Member" : "Add Member");

        Label titleLabel = new Label(editMode ? "Edit Member" : "Create Member");
        titleLabel.getStyleClass().add("popup-title");

        Label subtitleLabel = new Label("Fill in the profile data and save.");
        subtitleLabel.getStyleClass().add("page-subtitle");

        TextField firstNameField = new TextField(editMode ? existing.getFirstName() : "");
        TextField lastNameField = new TextField(editMode ? existing.getLastName() : "");
        TextField emailField = new TextField(editMode ? existing.getEmail() : "");
        TextField phoneField = new TextField(editMode ? safe(existing.getPhone()) : "");
        phoneField.setPromptText("+373-69-123-456");
        TextField ageField = new TextField(editMode ? String.valueOf(existing.getAge()) : "");

        ComboBox<MembershipType> membershipTypeCombo = new ComboBox<>(FXCollections.observableArrayList(MembershipType.values()));
        if (editMode) {
            membershipTypeCombo.setValue(existing.getMembershipType());
        }

        ComboBox<Section> sectionCombo = new ComboBox<>(FXCollections.observableArrayList(sectionService.getAll()));
        sectionCombo.setConverter(sectionConverter());
        if (editMode) {
            sectionCombo.getItems().stream()
                    .filter(s -> s.getId() == existing.getSectionId())
                    .findFirst()
                    .ifPresent(sectionCombo::setValue);
        }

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
        grid.add(new Label("Age"), 0, 4);
        grid.add(ageField, 1, 4);
        grid.add(new Label("Membership"), 0, 5);
        grid.add(membershipTypeCombo, 1, 5);
        grid.add(new Label("Section"), 0, 6);
        grid.add(sectionCombo, 1, 6);
        grid.getStyleClass().add("popup-grid");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);

        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("secondary-button");
        Button saveButton = new Button(editMode ? "Save Changes" : "Add Member");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        AnimationUtil.attachHoverMotion(saveButton);
        AnimationUtil.attachHoverMotion(cancelButton);

        AtomicReference<Member> result = new AtomicReference<>();
        saveButton.setOnAction(event -> {
            try {
                int age = Integer.parseInt(ageField.getText().trim());
                MembershipType type = membershipTypeCombo.getValue();
                Section section = sectionCombo.getValue();
                if (type == null || section == null) {
                    throw new IllegalArgumentException("Membership type and section are required.");
                }

                Member member = new Member();
                if (editMode) {
                    member.setId(existing.getId());
                }
                member.setFirstName(firstNameField.getText().trim());
                member.setLastName(lastNameField.getText().trim());
                member.setEmail(emailField.getText().trim());
                member.setPhone(phoneField.getText().trim());
                member.setAge(age);
                member.setMembershipType(type);
                member.setSectionId(section.getId());
                member.setSectionName(section.getName());
                result.set(member);
                stage.close();
            } catch (NumberFormatException ex) {
                errorLabel.setText("Age must be a valid positive integer.");
            } catch (Exception ex) {
                errorLabel.setText(ex.getMessage());
            }
        });
        cancelButton.setOnAction(event -> stage.close());

        HBox actions = new HBox(10, cancelButton, saveButton);
        actions.getStyleClass().add("popup-actions");

        VBox popupRoot = new VBox(10, titleLabel, subtitleLabel, grid, errorLabel, actions);
        popupRoot.getStyleClass().add("popup-root");

        Scene scene = new Scene(popupRoot, 520, 510);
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
        List<Member> all = memberService.getAll();
        totalMembersMetricLabel.setText(String.valueOf(all.size()));
        filteredMembersMetricLabel.setText(String.valueOf(tableData.size()));

        double avgAge = tableData.stream().mapToInt(Member::getAge).average().orElse(0);
        averageAgeMetricLabel.setText(String.format("%.1f", avgAge));

        long premiumCount = tableData.stream()
                .filter(m -> m.getMembershipType() == MembershipType.PREMIUM || m.getMembershipType() == MembershipType.VIP)
                .count();
        double ratio = tableData.isEmpty() ? 0 : (premiumCount * 100.0 / tableData.size());
        premiumShareMetricLabel.setText(String.format("%.0f%%", ratio));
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

    private StringConverter<Section> sectionConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Section section) {
                return section == null ? "" : section.getName();
            }

            @Override
            public Section fromString(String string) {
                return null;
            }
        };
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
