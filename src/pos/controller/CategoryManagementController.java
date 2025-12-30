package pos.controller;

import java.net.URL;
import java.sql.Connection;
import java.util.ResourceBundle;
import javafx.collections.*;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import pos.model.DBconnection;
import session.Category;
import pos.model.CategoryDAO;
import pos.util.AlertUtil;


public class CategoryManagementController implements Initializable {

    @FXML private TableView<Category> tableView;
    @FXML private TableColumn<Category, Integer> colId;
    @FXML private TableColumn<Category, String> colName;
    @FXML private TextField txtName;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private Button btnAdd, btnUpdate, btnDeactivate;

    private Connection conn;
    private ObservableList<Category> allCategories = FXCollections.observableArrayList();
    private ObservableList<Category> filteredCategories = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("category"));

        setupFilter();
        setupButtonStates();
        loadTable();
    }
    
    private void setupFilter() {
        filterComboBox.getItems().addAll("All Categories", "Active", "Deactivated");
        filterComboBox.setValue("All Categories");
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
                txtName.setText(newSelection.toString());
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
    }

    private void loadTable() {
        try {
            allCategories = CategoryDAO.getAllCategories(conn);
            if (allCategories == null) {
                allCategories = FXCollections.observableArrayList();
            }
            applyFilter();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to load categories.\n" + e.getMessage());
            allCategories = FXCollections.observableArrayList();
            applyFilter();
        }
    }
    
    private void applyFilter() {
        String filterValue = filterComboBox.getValue();
        filteredCategories.clear();
        
        for (Category category : allCategories) {
            if (filterValue == null || filterValue.equals("All Categories")) {
                // Show all categories
                filteredCategories.add(category);
            } else if (filterValue.equals("Active")) {
                if (category.getIsActive()) {
                    filteredCategories.add(category);
                }
            } else if (filterValue.equals("Deactivated")) {
                if (!category.getIsActive()) {
                    filteredCategories.add(category);
                }
            }
        }
        
        tableView.setItems(filteredCategories);
    }

    @FXML
    private void addCategory() {
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Category name is required.");
            return;
        }

        try {
            // Try with isActive column first
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO category (name, isActive) VALUES (?, 1)")) {
                ps.setString(1, txtName.getText().trim());
                ps.executeUpdate();
            } catch (java.sql.SQLException e) {
                // If isActive column doesn't exist, insert without it
                if (e.getMessage().contains("isActive")) {
                    CategoryDAO.insertCategory(conn, txtName.getText().trim());
                } else {
                    throw e;
                }
            }
            
            clearFields();
            tableView.getSelectionModel().clearSelection();
            loadTable();
            AlertUtil.info("Success", "Category added successfully.");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add category.\n" + e.getMessage());
        }
    }

    @FXML
    private void updateCategory() {
        Category c = tableView.getSelectionModel().getSelectedItem();
        if (c == null) {
            AlertUtil.warning("No Selection", "Please select a category to update.");
            return;
        }
        
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Category name is required.");
            return;
        }

        try {
            CategoryDAO.updateCategory(conn, c.getId(), txtName.getText().trim());
            loadTable();
            AlertUtil.info("Success", "Category updated successfully.");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update category.\n" + e.getMessage());
        }
    }

    @FXML
    private void deactivateCategory() {
        Category c = tableView.getSelectionModel().getSelectedItem();
        if (c == null) {
            AlertUtil.warning("No Selection", "Please select a category.");
            return;
        }

        boolean isCurrentlyActive = c.getIsActive();
        String action = isCurrentlyActive ? "deactivate" : "activate";
        String actionTitle = isCurrentlyActive ? "Deactivate Category" : "Activate Category";
        String confirmMessage = isCurrentlyActive 
            ? "Are you sure you want to deactivate the category '" + c.getCategory() + "'?"
            : "Are you sure you want to activate the category '" + c.getCategory() + "'?";

        if (!AlertUtil.confirm(actionTitle, confirmMessage)) return;

        try {
            // Check if isActive column exists, if not add it
            try (java.sql.PreparedStatement checkCol = conn.prepareStatement(
                "SELECT COUNT(*) as count FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'category' AND COLUMN_NAME = 'isActive'")) {
                java.sql.ResultSet rs = checkCol.executeQuery();
                if (rs.next() && rs.getInt("count") == 0) {
                    // Add isActive column if it doesn't exist
                    try (java.sql.PreparedStatement alterTable = conn.prepareStatement(
                        "ALTER TABLE category ADD COLUMN isActive BOOLEAN DEFAULT TRUE")) {
                        alterTable.executeUpdate();
                    }
                }
            }
            
            int newStatus = isCurrentlyActive ? 0 : 1;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE category SET isActive = ? WHERE id = ?")) {
                ps.setInt(1, newStatus);
                ps.setInt(2, c.getId());
                ps.executeUpdate();
                
                clearFields();
                loadTable();
                tableView.getSelectionModel().clearSelection();
                
                String successMessage = isCurrentlyActive 
                    ? "Category deactivated successfully!" 
                    : "Category activated successfully!";
                AlertUtil.info("Success", successMessage);
            }
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to " + action + " category.\n" + e.getMessage());
        }
    }

}
