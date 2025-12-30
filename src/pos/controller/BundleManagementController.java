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

public class BundleManagementController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private Label lblSummary;
    @FXML private TableView<BundleItem> tableView;
    @FXML private TableColumn<BundleItem,Integer> colId;
    @FXML private TableColumn<BundleItem,String> colItemName;
    @FXML private TableColumn<BundleItem,Integer> colQty;

    @FXML private ComboBox<ProductPick> cmbProducts;
    @FXML private TextField txtQty;
    @FXML private Button btnAdd, btnAddAnother, btnUpdate, btnDelete;

    private Connection conn;
    private int bundleProductId;

    public void setBundleProduct(int productId, String productName){
        this.bundleProductId = productId;
        lblTitle.setText("Bundle Items - " + productName);
        loadProducts();
        reload();
    }

    @Override public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colItemName.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        setupButtonStates();
    }
    
    private void setupButtonStates() {
        // Initially disable update and delete buttons
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
        btnAddAnother.setDisable(true);
        // Add button is enabled when no selection
        btnAdd.setDisable(false);
        
        // Listen to table selection changes
        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            btnUpdate.setDisable(!hasSelection);
            btnDelete.setDisable(!hasSelection);
            btnAddAnother.setDisable(hasSelection);
            // Disable Add button when a row is selected
            btnAdd.setDisable(hasSelection);
            
            if (hasSelection) {
                BundleItem bi = newSelection;
                txtQty.setText(String.valueOf(bi.getQuantity()));
                // Select the product in combo box if possible
                for (ProductPick p : cmbProducts.getItems()) {
                    if (p.id == bi.getItemProductId()) {
                        cmbProducts.getSelectionModel().select(p);
                        break;
                    }
                }
            } else {
                clearFields();
            }
        });
    }
    
    private void clearFields() {
        txtQty.clear();
        cmbProducts.getSelectionModel().clearSelection();
    }

    private void loadProducts(){
        ObservableList<ProductPick> list = FXCollections.observableArrayList();
        // Exclude the bundle product itself, products already in the bundle, and only show active products
        String sql = "SELECT p.id, p.name FROM product p " +
                     "WHERE p.isActive=1 " +
                     "AND p.id != ? " +
                     "AND p.id NOT IN (SELECT itemProductId FROM productbundle WHERE bundleProductId=?) " +
                     "ORDER BY p.name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bundleProductId);
            ps.setInt(2, bundleProductId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductPick(rs.getInt("id"), rs.getString("name")));
                }
            }
        } catch(Exception e){ e.printStackTrace(); }
        cmbProducts.setItems(list);
    }

    private void reload(){
        ObservableList<BundleItem> items = BundleDAO.getItems(conn, bundleProductId);
        tableView.setItems(items);
        updateSummary(items);
    }
    
    private void updateSummary(ObservableList<BundleItem> items) {
        int totalItems = items.size();
        int totalQuantity = 0;
        for (BundleItem item : items) {
            totalQuantity += item.getQuantity();
        }
        lblSummary.setText("Total Items: " + totalItems + " | Total Quantity: " + totalQuantity);
    }

    private boolean addItemInternal(boolean clearAfterAdd) {
        ProductPick p = cmbProducts.getSelectionModel().getSelectedItem();
        if(p == null) {
            AlertUtil.warning("Validation", "Please select a product.");
            return false;
        }
        
        // Prevent adding the bundle product as its own item
        if (p.id == bundleProductId) {
            AlertUtil.warning("Validation", "A product cannot be a bundle item of itself.");
            return false;
        }
        
        // Check if item already exists in bundle (enforce unique constraint)
        if (BundleDAO.itemExists(conn, bundleProductId, p.id)) {
            AlertUtil.warning("Validation", "This product is already in the bundle. Please select it from the table and use Update to change the quantity.");
            return false;
        }
        
        int qty = parseI(txtQty.getText());
        if (qty <= 0) {
            AlertUtil.warning("Validation", "Quantity must be greater than 0.");
            return false;
        }
        
        try {
            BundleDAO.insert(conn, bundleProductId, p.id, qty);
            
            if (clearAfterAdd) {
                clearFields();
                tableView.getSelectionModel().clearSelection();
            } else {
                // Keep quantity field for quick adding, but clear product selection
                txtQty.setText("1"); // Reset to default quantity
                cmbProducts.getSelectionModel().clearSelection();
            }
            
            reload();
            loadProducts(); // Reload products to exclude the newly added item
            
            if (clearAfterAdd) {
                AlertUtil.info("Success", "Bundle item added successfully!");
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            // Handle unique constraint violation
            if (e.getMessage().contains("Duplicate entry") || e.getMessage().contains("UNIQUE constraint")) {
                AlertUtil.warning("Validation", "This product is already in the bundle. Please select it from the table and use Update to change the quantity.");
            } else {
                AlertUtil.error("Error", "Failed to add bundle item.\n" + e.getMessage());
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add bundle item.\n" + e.getMessage());
            return false;
        }
    }
    
    @FXML private void addItem(){
        addItemInternal(true);
    }
    
    @FXML private void addAnotherItem(){
        if (addItemInternal(false)) {
            // Focus back on product selection for quick adding
            cmbProducts.requestFocus();
        }
    }

    @FXML private void updateQty(){
        BundleItem bi = tableView.getSelectionModel().getSelectedItem();
        if(bi == null) {
            AlertUtil.warning("No Selection", "Please select a bundle item to update.");
            return;
        }
        
        int qty = parseI(txtQty.getText());
        if (qty <= 0) {
            AlertUtil.warning("Validation", "Quantity must be greater than 0.");
            return;
        }
        
        try {
            BundleDAO.update(conn, bi.getId(), qty);
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            AlertUtil.info("Success", "Bundle item updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update bundle item.\n" + e.getMessage());
        }
    }

    @FXML private void deleteItem(){
        BundleItem bi = tableView.getSelectionModel().getSelectedItem();
        if(bi == null) {
            AlertUtil.warning("No Selection", "Please select a bundle item to delete.");
            return;
        }
        
        boolean confirmed = AlertUtil.confirm("Delete Bundle Item", 
            "Are you sure you want to delete this bundle item?");
        
        if (!confirmed) return;
        
        try {
            BundleDAO.delete(conn, bi.getId());
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            loadProducts(); // Reload products to include the deleted item back in the dropdown
            AlertUtil.info("Success", "Bundle item deleted successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to delete bundle item.\n" + e.getMessage());
        }
    }

    private int parseI(String s){ try { return Integer.parseInt(s.trim()); } catch(Exception e){ return 1; } }

    public static class ProductPick {
        public final int id; public final String name;
        public ProductPick(int id, String name){ this.id=id; this.name=name; }
        @Override public String toString(){ return name; }
    }
}
