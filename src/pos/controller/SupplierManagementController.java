package pos.controller;

import java.net.URL;
import java.sql.*;
import java.util.ResourceBundle;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import pos.model.DBconnection;
import pos.model.Supplier;
import pos.util.AlertUtil;

public class SupplierManagementController implements Initializable {

    @FXML private TableView<Supplier> tableView;
    @FXML private TableColumn<Supplier, Integer> colId;
    @FXML private TableColumn<Supplier, String> colName;
    @FXML private TableColumn<Supplier, String> colEmail;
    @FXML private TableColumn<Supplier, String> colPhone;

    @FXML private TextField txtName, txtEmail, txtPhone, txtAddress;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private Button btnAdd, btnUpdate, btnDeactivate;

    private Connection conn;
    private ObservableList<Supplier> allSuppliers = FXCollections.observableArrayList();
    private ObservableList<Supplier> filteredSuppliers = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));

        setupFilter();
        setupButtonStates();
        loadTable();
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
                txtName.setText(newSelection.getName());
                txtEmail.setText(newSelection.getEmail());
                txtPhone.setText(newSelection.getPhone());
                txtAddress.setText(newSelection.getAddress());
                updateButtonText(newSelection.getIsActive());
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
        txtEmail.clear();
        txtPhone.clear();
        txtAddress.clear();
    }

    private void loadTable() {
        allSuppliers.clear();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM supplier");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                boolean isActive = true;
                try {
                    // Check if isActive column exists
                    isActive = rs.getBoolean("isActive");
                } catch (SQLException e) {
                    // Column doesn't exist, default to true
                    isActive = true;
                }
                
                allSuppliers.add(new Supplier(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("address"),
                        isActive
                ));
            }
        } catch (Exception e) { 
            e.printStackTrace(); 
        }

        applyFilter();
    }
    
    private void applyFilter() {
        String filterValue = filterComboBox.getValue();
        filteredSuppliers.clear();
        
        for (Supplier supplier : allSuppliers) {
            if (filterValue == null || filterValue.equals("Active")) {
                if (supplier.getIsActive()) {
                    filteredSuppliers.add(supplier);
                }
            } else if (filterValue.equals("Deactivated")) {
                if (!supplier.getIsActive()) {
                    filteredSuppliers.add(supplier);
                }
            }
        }
        
        tableView.setItems(filteredSuppliers);
    }

    @FXML
    private void addSupplier() {
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Supplier name is required.");
            return;
        }
        
        try {
            // Try with isActive column first
            try (PreparedStatement ps =
                 conn.prepareStatement("INSERT INTO supplier (name,email,phone,address,isActive) VALUES (?,?,?,?,1)")) {
                ps.setString(1, txtName.getText().trim());
                ps.setString(2, txtEmail.getText().trim());
                ps.setString(3, txtPhone.getText().trim());
                ps.setString(4, txtAddress.getText().trim());
                ps.executeUpdate();
            } catch (SQLException e) {
                // If isActive column doesn't exist, insert without it
                if (e.getMessage().contains("isActive")) {
                    try (PreparedStatement ps =
                         conn.prepareStatement("INSERT INTO supplier (name,email,phone,address) VALUES (?,?,?,?)")) {
                        ps.setString(1, txtName.getText().trim());
                        ps.setString(2, txtEmail.getText().trim());
                        ps.setString(3, txtPhone.getText().trim());
                        ps.setString(4, txtAddress.getText().trim());
                        ps.executeUpdate();
                    }
                } else {
                    throw e;
                }
            }
            
            clearFields();
            tableView.getSelectionModel().clearSelection();
            loadTable();
            AlertUtil.info("Success", "Supplier added successfully!");
        } catch (Exception e) { 
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add supplier.\n" + e.getMessage());
        }
    }

    @FXML
    private void updateSupplier() {
        Supplier s = tableView.getSelectionModel().getSelectedItem();
        if (s == null) {
            AlertUtil.warning("No Selection", "Please select a supplier to update.");
            return;
        }
        
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Supplier name is required.");
            return;
        }

        try (PreparedStatement ps =
             conn.prepareStatement("UPDATE supplier SET name=?,email=?,phone=?,address=? WHERE id=?")) {
            ps.setString(1, txtName.getText().trim());
            ps.setString(2, txtEmail.getText().trim());
            ps.setString(3, txtPhone.getText().trim());
            ps.setString(4, txtAddress.getText().trim());
            ps.setInt(5, s.getId());
            ps.executeUpdate();
            loadTable();
            AlertUtil.info("Success", "Supplier updated successfully!");
        } catch (Exception e) { 
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update supplier.\n" + e.getMessage());
        }
    }

    @FXML
    private void deactivateSupplier() {
        Supplier s = tableView.getSelectionModel().getSelectedItem();
        if (s == null) {
            AlertUtil.warning("No Selection", "Please select a supplier.");
            return;
        }

        boolean isCurrentlyActive = s.getIsActive();
        String action = isCurrentlyActive ? "deactivate" : "activate";
        String actionTitle = isCurrentlyActive ? "Deactivate Supplier" : "Activate Supplier";
        String confirmMessage = isCurrentlyActive 
            ? "Are you sure you want to deactivate the supplier '" + s.getName() + "'?"
            : "Are you sure you want to activate the supplier '" + s.getName() + "'?";

        if (!AlertUtil.confirm(actionTitle, confirmMessage)) return;

        try {
            // Check if isActive column exists, if not add it
            try (PreparedStatement checkCol = conn.prepareStatement(
                "SELECT COUNT(*) as count FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'supplier' AND COLUMN_NAME = 'isActive'")) {
                ResultSet rs = checkCol.executeQuery();
                if (rs.next() && rs.getInt("count") == 0) {
                    // Add isActive column if it doesn't exist
                    try (PreparedStatement alterTable = conn.prepareStatement(
                        "ALTER TABLE supplier ADD COLUMN isActive BOOLEAN DEFAULT TRUE")) {
                        alterTable.executeUpdate();
                    }
                }
            }
            
            int newStatus = isCurrentlyActive ? 0 : 1;
            try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE supplier SET isActive = ? WHERE id = ?")) {
                ps.setInt(1, newStatus);
                ps.setInt(2, s.getId());
                ps.executeUpdate();
                
                clearFields();
                loadTable();
                tableView.getSelectionModel().clearSelection();
                
                String successMessage = isCurrentlyActive 
                    ? "Supplier deactivated successfully!" 
                    : "Supplier activated successfully!";
                AlertUtil.info("Success", successMessage);
            }
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to " + action + " supplier.\n" + e.getMessage());
        }
    }

}
