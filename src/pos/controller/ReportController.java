package pos.controller;

import java.io.File;
import java.io.PrintWriter;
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
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.FileChooser;
import pos.model.DBconnection;
import pos.util.AlertUtil;

public class ReportController implements Initializable {

    @FXML private AnchorPane sidebarContainer;

    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;

    @FXML private TableView<SaleRow> tableView;
    @FXML private TableColumn<SaleRow, String> colDate;
    @FXML private TableColumn<SaleRow, String> colReceipt;
    @FXML private TableColumn<SaleRow, String> colProduct;
    @FXML private TableColumn<SaleRow, String> colVariant;
    @FXML private TableColumn<SaleRow, String> colCustomer;
    @FXML private TableColumn<SaleRow, Integer> colQty;
    @FXML private TableColumn<SaleRow, BigDecimal> colUnitPrice;
    @FXML private TableColumn<SaleRow, BigDecimal> colTotal;

    @FXML private Label lblTransactions;
    @FXML private Label lblItemsSold;
    @FXML private Label lblTotalSales;

    private Connection conn;
    private final ObservableList<SaleRow> rows = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        loadSidebar();

        // Setup table columns with formatted values
        colDate.setCellValueFactory(data -> {
            String formatted = data.getValue().getFormattedDate();
            return new javafx.beans.property.SimpleStringProperty(formatted);
        });
        colReceipt.setCellValueFactory(data -> data.getValue().receiptNoProperty());
        colProduct.setCellValueFactory(data -> {
            String display = data.getValue().getDisplayProduct();
            return new javafx.beans.property.SimpleStringProperty(display);
        });
        colVariant.setCellValueFactory(data -> data.getValue().variantNameProperty());
        colCustomer.setCellValueFactory(data -> data.getValue().customerNameProperty());
        colQty.setCellValueFactory(data -> data.getValue().quantityProperty().asObject());
        colUnitPrice.setCellValueFactory(data -> data.getValue().unitPriceProperty());
        colTotal.setCellValueFactory(data -> data.getValue().totalProperty());
        
        // Format currency columns
        colUnitPrice.setCellFactory(column -> new javafx.scene.control.TableCell<SaleRow, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("₱%.2f", item.doubleValue()));
                }
            }
        });
        
        colTotal.setCellFactory(column -> new javafx.scene.control.TableCell<SaleRow, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("₱%.2f", item.doubleValue()));
                }
            }
        });
        
        // Set table resize policy
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        tableView.setItems(rows);

        // Automatically load all sales history when Report view is opened
        loadAllSalesHistory();
    }

    private void loadSidebar() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/sidebar/sidebar.fxml"));
            AnchorPane sidebar = loader.load();
            
            // Get the sidebar controller and set Report as active
            pos.sidebar.SBController sidebarController = loader.getController();
            if (sidebarController != null) {
                sidebarController.setActiveButtonByName("report");
            }
            
            sidebarContainer.getChildren().setAll(sidebar);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void generateReport() {
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();

        if (from == null || to == null) {
            AlertUtil.warning("Missing Date", "Please select both From and To dates.");
            return;
        }
        if (to.isBefore(from)) {
            AlertUtil.warning("Invalid Range", "To date must be the same or after From date.");
            return;
        }

        rows.clear();

        LocalDateTime fromDT = LocalDateTime.of(from, LocalTime.MIN);
        LocalDateTime toDT = LocalDateTime.of(to, LocalTime.MAX);

        String sql =
            "SELECT s.id, s.receiptNo, s.createdAt, s.quantity, s.unitPrice, s.total, " +
            "       p.name AS productName, " +
            "       v.name AS variantName, " +
            "       CONCAT(c.firstname, ' ', c.lastname) AS customerName " +
            "FROM sale s " +
            "JOIN product p ON p.id = s.productId " +
            "LEFT JOIN productvariant v ON v.id = s.variantId " +
            "LEFT JOIN customer c ON c.id = s.customerId " +
            "WHERE s.createdAt BETWEEN ? AND ? " +
            "ORDER BY s.createdAt DESC";

        int transactions = 0;
        int itemsSold = 0;
        BigDecimal totalSales = BigDecimal.ZERO;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDT));
            ps.setTimestamp(2, Timestamp.valueOf(toDT));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp createdAt = rs.getTimestamp("createdAt");
                    String receiptNo = rs.getString("receiptNo");
                    String productName = rs.getString("productName");
                    String variantName = rs.getString("variantName");
                    String customerName = rs.getString("customerName");
                    int qty = rs.getInt("quantity");
                    BigDecimal unitPrice = rs.getBigDecimal("unitPrice");
                    BigDecimal total = rs.getBigDecimal("total");

                    rows.add(new SaleRow(createdAt, receiptNo, productName, variantName, 
                                        customerName, qty, unitPrice, total));

                    transactions++;
                    itemsSold += qty;
                    totalSales = totalSales.add(total);
                }
            }

            lblTransactions.setText(String.valueOf(transactions));
            lblItemsSold.setText(String.valueOf(itemsSold));
            lblTotalSales.setText(String.format("₱%.2f", totalSales.doubleValue()));

        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to generate report: " + e.getMessage());
        }
    }

    /**
     * Loads all sales history without date restrictions
     */
    private void loadAllSalesHistory() {
        rows.clear();

        String sql =
            "SELECT s.id, s.receiptNo, s.createdAt, s.quantity, s.unitPrice, s.total, " +
            "       p.name AS productName, " +
            "       v.name AS variantName, " +
            "       CONCAT(c.firstname, ' ', c.lastname) AS customerName " +
            "FROM sale s " +
            "JOIN product p ON p.id = s.productId " +
            "LEFT JOIN productvariant v ON v.id = s.variantId " +
            "LEFT JOIN customer c ON c.id = s.customerId " +
            "ORDER BY s.createdAt DESC";

        int transactions = 0;
        int itemsSold = 0;
        BigDecimal totalSales = BigDecimal.ZERO;

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                Timestamp createdAt = rs.getTimestamp("createdAt");
                String receiptNo = rs.getString("receiptNo");
                String productName = rs.getString("productName");
                String variantName = rs.getString("variantName");
                String customerName = rs.getString("customerName");
                int qty = rs.getInt("quantity");
                BigDecimal unitPrice = rs.getBigDecimal("unitPrice");
                BigDecimal total = rs.getBigDecimal("total");

                rows.add(new SaleRow(createdAt, receiptNo, productName, variantName, 
                                    customerName, qty, unitPrice, total));

                transactions++;
                itemsSold += qty;
                totalSales = totalSales.add(total);
            }

            lblTransactions.setText(String.valueOf(transactions));
            lblItemsSold.setText(String.valueOf(itemsSold));
            lblTotalSales.setText(String.format("₱%.2f", totalSales.doubleValue()));

            // Set date pickers to show the range of all sales
            if (!rows.isEmpty()) {
                // Get the earliest and latest dates from the loaded data
                Timestamp earliest = rows.get(rows.size() - 1).getCreatedAt();
                Timestamp latest = rows.get(0).getCreatedAt();
                
                if (earliest != null && latest != null) {
                    dpFrom.setValue(earliest.toLocalDateTime().toLocalDate());
                    dpTo.setValue(latest.toLocalDateTime().toLocalDate());
                } else {
                    // Fallback: set to a wide range
                    LocalDate today = LocalDate.now();
                    LocalDate allTimeStart = LocalDate.of(2020, 1, 1);
                    dpFrom.setValue(allTimeStart);
                    dpTo.setValue(today);
                }
            } else {
                // No sales found, set to current date
                LocalDate today = LocalDate.now();
                dpFrom.setValue(today);
                dpTo.setValue(today);
            }

        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to load sales history: " + e.getMessage());
        }
    }

    @FXML
    private void showAllSales() {
        // Load all sales history without date restrictions
        loadAllSalesHistory();
    }
    
    @FXML
    private void exportCsv() {
        if (rows.isEmpty()) {
            AlertUtil.warning("Nothing to Export", "Generate a report first.");
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Save Report CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        fc.setInitialFileName("sales_report.csv");

        File file = fc.showSaveDialog(tableView.getScene().getWindow());
        if (file == null) return;

        try (PrintWriter out = new PrintWriter(file)) {
            out.println("Date/Time,Receipt #,Product,Variant,Customer,Quantity,Unit Price,Total");
            for (SaleRow r : rows) {
                out.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%d,%.2f,%.2f%n",
                        r.getFormattedDate(),
                        r.getReceiptNo().replace("\"", "\"\""),
                        r.getProductName().replace("\"", "\"\""),
                        r.getVariantName().replace("\"", "\"\""),
                        r.getCustomerName().replace("\"", "\"\""),
                        r.getQuantity(),
                        r.getUnitPrice().doubleValue(),
                        r.getTotal().doubleValue());
            }
            out.println();
            out.println("Transactions," + lblTransactions.getText());
            out.println("Items Sold," + lblItemsSold.getText());
            out.println("Total Sales," + lblTotalSales.getText().replace("₱", ""));

            AlertUtil.info("Exported", "CSV saved successfully.");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Export Failed", e.getMessage());
        }
    }
}
