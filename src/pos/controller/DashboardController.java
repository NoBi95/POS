package pos.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.AnchorPane;
import pos.model.DBconnection;
import session.UserSession;

public class DashboardController implements Initializable {

    @FXML private Label adminName;
    @FXML private AnchorPane sidebarContainer;
    @FXML private AnchorPane rootPane;
    @FXML private AnchorPane contentArea;
    @FXML private Label roleText;

    // Statistics Labels
    @FXML private Label lblTodaySales;
    @FXML private Label lblTodayTransactions;
    @FXML private Label lblTotalRevenue;
    @FXML private Label lblTotalTransactions;
    @FXML private Label lblTotalProducts;
    @FXML private Label lblActiveProducts;
    @FXML private Label lblLowStock;
    @FXML private Label lblTotalCategories;

    // Tables
    @FXML private TableView<RecentTransaction> tblRecentTransactions;
    @FXML private TableColumn<RecentTransaction, String> colReceiptNo;
    @FXML private TableColumn<RecentTransaction, String> colProductName;
    @FXML private TableColumn<RecentTransaction, Integer> colQuantity;
    @FXML private TableColumn<RecentTransaction, BigDecimal> colTotal;
    @FXML private TableColumn<RecentTransaction, String> colDate;

    private Connection conn;
    private final ObservableList<RecentTransaction> recentTransactions = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        loadSidebar();

        adminName.setText(UserSession.getEmail());
        roleText.setText("(" + UserSession.getRole() + ")");

        setupTables();
        loadDashboardData();
        setupResizeHandling();
    }

    private void setupResizeHandling() {
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                rootPane.prefWidthProperty().bind(newScene.widthProperty());
                rootPane.prefHeightProperty().bind(newScene.heightProperty());
                rootPane.requestLayout();
            }
        });

        if (rootPane.getScene() != null) {
            Scene scene = rootPane.getScene();
            rootPane.prefWidthProperty().bind(scene.widthProperty());
            rootPane.prefHeightProperty().bind(scene.heightProperty());
            rootPane.requestLayout();
        }
    }

    private void loadSidebar() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/sidebar/sidebar.fxml"));
            AnchorPane sidebar = loader.load();

            // Set active button
            pos.sidebar.SBController sidebarController = loader.getController();
            if (sidebarController != null) {
                sidebarController.setActiveButtonByName("dashboard");
            }

            sidebarContainer.getChildren().setAll(sidebar);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ✅ generic: center String columns
    private <T> void centerStringColumn(TableColumn<T, String> column) {
        column.setCellFactory(col -> {
            TableCell<T, String> cell = new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? "" : item);
                }
            };
            cell.setAlignment(Pos.CENTER);
            return cell;
        });

        // header
        column.setStyle("-fx-alignment: CENTER;");
    }

    // ✅ center Integer columns (Qty)
    private <T> void centerIntegerColumn(TableColumn<T, Integer> column) {
        column.setCellFactory(col -> {
            TableCell<T, Integer> cell = new TableCell<>() {
                @Override
                protected void updateItem(Integer item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? "" : String.valueOf(item));
                }
            };
            cell.setAlignment(Pos.CENTER);
            return cell;
        });

        column.setStyle("-fx-alignment: CENTER;");
    }

    // ✅ center BigDecimal money column (Total)
    private <T> void centerMoneyColumn(TableColumn<T, BigDecimal> column) {
        column.setCellFactory(col -> {
            TableCell<T, BigDecimal> cell = new TableCell<>() {
                @Override
                protected void updateItem(BigDecimal item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText("");
                    } else {
                        setText("₱" + String.format("%.2f", item));
                    }
                }
            };
            cell.setAlignment(Pos.CENTER);
            return cell;
        });

        column.setStyle("-fx-alignment: CENTER;");
    }

    private void setupTables() {
        // Value factories
        colReceiptNo.setCellValueFactory(new PropertyValueFactory<>("receiptNo"));
        colProductName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));

        // ✅ remove your left/right styles (DON’T force CENTER_LEFT/CENTER_RIGHT)
        // ✅ apply TRUE center to all columns
        centerStringColumn(colReceiptNo);
        centerStringColumn(colProductName);
        centerIntegerColumn(colQuantity);
        centerMoneyColumn(colTotal);
        centerStringColumn(colDate);

        tblRecentTransactions.setItems(recentTransactions);

        // Optional: make row height consistent
        tblRecentTransactions.setFixedCellSize(44);
    }

    private void loadDashboardData() {
        loadTodaySales();
        loadTotalRevenue();
        loadProductStats();
        loadLowStockCount();
        loadCategoryCount();
        loadRecentTransactions();
    }

    private void loadTodaySales() {
        try {
            LocalDate today = LocalDate.now();
            LocalDateTime startOfDay = LocalDateTime.of(today, LocalTime.MIN);
            LocalDateTime endOfDay = LocalDateTime.of(today, LocalTime.MAX);

            String sql = "SELECT COUNT(DISTINCT receiptNo) as transactionCount, SUM(total) as totalSales " +
                    "FROM sale " +
                    "WHERE createdAt BETWEEN ? AND ? AND receiptNo != ''";

            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setTimestamp(1, Timestamp.valueOf(startOfDay));
            ps.setTimestamp(2, Timestamp.valueOf(endOfDay));

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int transactionCount = rs.getInt("transactionCount");
                BigDecimal totalSales = rs.getBigDecimal("totalSales");
                if (totalSales == null) totalSales = BigDecimal.ZERO;

                lblTodaySales.setText("₱" + String.format("%.2f", totalSales));
                lblTodayTransactions.setText(transactionCount + " transactions");
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
            lblTodaySales.setText("₱0.00");
            lblTodayTransactions.setText("0 transactions");
        }
    }

    private void loadTotalRevenue() {
        try {
            String sql = "SELECT COUNT(DISTINCT receiptNo) as transactionCount, SUM(total) as totalRevenue " +
                    "FROM sale WHERE receiptNo != ''";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int transactionCount = rs.getInt("transactionCount");
                BigDecimal totalRevenue = rs.getBigDecimal("totalRevenue");
                if (totalRevenue == null) totalRevenue = BigDecimal.ZERO;

                lblTotalRevenue.setText("₱" + String.format("%.2f", totalRevenue));
                lblTotalTransactions.setText(transactionCount + " total transactions");
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
            lblTotalRevenue.setText("₱0.00");
            lblTotalTransactions.setText("0 total transactions");
        }
    }

    private void loadProductStats() {
        try {
            String sql = "SELECT COUNT(*) as totalProducts, " +
                    "SUM(CASE WHEN isActive = 1 THEN 1 ELSE 0 END) as activeProducts " +
                    "FROM product";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int totalProducts = rs.getInt("totalProducts");
                int activeProducts = rs.getInt("activeProducts");

                lblTotalProducts.setText(String.valueOf(totalProducts));
                lblActiveProducts.setText(activeProducts + " active");
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
            lblTotalProducts.setText("0");
            lblActiveProducts.setText("0 active");
        }
    }

    private void loadLowStockCount() {
        try {
            String sql = "SELECT COUNT(*) as lowStockCount " +
                    "FROM product " +
                    "WHERE inventoryTracking = 'track_stock' " +
                    "AND currentStock <= reorderLevel " +
                    "AND isActive = 1";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int lowStockCount = rs.getInt("lowStockCount");
                lblLowStock.setText(String.valueOf(lowStockCount));
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
            lblLowStock.setText("0");
        }
    }

    private void loadCategoryCount() {
        try {
            String sql = "SELECT COUNT(*) as categoryCount FROM category";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int categoryCount = rs.getInt("categoryCount");
                lblTotalCategories.setText(String.valueOf(categoryCount));
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
            lblTotalCategories.setText("0");
        }
    }

    private void loadRecentTransactions() {
        recentTransactions.clear();
        try {
            String sql = "SELECT s.receiptNo, p.name as productName, s.quantity, s.total, s.createdAt " +
                    "FROM sale s " +
                    "JOIN product p ON s.productId = p.id " +
                    "WHERE s.receiptNo != '' " +
                    "ORDER BY s.createdAt DESC " +
                    "LIMIT 20";

            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                String receiptNo = rs.getString("receiptNo");
                String productName = rs.getString("productName");
                int quantity = rs.getInt("quantity");
                BigDecimal total = rs.getBigDecimal("total");
                Timestamp createdAt = rs.getTimestamp("createdAt");

                recentTransactions.add(new RecentTransaction(receiptNo, productName, quantity, total, createdAt));
            }
            rs.close();
            ps.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Inner class for table data
    public static class RecentTransaction {
        private final String receiptNo;
        private final String productName;
        private final Integer quantity;
        private final BigDecimal total;
        private final String date;

        public RecentTransaction(String receiptNo, String productName, Integer quantity, BigDecimal total, Timestamp createdAt) {
            this.receiptNo = receiptNo;
            this.productName = productName;
            this.quantity = quantity;
            this.total = total;
            this.date = createdAt.toString().substring(0, 19); // YYYY-MM-DD HH:MM:SS
        }

        public String getReceiptNo() { return receiptNo; }
        public String getProductName() { return productName; }
        public Integer getQuantity() { return quantity; }
        public BigDecimal getTotal() { return total; }
        public String getDate() { return date; }
    }
}
