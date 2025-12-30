package pos.controller;

import java.io.IOException;
import java.net.URL;
import java.sql.*;
import java.util.ResourceBundle;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import pos.model.*;
import pos.util.AlertUtil;

public class ModifierManagementController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private TableView<ProductModifier> tableView;
    @FXML private TableColumn<ProductModifier,Integer> colId;
    @FXML private TableColumn<ProductModifier,String> colName;
    @FXML private TableColumn<ProductModifier,String> colType;
    @FXML private TableColumn<ProductModifier,Boolean> colRequired;

    @FXML private TextField txtName;
    @FXML private ComboBox<String> cmbType;
    @FXML private CheckBox chkRequired;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private Button btnAdd, btnUpdate, btnDeactivate;

    private Connection conn;
    private int productId;
    private ObservableList<ProductModifier> allModifiers = FXCollections.observableArrayList();
    private ObservableList<ProductModifier> filteredModifiers = FXCollections.observableArrayList();

    public void setProduct(int productId, String productName){
        this.productId = productId;
        lblTitle.setText("Manage Modifiers - " + productName);
        reload();
    }

    @Override public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        cmbType.getItems().addAll("single", "multiple");

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colRequired.setCellValueFactory(new PropertyValueFactory<>("required"));

        setupFilter();
        setupButtonStates();
    }
    
    private void setupFilter() {
        filterComboBox.getItems().addAll("Active", "Deactivated");
        filterComboBox.setValue("Active");
        filterComboBox.setOnAction(e -> applyFilter());
    }
    
    private void setupButtonStates() {
        // Initially disable update and deactivate buttons
        btnUpdate.setDisable(true);
        btnDeactivate.setDisable(true);
        // Add button is enabled when no selection
        btnAdd.setDisable(false);
        
        // Listen to table selection changes
        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            btnUpdate.setDisable(!hasSelection);
            btnDeactivate.setDisable(!hasSelection);
            // Disable Add button when a row is selected
            btnAdd.setDisable(hasSelection);
            
            if (hasSelection) {
                ProductModifier m = newSelection;
                txtName.setText(m.getName());
                cmbType.setValue(m.getType());
                chkRequired.setSelected(m.getRequired());
                updateButtonText(m.getIsActive());
            } else {
                clearFields();
            }
        });
    }
    
    private void updateButtonText(boolean isActive) {
        if (isActive) {
            btnDeactivate.setText("Deactivate");
        } else {
            btnDeactivate.setText("Activate");
        }
    }
    
    private void clearFields() {
        txtName.clear();
        cmbType.setValue(null);
        chkRequired.setSelected(false);
    }

    private void reload(){
        if(productId <= 0) return;
        allModifiers = ModifierDAO.getByProduct(conn, productId);
        applyFilter();
    }
    
    private void applyFilter() {
        String filterValue = filterComboBox.getValue();
        filteredModifiers.clear();
        
        for (ProductModifier modifier : allModifiers) {
            if (filterValue == null || filterValue.equals("Active")) {
                if (modifier.getIsActive()) {
                    filteredModifiers.add(modifier);
                }
            } else if (filterValue.equals("Deactivated")) {
                if (!modifier.getIsActive()) {
                    filteredModifiers.add(modifier);
                }
            }
        }
        
        tableView.setItems(filteredModifiers);
    }

    @FXML private void addModifier(){
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Modifier name is required.");
            return;
        }
        
        if (cmbType.getValue() == null) {
            AlertUtil.warning("Validation", "Please select a modifier type.");
            return;
        }
        
        try {
            ModifierDAO.insert(conn, productId, txtName.getText().trim(), cmbType.getValue(), chkRequired.isSelected());
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            AlertUtil.info("Success", "Modifier added successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add modifier.\n" + e.getMessage());
        }
    }

    @FXML private void updateModifier(){
        ProductModifier m = tableView.getSelectionModel().getSelectedItem();
        if(m == null) {
            AlertUtil.warning("No Selection", "Please select a modifier to update.");
            return;
        }
        
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Modifier name is required.");
            return;
        }
        
        if (cmbType.getValue() == null) {
            AlertUtil.warning("Validation", "Please select a modifier type.");
            return;
        }
        
        try {
            ModifierDAO.update(conn, m.getId(), txtName.getText().trim(), cmbType.getValue(), chkRequired.isSelected());
            reload();
            AlertUtil.info("Success", "Modifier updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update modifier.\n" + e.getMessage());
        }
    }

    @FXML private void deactivateModifier(){
        ProductModifier m = tableView.getSelectionModel().getSelectedItem();
        if(m == null) {
            AlertUtil.warning("No Selection", "Please select a modifier.");
            return;
        }

        boolean isCurrentlyActive = m.getIsActive();
        String action = isCurrentlyActive ? "deactivate" : "activate";
        String actionTitle = isCurrentlyActive ? "Deactivate Modifier" : "Activate Modifier";
        String confirmMessage = isCurrentlyActive 
            ? "Are you sure you want to deactivate the modifier '" + m.getName() + "'?"
            : "Are you sure you want to activate the modifier '" + m.getName() + "'?";

        if (!AlertUtil.confirm(actionTitle, confirmMessage)) return;

        try {
            ModifierDAO.updateStatus(conn, m.getId(), !isCurrentlyActive);
            
            clearFields();
            reload();
            tableView.getSelectionModel().clearSelection();
            
            String successMessage = isCurrentlyActive 
                ? "Modifier deactivated successfully!" 
                : "Modifier activated successfully!";
            AlertUtil.info("Success", successMessage);
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to " + action + " modifier.\n" + e.getMessage());
        }
    }

    @FXML private void openOptions() throws IOException {
        ProductModifier m = tableView.getSelectionModel().getSelectedItem();
        if(m == null) {
            AlertUtil.warning("No Selection", "Please select a modifier to manage its options.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/ModifierOptions.fxml"));
            Scene scene = new Scene(loader.load());

            ModifierOptionsController c = loader.getController();
            c.setModifier(m.getId(), m.getName());

            Stage stage = new Stage();
            stage.setTitle("Modifier Options - " + m.getName());
            stage.setScene(scene);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to open modifier options.\n" + e.getMessage());
        }
    }
}
