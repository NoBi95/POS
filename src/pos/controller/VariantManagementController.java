package pos.controller;

import java.net.URL;
import java.sql.*;
import java.util.ResourceBundle;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import pos.model.*;
import pos.util.AlertUtil;

public class VariantManagementController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private TableView<ProductVariant> tableView;
    @FXML private TableColumn<ProductVariant,Integer> colId;
    @FXML private TableColumn<ProductVariant,String> colName;
    @FXML private TableColumn<ProductVariant,String> colSku;
    @FXML private TableColumn<ProductVariant,String> colBarcode;
    @FXML private TableColumn<ProductVariant,java.math.BigDecimal> colPrice;
    @FXML private TableColumn<ProductVariant,Integer> colStock;
    @FXML private TableColumn<ProductVariant,Boolean> colActive;

    @FXML private TextField txtName, txtSku, txtBarcode, txtPrice, txtCost, txtStock;
    @FXML private CheckBox chkActive;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private Button btnAdd, btnUpdate, btnDeactivate;

    private Connection conn;
    private int productId;
    private ObservableList<ProductVariant> allVariants = FXCollections.observableArrayList();
    private ObservableList<ProductVariant> filteredVariants = FXCollections.observableArrayList();

    public void setProduct(int productId, String productName) {
        this.productId = productId;
        lblTitle.setText("Manage Variants - " + productName);
        reload();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colActive.setCellValueFactory(new PropertyValueFactory<>("isActive"));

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
                ProductVariant v = newSelection;
                txtName.setText(v.getName());
                txtSku.setText(v.getSku() != null ? v.getSku() : "");
                txtBarcode.setText(v.getBarcode() != null ? v.getBarcode() : "");
                txtPrice.setText(v.getPrice() == null ? "0" : v.getPrice().toString());
                txtCost.setText(v.getCost() == null ? "0" : v.getCost().toString());
                txtStock.setText(String.valueOf(v.getStock()));
                chkActive.setSelected(v.getIsActive());
                updateButtonText(v.getIsActive());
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
        txtSku.clear();
        txtBarcode.clear();
        txtPrice.clear();
        txtCost.clear();
        txtStock.clear();
        chkActive.setSelected(true);
    }

    private void reload() {
        if (productId <= 0) return;
        allVariants = VariantDAO.getByProduct(conn, productId);
        applyFilter();
    }
    
    private void applyFilter() {
        String filterValue = filterComboBox.getValue();
        filteredVariants.clear();
        
        for (ProductVariant variant : allVariants) {
            if (filterValue == null || filterValue.equals("Active")) {
                if (variant.getIsActive()) {
                    filteredVariants.add(variant);
                }
            } else if (filterValue.equals("Deactivated")) {
                if (!variant.getIsActive()) {
                    filteredVariants.add(variant);
                }
            }
        }
        
        tableView.setItems(filteredVariants);
    }

    @FXML private void addVariant() {
        // Validation
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Variant name is required.");
            return;
        }
        
        if (productId <= 0) {
            AlertUtil.error("Error", "No product selected.");
            return;
        }
        
        try {
            VariantDAO.insert(conn, productId,
                    txtName.getText().trim(),
                    txtSku.getText().trim(),
                    txtBarcode.getText().trim(),
                    parseD(txtPrice.getText()),
                    parseD(txtCost.getText()),
                    parseI(txtStock.getText()),
                    chkActive.isSelected()
            );
            
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            AlertUtil.info("Success", "Variant added successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add variant.\n" + e.getMessage());
        }
    }

    @FXML private void updateVariant() {
        ProductVariant v = tableView.getSelectionModel().getSelectedItem();
        if (v == null) {
            AlertUtil.warning("No Selection", "Please select a variant to update.");
            return;
        }
        
        // Validation
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Variant name is required.");
            return;
        }
        
        try {
            VariantDAO.update(conn, v.getId(),
                    txtName.getText().trim(),
                    txtSku.getText().trim(),
                    txtBarcode.getText().trim(),
                    parseD(txtPrice.getText()),
                    parseD(txtCost.getText()),
                    parseI(txtStock.getText()),
                    chkActive.isSelected()
            );
            reload();
            AlertUtil.info("Success", "Variant updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update variant.\n" + e.getMessage());
        }
    }

    @FXML private void deactivateVariant() {
        ProductVariant v = tableView.getSelectionModel().getSelectedItem();
        if (v == null) {
            AlertUtil.warning("No Selection", "Please select a variant.");
            return;
        }

        boolean isCurrentlyActive = v.getIsActive();
        String action = isCurrentlyActive ? "deactivate" : "activate";
        String actionTitle = isCurrentlyActive ? "Deactivate Variant" : "Activate Variant";
        String confirmMessage = isCurrentlyActive 
            ? "Are you sure you want to deactivate the variant '" + v.getName() + "'?"
            : "Are you sure you want to activate the variant '" + v.getName() + "'?";

        if (!AlertUtil.confirm(actionTitle, confirmMessage)) return;

        try {
            // Update isActive status
            VariantDAO.update(conn, v.getId(),
                    v.getName(),
                    v.getSku(),
                    v.getBarcode(),
                    v.getPrice() != null ? v.getPrice().doubleValue() : 0.0,
                    v.getCost() != null ? v.getCost().doubleValue() : 0.0,
                    v.getStock(),
                    !isCurrentlyActive  // Toggle status
            );
            
            clearFields();
            reload();
            tableView.getSelectionModel().clearSelection();
            
            String successMessage = isCurrentlyActive 
                ? "Variant deactivated successfully!" 
                : "Variant activated successfully!";
            AlertUtil.info("Success", successMessage);
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to " + action + " variant.\n" + e.getMessage());
        }
    }

    private int parseI(String s){ try { return Integer.parseInt(s.trim()); } catch(Exception e){ return 0; } }
    private double parseD(String s){ try { return Double.parseDouble(s.trim()); } catch(Exception e){ return 0; } }
}
