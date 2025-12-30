package pos.controller;

import java.sql.Connection;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Callback;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import javafx.scene.control.cell.PropertyValueFactory;
import pos.model.DBconnection;
import pos.model.Product;
import pos.model.CategoryDAO;
import pos.model.SupplierDAO;
import pos.model.Supplier;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javafx.scene.image.ImageView;
import pos.CRUD.AddProductController;
import pos.util.AlertUtil;
import session.Category;


public class ProductController implements Initializable {

    private Button logoutButton;
    private Label cashierName;
    private Label roleType;
    @FXML
    private AnchorPane sidebarContainer;

    @FXML private TableView<Product> tableView;
    @FXML private TableColumn<Product, Integer> idColumn;
    @FXML private TableColumn<Product, String> nameColumn;
    @FXML private TableColumn<Product, String> descriptionColumn;
    @FXML private TableColumn<Product, Integer> categoryColumn;
    @FXML private TableColumn<Product, Integer> supplierColumn;
    @FXML private TableColumn<Product, String> skuColumn;
    @FXML private TableColumn<Product, String> barcodeColumn;
    @FXML private TableColumn<Product, String> inventoryColumn;
    @FXML private TableColumn<Product, String> baseUnitColumn;
    @FXML private TableColumn<Product, BigDecimal> priceColumn;
    @FXML private TableColumn<Product, BigDecimal> costColumn;
    @FXML private TableColumn<Product, Integer> initialStockColumn;
    @FXML private TableColumn<Product, Integer> currentStockColumn;
    @FXML private TableColumn<Product, ImageView> imageColumn;
    @FXML private TableColumn<Product, Boolean> activeColumn;

    private Connection conn;
    @FXML
    private AnchorPane rootPane;
    @FXML
    private Button addProductButton;
    @FXML
    private Button updateProductButton;
    @FXML
    private Button deactivateProductButton;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> filterComboBox;
    @FXML
    private ComboBox<Category> categoryFilterComboBox;
    
    private ObservableList<Product> allProducts = FXCollections.observableArrayList();
    private ObservableList<Product> filteredProducts = FXCollections.observableArrayList();
    private ObservableList<Category> categoryCache = FXCollections.observableArrayList();
    private ObservableList<Supplier> supplierCache = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadSidebar();
        conn = DBconnection.getConnection();
        // Load categories and suppliers cache
        categoryCache = CategoryDAO.getAllCategories(conn);
        supplierCache = SupplierDAO.getAllSuppliers(conn);
        setupTableColumns();
        setupSearchAndFilter();
        loadProductData();
        setupTableResize();
        setupButtonStates();
        setupTableDoubleClick();
    }
    
    private void setupButtonStates() {
        // Initially disable update and deactivate buttons
        updateProductButton.setDisable(true);
        deactivateProductButton.setDisable(true);
        
        // Listen to table selection changes
        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            updateProductButton.setDisable(!hasSelection);
            deactivateProductButton.setDisable(!hasSelection);
            
            // Update button text based on product status
            if (hasSelection) {
                if (newSelection.getIsActive()) {
                    deactivateProductButton.setText("Deactivate Product");
                } else {
                    deactivateProductButton.setText("Activate Product");
                }
            }
        });
    }
    
    private void setupTableDoubleClick() {
        // Double-click on table row to open variant manager
        tableView.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Product> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    Product product = row.getItem();
                    openVariantManagerForProduct(product);
                }
            });
            return row;
        });
    }
    
    private void openVariantManagerForProduct(Product product) {
        if (product == null) {
            return;
        }
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/VariantManagement.fxml"));
            Parent root = loader.load();

            VariantManagementController c = loader.getController();
            c.setProduct(product.getId(), product.getName());

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.setTitle("Manage Variants - " + product.getName());
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Unable to open Variant Manager.\n" + e.getMessage());
        }
    }
    
    private void setupSearchAndFilter() {
        // Setup status filter combo box
        filterComboBox.getItems().addAll("Active", "Deactivated");
        filterComboBox.setValue("Active");
        
        // Setup category filter combo box
        ObservableList<Category> categories = FXCollections.observableArrayList();
        // Add "All Products" option first
        categories.add(new Category(-1, "All Products"));
        // Add all categories from database
        categories.addAll(CategoryDAO.getAllCategories(conn));
        categoryFilterComboBox.setItems(categories);
        // Set "All Products" as default
        categoryFilterComboBox.setValue(categories.get(0));
        
        // Listen to filter changes
        filterComboBox.setOnAction(e -> applyFilters());
        categoryFilterComboBox.setOnAction(e -> applyFilters());
        
        // Listen to search field changes
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            applyFilters();
        });
    }
    
    private void applyFilters() {
        String searchText = searchField.getText().toLowerCase().trim();
        String filterValue = filterComboBox.getValue();
        Category selectedCategory = categoryFilterComboBox.getValue();
        
        filteredProducts.clear();
        
        for (Product product : allProducts) {
            // Apply search filter
            boolean matchesSearch = searchText.isEmpty() ||
                product.getName().toLowerCase().contains(searchText) ||
                (product.getDescription() != null && product.getDescription().toLowerCase().contains(searchText)) ||
                product.getSku().toLowerCase().contains(searchText) ||
                product.getBarcode().toLowerCase().contains(searchText);
            
            if (!matchesSearch) {
                continue;
            }
            
            // Apply status filter
            boolean matchesFilter = true;
            if (filterValue != null) {
                if (filterValue.equals("Active")) {
                    matchesFilter = product.getIsActive();
                } else if (filterValue.equals("Deactivated")) {
                    matchesFilter = !product.getIsActive();
                }
            }
            
            if (!matchesFilter) {
                continue;
            }
            
            // Apply category filter
            boolean matchesCategory = true;
            if (selectedCategory != null && selectedCategory.getId() != -1) {
                // -1 is the special ID for "All Products"
                matchesCategory = product.getCategoryId() == selectedCategory.getId();
            }
            
            if (matchesCategory) {
                filteredProducts.add(product);
            }
        }
        
        tableView.setItems(filteredProducts);
    }
    
    private void setupTableResize() {
        // Use constrained resize policy to automatically fit columns to table width
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Make all columns resizable
        idColumn.setResizable(true);
        nameColumn.setResizable(true);
        descriptionColumn.setResizable(true);
        categoryColumn.setResizable(true);
        supplierColumn.setResizable(true);
        skuColumn.setResizable(true);
        barcodeColumn.setResizable(true);
        inventoryColumn.setResizable(true);
        initialStockColumn.setResizable(true);
        currentStockColumn.setResizable(true);
        imageColumn.setResizable(true);
        baseUnitColumn.setResizable(true);
        priceColumn.setResizable(true);
        costColumn.setResizable(true);
        activeColumn.setResizable(true);
    }

    private void loadSidebar() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/sidebar/sidebar.fxml"));
            AnchorPane sidebar = loader.load();
            
            // Get the sidebar controller and set Product as active
            pos.sidebar.SBController sidebarController = loader.getController();
            if (sidebarController != null) {
                sidebarController.setActiveButtonByName("product");
            }
            
            sidebarContainer.getChildren().setAll(sidebar);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleLogoutButton(ActionEvent event) throws IOException {
        Parent parent = FXMLLoader.load(getClass().getResource("/pos/view/Login.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(parent));
        stage.show();

        Stage logoutStage = (Stage) logoutButton.getScene().getWindow();
        logoutStage.close();
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        
        // Category column - display category name instead of ID
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("categoryId"));
        categoryColumn.setCellFactory(new Callback<TableColumn<Product, Integer>, TableCell<Product, Integer>>() {
            @Override
            public TableCell<Product, Integer> call(TableColumn<Product, Integer> param) {
                return new TableCell<Product, Integer>() {
                    @Override
                    protected void updateItem(Integer categoryId, boolean empty) {
                        super.updateItem(categoryId, empty);
                        if (empty || categoryId == null) {
                            setText(null);
                        } else {
                            // Look up category name from the category list
                            String categoryName = getCategoryName(categoryId);
                            setText(categoryName);
                        }
                    }
                };
            }
        });
        
        // Supplier column - display supplier name instead of ID
        supplierColumn.setCellValueFactory(new PropertyValueFactory<>("supplierId"));
        supplierColumn.setCellFactory(new Callback<TableColumn<Product, Integer>, TableCell<Product, Integer>>() {
            @Override
            public TableCell<Product, Integer> call(TableColumn<Product, Integer> param) {
                return new TableCell<Product, Integer>() {
                    @Override
                    protected void updateItem(Integer supplierId, boolean empty) {
                        super.updateItem(supplierId, empty);
                        if (empty || supplierId == null) {
                            setText(null);
                        } else {
                            // Look up supplier name from the supplier list
                            String supplierName = getSupplierName(supplierId);
                            setText(supplierName);
                        }
                    }
                };
            }
        });
        skuColumn.setCellValueFactory(new PropertyValueFactory<>("sku"));
        barcodeColumn.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        inventoryColumn.setCellValueFactory(new PropertyValueFactory<>("inventoryTracking"));
        baseUnitColumn.setCellValueFactory(new PropertyValueFactory<>("baseUnit"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        costColumn.setCellValueFactory(new PropertyValueFactory<>("cost"));
        initialStockColumn.setCellValueFactory(new PropertyValueFactory<>("initialStock"));
        currentStockColumn.setCellValueFactory(new PropertyValueFactory<>("currentStock"));
        imageColumn.setCellValueFactory(new PropertyValueFactory<>("image")); 
        activeColumn.setCellValueFactory(new PropertyValueFactory<>("isActive"));
    }
    
    private String getCategoryName(int categoryId) {
        for (Category category : categoryCache) {
            if (category.getId() == categoryId) {
                return category.getCategory();
            }
        }
        return String.valueOf(categoryId); // Fallback to ID if category not found
    }
    
    private String getSupplierName(int supplierId) {
        for (Supplier supplier : supplierCache) {
            if (supplier.getId() == supplierId) {
                return supplier.getName();
            }
        }
        return String.valueOf(supplierId); // Fallback to ID if supplier not found
    }

    private void loadProductData() {
        allProducts.clear();
        String sql = "SELECT id, name, description, categoryId, supplierId, sku, barcode, "
                   + "inventoryTracking, baseUnit, price, cost, initialStock, currentStock, "
                   + "image, isActive, createdAt FROM product";

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getInt("categoryId"),
                        rs.getInt("supplierId"),
                        rs.getString("sku"),
                        rs.getString("barcode"),
                        rs.getString("inventoryTracking"),
                        rs.getString("baseUnit"),
                        rs.getBigDecimal("price"),
                        rs.getBigDecimal("cost"),
                        rs.getInt("initialStock"),
                        rs.getInt("currentStock"),
                        rs.getString("image"),
                        rs.getBoolean("isActive"),
                        rs.getTimestamp("createdAt")
                );
                allProducts.add(product);
            }

            applyFilters();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Error loading products: " + e.getMessage());
        }
    }

    @FXML
    private void addProductModal(ActionEvent event) throws IOException {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/modal/AddProductModal.fxml"));
            Parent root = loader.load();

            AddProductController addProductController = loader.getController();
            addProductController.setProductController(this);
            addProductController.setEditMode(false, null);

            Stage stage = new Stage();
            Scene scene = new Scene(root, 900, 750);
            stage.setScene(scene);
            stage.setTitle("Add New Product - tsokolet");
            stage.setResizable(true);
            stage.setMinWidth(800);
            stage.setMinHeight(700);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @FXML
    private void updateProductModal(ActionEvent event) throws IOException {
        Product selectedProduct = tableView.getSelectionModel().getSelectedItem();
        if (selectedProduct == null) {
            AlertUtil.warning("No Product Selected", "Please select a product to update.");
            return;
        }
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/modal/AddProductModal.fxml"));
            Parent root = loader.load();

            AddProductController addProductController = loader.getController();
            addProductController.setProductController(this);
            addProductController.setEditMode(true, selectedProduct);

            Stage stage = new Stage();
            Scene scene = new Scene(root, 900, 750);
            stage.setScene(scene);
            stage.setTitle("Update Product - tsokolet");
            stage.setResizable(true);
            stage.setMinWidth(800);
            stage.setMinHeight(700);
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Unable to open update window.\n" + e.getMessage());
        }
    }
    
    @FXML
    private void deactivateProduct(ActionEvent event) {
        Product selectedProduct = tableView.getSelectionModel().getSelectedItem();
        if (selectedProduct == null) {
            AlertUtil.warning("No Product Selected", "Please select a product.");
            return;
        }
        
        boolean isCurrentlyActive = selectedProduct.getIsActive();
        String action = isCurrentlyActive ? "deactivate" : "activate";
        String actionTitle = isCurrentlyActive ? "Deactivate Product" : "Activate Product";
        String confirmMessage = isCurrentlyActive 
            ? "Are you sure you want to deactivate the product '" + selectedProduct.getName() + "'?\n\n" +
              "Deactivated products will not appear in the POS system but can be reactivated later."
            : "Are you sure you want to activate the product '" + selectedProduct.getName() + "'?\n\n" +
              "Activated products will be available in the POS system.";
        
        // Confirm action
        boolean confirmed = AlertUtil.confirm(actionTitle, confirmMessage);
        
        if (!confirmed) {
            return;
        }
        
        try {
            int newStatus = isCurrentlyActive ? 0 : 1;
            String updateProductSql = "UPDATE product SET isActive = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateProductSql)) {
                ps.setInt(1, newStatus);
                ps.setInt(2, selectedProduct.getId());
                int rowsUpdated = ps.executeUpdate();
                
                if (rowsUpdated > 0) {
                    String successMessage = isCurrentlyActive 
                        ? "Product deactivated successfully!" 
                        : "Product activated successfully!";
                    AlertUtil.info("Success", successMessage);
                    reloadTable();
                    // Clear selection after action
                    tableView.getSelectionModel().clearSelection();
                } else {
                    AlertUtil.error("Error", "Failed to " + action + " product.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Unable to " + action + " product.\n" + e.getMessage());
        }
    }
    
    public void reloadTable() {
        loadProductData();
        // Clear selection after reload to disable buttons
        tableView.getSelectionModel().clearSelection();
    }

    @FXML
    private void openCategoryManager() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/CategoryManagement.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        stage.show();
    }

    @FXML
    private void openSupplierManager() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/SupplierManagement.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        stage.show();
    }

    @FXML
    private void openVariantManager() {
        Product p = tableView.getSelectionModel().getSelectedItem();
        if (p == null) {
            AlertUtil.warning("No Product Selected", "Please select a product first.");
            return;
        }
        openVariantManagerForProduct(p);
    }


    @FXML
    private void openModifierManager() {
        Product p = tableView.getSelectionModel().getSelectedItem();
        if (p == null) {
            AlertUtil.warning("No Product Selected", "Please select a product first.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/ModifierManagement.fxml"));
            Parent root = loader.load();

            ModifierManagementController c = loader.getController();
            c.setProduct(p.getId(), p.getName());

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Unable to open Modifier Manager.\n" + e.getMessage());
        }
    }


    @FXML
    private void openBundleManager() {
        Product p = tableView.getSelectionModel().getSelectedItem();
        if (p == null) {
            AlertUtil.warning("No Product Selected", "Please select a product first.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/BundleManagement.fxml"));
            Parent root = loader.load();

            BundleManagementController c = loader.getController();
            c.setBundleProduct(p.getId(), p.getName());

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Unable to open Bundle Manager.\n" + e.getMessage());
        }
    }

}
