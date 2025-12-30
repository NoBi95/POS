package pos.controller;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.*;

public class SaleRow {
    private final ObjectProperty<Timestamp> createdAt = new SimpleObjectProperty<>();
    private final StringProperty receiptNo = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty variantName = new SimpleStringProperty();
    private final StringProperty customerName = new SimpleStringProperty();
    private final IntegerProperty quantity = new SimpleIntegerProperty();
    private final ObjectProperty<BigDecimal> unitPrice = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> total = new SimpleObjectProperty();

    public SaleRow(Timestamp createdAt, String receiptNo, String productName, String variantName, 
                   String customerName, int quantity, BigDecimal unitPrice, BigDecimal total) {
        this.createdAt.set(createdAt);
        this.receiptNo.set(receiptNo != null ? receiptNo : "");
        this.productName.set(productName);
        this.variantName.set(variantName != null ? variantName : "");
        this.customerName.set(customerName != null ? customerName : "Walk-in");
        this.quantity.set(quantity);
        this.unitPrice.set(unitPrice != null ? unitPrice : BigDecimal.ZERO);
        this.total.set(total);
    }

    public Timestamp getCreatedAt() { return createdAt.get(); }
    public String getReceiptNo() { return receiptNo.get(); }
    public String getProductName() { return productName.get(); }
    public String getVariantName() { return variantName.get(); }
    public String getCustomerName() { return customerName.get(); }
    public int getQuantity() { return quantity.get(); }
    public BigDecimal getUnitPrice() { return unitPrice.get(); }
    public BigDecimal getTotal() { return total.get(); }
    
    public String getFormattedDate() {
        if (createdAt.get() == null) return "";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return createdAt.get().toLocalDateTime().format(formatter);
    }
    
    public String getDisplayProduct() {
        String product = productName.get();
        String variant = variantName.get();
        if (variant != null && !variant.isEmpty()) {
            return product + " (" + variant + ")";
        }
        return product;
    }

    public ObjectProperty<Timestamp> createdAtProperty() { return createdAt; }
    public StringProperty receiptNoProperty() { return receiptNo; }
    public StringProperty productNameProperty() { return productName; }
    public StringProperty variantNameProperty() { return variantName; }
    public StringProperty customerNameProperty() { return customerName; }
    public IntegerProperty quantityProperty() { return quantity; }
    public ObjectProperty<BigDecimal> unitPriceProperty() { return unitPrice; }
    public ObjectProperty<BigDecimal> totalProperty() { return total; }
}
