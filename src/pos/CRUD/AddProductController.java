
package pos.CRUD;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;

import javafx.stage.FileChooser;
import java.io.File;

import java.sql.PreparedStatement;
import java.sql.Connection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import pos.model.CategoryDAO;
import pos.model.DBconnection;
import session.Category;
import pos.controller.ProductController;
import pos.model.Supplier;
import pos.util.AlertUtil;
import pos.model.VariantRow;
import pos.model.VariantDAO;
import pos.model.ProductVariant;
import pos.model.Product;
import java.sql.ResultSet;
import java.sql.Statement;
import javafx.scene.control.cell.PropertyValueFactory;
import java.math.BigDecimal;

public class AddProductController implements Initializable {

    @FXML
    private AnchorPane rootPane;
    @FXML
    private TextField txtName;
    @FXML
    private TextArea txtDescription;
    @FXML
    private ComboBox<Category> cmbCategory;
    @FXML
    private ComboBox<Supplier> cmbSupplier;
    @FXML
    private TextField txtSKU;
    @FXML
    private TextField txtBarcode;
    @FXML
    private ComboBox<String> cmbInventoryTracking;
    @FXML
    private TextField txtBaseUnit;
    @FXML
    private TextField txtPrice;
    @FXML
    private TextField txtCost;
    @FXML
    private TextField txtInitialStock;
    @FXML
    private TextField txtReorderLevel;
    @FXML
    private ComboBox<String> cmbProductType;
    @FXML
    private Button btnUploadImage;
    @FXML
    private Label lblImageName;
    @FXML
    private Button btnSubmit;
    
    private Connection conn;
    private ProductController productController;
    private boolean isEditMode = false;
    private int editingProductId = -1;
    
    @FXML private TableView<VariantRow> variantTable;
    @FXML private TableColumn<VariantRow, String> vNameCol;
    @FXML private TableColumn<VariantRow, String> vSkuCol;
    @FXML private TableColumn<VariantRow, String> vBarcodeCol;
    @FXML private TableColumn<VariantRow, Double> vPriceCol;
    @FXML private TableColumn<VariantRow, Double> vCostCol;
    @FXML private TableColumn<VariantRow, Integer> vStockCol;
    @FXML private TableColumn<VariantRow, Boolean> vActiveCol;

    @FXML private TextField vTxtName, vTxtSku, vTxtBarcode, vTxtPrice, vTxtCost, vTxtStock;
    @FXML private CheckBox vChkActive;

    private final ObservableList<VariantRow> variantRows = FXCollections.observableArrayList();
    @FXML
    private TextField txtDiscount;
    @FXML
    private Label headerLabel;


    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        
        cmbInventoryTracking.getItems().addAll("track_stock", "no_track");
        cmbProductType.getItems().addAll("simple", "variable");
        
        // Filter to show only active categories
        ObservableList<Category> allCategories = CategoryDAO.getAllCategories(conn);
        ObservableList<Category> activeCategories = FXCollections.observableArrayList();
        for (Category cat : allCategories) {
            if (cat.getIsActive()) {
                activeCategories.add(cat);
            }
        }
        cmbCategory.setItems(activeCategories);
        
        // Filter to show only active suppliers
        ObservableList<Supplier> allSuppliers = pos.model.SupplierDAO.getAllSuppliers(conn);
        System.out.println("AddProductController: Total suppliers loaded: " + allSuppliers.size());
        ObservableList<Supplier> activeSuppliers = FXCollections.observableArrayList();
        for (Supplier sup : allSuppliers) {
            if (sup.getIsActive()) {
                activeSuppliers.add(sup);
                System.out.println("AddProductController: Active supplier found: " + sup.getName());
            }
        }
        System.out.println("AddProductController: Active suppliers count: " + activeSuppliers.size());
        cmbSupplier.setItems(activeSuppliers);
        
        Category selectedCategory = cmbCategory.getSelectionModel().getSelectedItem();
        if(selectedCategory != null){
            int categoryId = selectedCategory.getId();
            System.out.println("Selected Category ID: " + categoryId);
        }
        
        // setup variant columns
        vNameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        vSkuCol.setCellValueFactory(new PropertyValueFactory<>("sku"));
        vBarcodeCol.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        vPriceCol.setCellValueFactory(new PropertyValueFactory<>("price"));
        vCostCol.setCellValueFactory(new PropertyValueFactory<>("cost"));
        vStockCol.setCellValueFactory(new PropertyValueFactory<>("stock"));
        vActiveCol.setCellValueFactory(new PropertyValueFactory<>("active"));

        variantTable.setItems(variantRows);
        
        // Set variant table to fit width without horizontal scrolling
        variantTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Disable variant section unless productType == variable
        cmbProductType.valueProperty().addListener((obs, old, val) -> {
            boolean isVariable = "variable".equalsIgnoreCase(val);
            variantTable.setDisable(!isVariable);
            vTxtName.setDisable(!isVariable);
            vTxtSku.setDisable(!isVariable);
            vTxtBarcode.setDisable(!isVariable);
            vTxtPrice.setDisable(!isVariable);
            vTxtCost.setDisable(!isVariable);
            vTxtStock.setDisable(!isVariable);
            vChkActive.setDisable(!isVariable);
        });

    }    

    @FXML
    private void handleProductSubmit(ActionEvent event) {
        if(event.getSource() == btnSubmit){
            submitProduct();
            System.out.println("Submitted");
        }
    }
    
    private void submitProduct() {
        double discountPercent = txtDiscount.getText().isEmpty()
        ? 0.0
        : Double.parseDouble(txtDiscount.getText());
        try {
            // Check if image is selected
            Object imagePathObj = lblImageName.getUserData();
            if (imagePathObj == null) {
                System.out.println("Please select a product image.");
                return;
            }
            String imagePath = imagePathObj.toString();

            // Required fields validation
            if (txtName.getText().isEmpty()) {
                System.out.println("Product name is required.");
                return;
            }
            if (cmbCategory.getSelectionModel().getSelectedItem() == null) {
                System.out.println("Please select a category.");
                return;
            }
            
            if (cmbSupplier.getSelectionModel().getSelectedItem() == null) {
                System.out.println("Please select a supplier.");
                return;
            }
            
            int supplierId = cmbSupplier.getSelectionModel().getSelectedItem().getId();
            String name = txtName.getText();
            String description = txtDescription.getText();
            Category category = cmbCategory.getSelectionModel().getSelectedItem();
            int categoryId = category.getId();
            
            String sku = txtSKU.getText();
            String barcode = txtBarcode.getText();
            String inventoryTracking = cmbInventoryTracking.getValue() != null ? cmbInventoryTracking.getValue() 
                                        : "track_stock";
            
            String baseUnit = txtBaseUnit.getText().isEmpty() ? "piece" 
                                : txtBaseUnit.getText();
            
            double price = txtPrice.getText().isEmpty() ? 0.0 
                                : Double.parseDouble(txtPrice.getText());
            
            double cost = txtCost.getText().isEmpty() ? 0.0 
                                : Double.parseDouble(txtCost.getText());
            
            int initialStock = txtInitialStock.getText().isEmpty() ? 0 
                                : Integer.parseInt(txtInitialStock.getText());
            
            int reorderLevel = txtReorderLevel.getText().isEmpty() ? 0 
                                : Integer.parseInt(txtReorderLevel.getText());
            
            String productType = cmbProductType.getValue() != null ?
                                 cmbProductType.getValue() : "simple";
            boolean isActive = true;

            String imagesJson = "[\"" + imagePath.replace("\\", "/") + "\"]";

            if (isEditMode && editingProductId > 0) {
                // UPDATE MODE
                String updateSql = "UPDATE product SET "
                        + "name = ?, description = ?, categoryId = ?, supplierId = ?, sku = ?, barcode = ?, "
                        + "inventoryTracking = ?, baseUnit = ?, price = ?, cost = ?, "
                        + "initialStock = ?, currentStock = ?, reorderLevel = ?, productType = ?, image = ?, images = ?, "
                        + "isActive = ?, updatedAt = NOW() "
                        + "WHERE id = ?";
                
                try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                    stmt.setString(1, name);
                    stmt.setString(2, description);
                    stmt.setInt(3, categoryId);
                    stmt.setInt(4, supplierId);
                    stmt.setString(5, sku);
                    stmt.setString(6, barcode);
                    stmt.setString(7, inventoryTracking);
                    stmt.setString(8, baseUnit);
                    stmt.setDouble(9, price);
                    stmt.setDouble(10, cost);
                    stmt.setInt(11, initialStock);
                    // Get current stock from database - don't update it unless explicitly changed
                    int currentStock = getCurrentStock(editingProductId);
                    stmt.setInt(12, currentStock);
                    stmt.setInt(13, reorderLevel);
                    stmt.setString(14, productType);
                    stmt.setString(15, imagePath);
                    stmt.setString(16, imagesJson);
                    stmt.setBoolean(17, isActive);
                    stmt.setInt(18, editingProductId);
                    
                    int rowsUpdated = stmt.executeUpdate();
                    
                    if (rowsUpdated > 0) {
                        // Handle variants for variable products
                        String selectedType = cmbProductType.getValue() != null ? cmbProductType.getValue() : "simple";
                        if ("variable".equalsIgnoreCase(selectedType)) {
                            // Delete existing variants
                            String deleteVariantsSql = "DELETE FROM productvariant WHERE productId = ?";
                            try (PreparedStatement delStmt = conn.prepareStatement(deleteVariantsSql)) {
                                delStmt.setInt(1, editingProductId);
                                delStmt.executeUpdate();
                            }
                            
                            // Insert new variants
                            if (variantRows.isEmpty()) {
                                AlertUtil.warning("Missing Variants", "Product type is variable. Please add at least 1 variant.");
                                return;
                            }
                            insertVariants(editingProductId);
                        } else {
                            // Delete variants if product type changed from variable to simple
                            String deleteVariantsSql = "DELETE FROM productvariant WHERE productId = ?";
                            try (PreparedStatement delStmt = conn.prepareStatement(deleteVariantsSql)) {
                                delStmt.setInt(1, editingProductId);
                                delStmt.executeUpdate();
                            }
                        }

                        AlertUtil.info("Success", "Product updated successfully!");
                        
                        if (productController != null) productController.reloadTable();
                        
                        closeWindow();
                    } else {
                        AlertUtil.error("Error", "Failed to update product.");
                    }
                }
            } else {
                // INSERT MODE
                String insertSql = "INSERT INTO product "
                        + "(name, description, categoryId, supplierId, sku, barcode, inventoryTracking, baseUnit, price, cost, "
                        + "initialStock, currentStock, reorderLevel, productType, image, images, isActive, createdAt, updatedAt) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";

                try (PreparedStatement stmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, name);
                    stmt.setString(2, description);
                    stmt.setInt(3, categoryId);
                    stmt.setInt(4, supplierId);
                    stmt.setString(5, sku);
                    stmt.setString(6, barcode);
                    stmt.setString(7, inventoryTracking);
                    stmt.setString(8, baseUnit);
                    stmt.setDouble(9, price);
                    stmt.setDouble(10, cost);
                    stmt.setInt(11, initialStock);
                    stmt.setInt(12, initialStock); // currentStock = initialStock for new products
                    stmt.setInt(13, reorderLevel);
                    stmt.setString(14, productType);
                    stmt.setString(15, imagePath);
                    stmt.setString(16, imagesJson);
                    stmt.setBoolean(17, isActive);
                    
                    int rowsInserted = stmt.executeUpdate();
                    
                    if (rowsInserted > 0) {
                        ResultSet keys = stmt.getGeneratedKeys();
                        int newProductId = -1;
                        if (keys.next()) newProductId = keys.getInt(1);
                        keys.close();
                        
                        String selectedType = cmbProductType.getValue() != null ? cmbProductType.getValue() : "simple";
                        if ("variable".equalsIgnoreCase(selectedType)) {
                            if (variantRows.isEmpty()) {
                                AlertUtil.warning("Missing Variants", "Product type is variable. Please add at least 1 variant.");
                                return;
                            }
                            insertVariants(newProductId);
                        }

                        AlertUtil.info("Success", "Product saved successfully!");
                        
                        if (productController != null) productController.reloadTable();
                        
                        clearFields();
                        variantRows.clear(); // clear variant list too
                        closeWindow();
                    }
                }
            }


        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @FXML
    private void handleUploadImage(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Product Image");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File selectedFile = fileChooser.showOpenDialog(rootPane.getScene().getWindow());
        if (selectedFile != null) {
            lblImageName.setText(selectedFile.getName());
            lblImageName.setUserData(selectedFile.getAbsolutePath()); // store path
        }
    }
    
    private void clearFields(){
        txtName.clear();
        txtDescription.clear();
        txtSKU.clear();
        txtBarcode.clear();
        txtBaseUnit.clear();
        txtPrice.clear();
        txtDiscount.clear();
        txtCost.clear();
        txtInitialStock.clear();
        txtReorderLevel.clear();

        cmbCategory.getSelectionModel().clearSelection();
        cmbSupplier.getSelectionModel().clearSelection();
        cmbInventoryTracking.getSelectionModel().clearSelection();
        cmbProductType.getSelectionModel().clearSelection();

        lblImageName.setText("");
        lblImageName.setUserData(null);
    }
    
    private void closeWindow(){
        Stage loginStage = (Stage) btnSubmit.getScene().getWindow();
        loginStage.close();
    }
    
    public void setProductController(ProductController productController) {
        this.productController = productController;
    }
    
    public void setEditMode(boolean editMode, Product product) {
        this.isEditMode = editMode;
        
        if (headerLabel != null) {
            headerLabel.setText(editMode ? "Update Product" : "Add New Product");
        }
        
        if (editMode && product != null) {
            this.editingProductId = product.getId();
            loadProductData(product);
        } else {
            this.editingProductId = -1;
            clearFields();
            variantRows.clear();
        }
    }
    
    private void loadProductData(Product product) {
        // Load basic product data
        txtName.setText(product.getName());
        txtDescription.setText(product.getDescription() != null ? product.getDescription() : "");
        txtSKU.setText(product.getSku());
        txtBarcode.setText(product.getBarcode());
        txtBaseUnit.setText(product.getBaseUnit());
        txtPrice.setText(product.getPrice().toString());
        txtCost.setText(product.getCost().toString());
        txtInitialStock.setText(String.valueOf(product.getInitialStock()));
        txtDiscount.setText("0.0"); // Default discount
        
        // Set category - if not found in active list, fetch and add it (even if inactive)
        Category selectedCategory = null;
        for (Category cat : cmbCategory.getItems()) {
            if (cat.getId() == product.getCategoryId()) {
                selectedCategory = cat;
                break;
            }
        }
        if (selectedCategory == null && product.getCategoryId() > 0) {
            // Category not in active list, fetch it from database
            ObservableList<Category> allCategories = CategoryDAO.getAllCategories(conn);
            for (Category cat : allCategories) {
                if (cat.getId() == product.getCategoryId()) {
                    cmbCategory.getItems().add(cat); // Add even if inactive
                    selectedCategory = cat;
                    break;
                }
            }
        }
        if (selectedCategory != null) {
            cmbCategory.getSelectionModel().select(selectedCategory);
        }
        
        // Set supplier - if not found in active list, fetch and add it (even if inactive)
        Supplier selectedSupplier = null;
        for (Supplier sup : cmbSupplier.getItems()) {
            if (sup.getId() == product.getSupplierId()) {
                selectedSupplier = sup;
                break;
            }
        }
        if (selectedSupplier == null && product.getSupplierId() > 0) {
            // Supplier not in active list, fetch it from database
            ObservableList<Supplier> allSuppliers = pos.model.SupplierDAO.getAllSuppliers(conn);
            for (Supplier sup : allSuppliers) {
                if (sup.getId() == product.getSupplierId()) {
                    cmbSupplier.getItems().add(sup); // Add even if inactive
                    selectedSupplier = sup;
                    break;
                }
            }
        }
        if (selectedSupplier != null) {
            cmbSupplier.getSelectionModel().select(selectedSupplier);
        }
        
        // Set inventory tracking
        cmbInventoryTracking.setValue(product.getInventoryTracking());
        
        // Set product type and load variants if variable
        try {
            String sql = "SELECT productType, reorderLevel FROM product WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, product.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String productType = rs.getString("productType");
                        cmbProductType.setValue(productType);
                        
                        // discountPercent removed - not in schema
                        txtDiscount.setText("0.0");
                        
                        int reorderLevel = rs.getInt("reorderLevel");
                        txtReorderLevel.setText(String.valueOf(reorderLevel));
                        
                        // Load variants if product type is variable
                        if ("variable".equalsIgnoreCase(productType)) {
                            loadVariants(product.getId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Set image
        if (product.getImagePath() != null && !product.getImagePath().isEmpty()) {
            lblImageName.setText(new java.io.File(product.getImagePath()).getName());
            lblImageName.setUserData(product.getImagePath());
        }
    }
    
    private void loadVariants(int productId) {
        variantRows.clear();
        ObservableList<ProductVariant> variants = VariantDAO.getByProduct(conn, productId);
        
        for (ProductVariant variant : variants) {
            variantRows.add(new VariantRow(
                variant.getName(),
                variant.getSku() != null ? variant.getSku() : "",
                variant.getBarcode() != null ? variant.getBarcode() : "",
                variant.getPrice().doubleValue(),
                variant.getCost() != null ? variant.getCost().doubleValue() : 0.0,
                variant.getStock(),
                variant.getIsActive()
            ));
        }
    }

    @FXML
    private void addVariantRow() {
        String name = vTxtName.getText().trim();
        if (name.isEmpty()) {
            AlertUtil.warning("Validation", "Variant name is required.");
            return;
        }

        double price = parseD(vTxtPrice.getText());
        double cost = parseD(vTxtCost.getText());
        int stock = parseI(vTxtStock.getText());

        variantRows.add(new VariantRow(
                name,
                vTxtSku.getText().trim(),
                vTxtBarcode.getText().trim(),
                price,
                cost,
                stock,
                vChkActive.isSelected()
        ));

        vTxtName.clear();
        vTxtSku.clear();
        vTxtBarcode.clear();
        vTxtPrice.clear();
        vTxtCost.clear();
        vTxtStock.clear();
        vChkActive.setSelected(true);

        AlertUtil.info("Added", "Variant added to list.");
    }

    @FXML
    private void removeVariantRow() {
        VariantRow selected = variantTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.warning("No Selection", "Please select a variant to remove.");
            return;
        }
        variantRows.remove(selected);
        AlertUtil.info("Removed", "Variant removed.");
    }

    private int parseI(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private double parseD(String s) { try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0; } }
    
    
    private void insertVariants(int productId) throws Exception {
        String sql = "INSERT INTO productvariant (productId, name, sku, barcode, price, cost, stock, isActive, createdAt, updatedAt) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (VariantRow v : variantRows) {
                ps.setInt(1, productId);
                ps.setString(2, v.getName());
                ps.setString(3, v.getSku().isEmpty() ? null : v.getSku());
                ps.setString(4, v.getBarcode().isEmpty() ? null : v.getBarcode());
                ps.setDouble(5, v.getPrice());
                ps.setDouble(6, v.getCost());
                ps.setInt(7, v.getStock());
                ps.setBoolean(8, v.getActive());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        AlertUtil.info("Variants Saved", "All variants saved successfully.");
    }
    
    private int getCurrentStock(int productId) {
        try {
            String sql = "SELECT currentStock FROM product WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("currentStock");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0; // Default to 0 if not found
    }

}

