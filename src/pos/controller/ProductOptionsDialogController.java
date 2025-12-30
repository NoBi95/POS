package pos.controller;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import pos.model.DBconnection;
import pos.util.AlertUtil;

public class ProductOptionsDialogController implements Initializable {

    @FXML private Label lblProductName;
    @FXML private TextField txtQuantity;
    @FXML private ComboBox<VariantItem> cmbVariant;
    @FXML private ComboBox<BundleItem> cmbBundle;
    @FXML private VBox modifiersContainer;
    @FXML private VBox modifiersContent;
    @FXML private HBox variantContainer;
    @FXML private HBox bundleContainer;

    private Connection conn;
    private int productId;
    private String productName;
    private String productType;
    private boolean isBundle;
    private BigDecimal basePrice;
    
    private List<ModifierGroup> modifierGroups = new ArrayList<>();
    private ProductOptionsResult result = null;

    public void setProduct(int productId, String productName, String productType, boolean isBundle, BigDecimal basePrice) {
        this.productId = productId;
        this.productName = productName;
        this.productType = productType;
        this.isBundle = isBundle;
        this.basePrice = basePrice;
        
        lblProductName.setText(productName);
        loadData();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
    }

    private void loadData() {
        // Load variants if variable product
        if ("variable".equalsIgnoreCase(productType)) {
            loadVariants();
            variantContainer.setVisible(true);
            variantContainer.setManaged(true);
        }

        // Load bundle items if bundle product
        if (isBundle) {
            loadBundleItems();
            bundleContainer.setVisible(true);
            bundleContainer.setManaged(true);
        }

        // Load modifiers
        loadModifiers();
        if (!modifierGroups.isEmpty()) {
            modifiersContainer.setVisible(true);
            modifiersContainer.setManaged(true);
        }
    }

    private void loadVariants() {
        ObservableList<VariantItem> variants = FXCollections.observableArrayList();
        String sql = "SELECT id, name, price, stock FROM productvariant WHERE productId=? AND isActive=1 ORDER BY name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    variants.add(new VariantItem(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        cmbVariant.setItems(variants);
        if (!variants.isEmpty()) {
            cmbVariant.getSelectionModel().select(0);
        }
    }

    private void loadBundleItems() {
        ObservableList<BundleItem> bundles = FXCollections.observableArrayList();
        // Add "None" option first
        bundles.add(new BundleItem(0, "None", 0));
        
        String sql = "SELECT pb.id, p.name, pb.quantity " +
                     "FROM productbundle pb " +
                     "JOIN product p ON pb.itemProductId = p.id " +
                     "WHERE pb.bundleProductId = ? " +
                     "ORDER BY p.name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bundles.add(new BundleItem(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("quantity")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        cmbBundle.setItems(bundles);
        // Select "None" by default
        cmbBundle.getSelectionModel().select(0);
    }

    private void loadModifiers() {
        modifierGroups.clear();
        modifiersContent.getChildren().clear();

        String sql = "SELECT id, name, type, required FROM productmodifier WHERE productId=? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int modifierId = rs.getInt("id");
                    String name = rs.getString("name");
                    String type = rs.getString("type");
                    boolean required = rs.getBoolean("required");

                    ModifierGroup group = new ModifierGroup(modifierId, name, type, required);
                    List<ModifierOption> options = loadModifierOptions(modifierId);
                    group.options = options;

                    if (!options.isEmpty()) {
                        modifierGroups.add(group);
                        addModifierUI(group);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private List<ModifierOption> loadModifierOptions(int modifierId) {
        List<ModifierOption> opts = new ArrayList<>();
        String sql = "SELECT id, name, price FROM productmodifieroption WHERE modifierId=? ORDER BY id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, modifierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    opts.add(new ModifierOption(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getBigDecimal("price")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return opts;
    }

    private void addModifierUI(ModifierGroup group) {
        Label groupLabel = new Label(group.name + (group.required ? " *" : ""));
        groupLabel.getStyleClass().add("modifier-group-label");
        modifiersContent.getChildren().add(groupLabel);

        VBox optionsBox = new VBox(5);
        if ("single".equalsIgnoreCase(group.type)) {
            ToggleGroup tg = new ToggleGroup();
            
            // Always add "None" option first
            ModifierOption noneOption = new ModifierOption(0, "None", BigDecimal.ZERO);
            noneOption.modifierId = group.modifierId;
            RadioButton noneRb = new RadioButton("None");
            noneRb.setToggleGroup(tg);
            noneRb.setUserData(noneOption);
            noneRb.getStyleClass().add("modifier-option");
            optionsBox.getChildren().add(noneRb);
            // Select "None" by default if not required
            if (!group.required) {
                noneRb.setSelected(true);
            }
            
            for (ModifierOption opt : group.options) {
                opt.modifierId = group.modifierId; // Set modifier ID
                RadioButton rb = new RadioButton(opt.name + " (+₱" + opt.price + ")");
                rb.setToggleGroup(tg);
                rb.setUserData(opt);
                rb.getStyleClass().add("modifier-option");
                optionsBox.getChildren().add(rb);
            }
            group.toggleGroup = tg;
        } else {
            // For multiple type, always add "None" checkbox first
            ModifierOption noneOption = new ModifierOption(0, "None", BigDecimal.ZERO);
            noneOption.modifierId = group.modifierId;
            CheckBox noneCb = new CheckBox("None");
            noneCb.setUserData(noneOption);
            noneCb.getStyleClass().add("modifier-option");
            group.checkBoxes.add(noneCb);
            optionsBox.getChildren().add(noneCb);
            
            for (ModifierOption opt : group.options) {
                opt.modifierId = group.modifierId; // Set modifier ID
                CheckBox cb = new CheckBox(opt.name + " (+₱" + opt.price + ")");
                cb.setUserData(opt);
                cb.getStyleClass().add("modifier-option");
                group.checkBoxes.add(cb); // Store reference
                optionsBox.getChildren().add(cb);
            }
        }
        modifiersContent.getChildren().add(optionsBox);
    }

    @FXML
    private void handleOK() {
        // Validate quantity
        int qty;
        try {
            qty = Integer.parseInt(txtQuantity.getText().trim());
            if (qty <= 0) {
                AlertUtil.warning("Invalid Quantity", "Quantity must be greater than 0.");
                return;
            }
        } catch (NumberFormatException e) {
            AlertUtil.warning("Invalid Quantity", "Please enter a valid number.");
            return;
        }

        // Validate variant if required
        VariantItem variant = cmbVariant.getSelectionModel().getSelectedItem();
        if ("variable".equalsIgnoreCase(productType) && variant == null) {
            AlertUtil.warning("Variant Required", "Please select a variant.");
            return;
        }

        if (variant != null && variant.stock < qty) {
            AlertUtil.warning("Insufficient Stock", "Selected variant has insufficient stock.");
            return;
        }

        // Validate required modifiers
        for (ModifierGroup group : modifierGroups) {
            if (group.required) {
                boolean hasSelection = false;
                if ("single".equalsIgnoreCase(group.type)) {
                    Toggle selected = group.toggleGroup.getSelectedToggle();
                    if (selected != null) {
                        ModifierOption opt = (ModifierOption) selected.getUserData();
                        // Check if it's not the "None" option
                        hasSelection = opt.id != 0 || !"None".equals(opt.name);
                    }
                } else {
                    for (CheckBox cb : group.checkBoxes) {
                        if (cb.isSelected()) {
                            ModifierOption opt = (ModifierOption) cb.getUserData();
                            // Check if it's not the "None" option
                            if (opt.id != 0 || !"None".equals(opt.name)) {
                                hasSelection = true;
                                break;
                            }
                        }
                    }
                }
                if (!hasSelection) {
                    AlertUtil.warning("Required Modifier", "Please select: " + group.name);
                    return;
                }
            }
        }

        // Build result
        result = new ProductOptionsResult();
        result.quantity = qty;
        result.variant = variant;
        BundleItem selectedBundle = cmbBundle.getSelectionModel().getSelectedItem();
        // Only set bundle if not "None"
        result.bundle = (selectedBundle != null && selectedBundle.id != 0) ? selectedBundle : null;
        result.modifiers = collectModifiers();
        result.unitPrice = variant != null ? variant.price : basePrice;

        // Close dialog
        ((Stage) txtQuantity.getScene().getWindow()).close();
    }

    private List<ModifierOption> collectModifiers() {
        List<ModifierOption> selected = new ArrayList<>();
        for (ModifierGroup group : modifierGroups) {
            if ("single".equalsIgnoreCase(group.type)) {
                Toggle selectedToggle = group.toggleGroup.getSelectedToggle();
                if (selectedToggle != null) {
                    ModifierOption opt = (ModifierOption) selectedToggle.getUserData();
                    // Only add if not "None"
                    if (opt.id != 0 || !"None".equals(opt.name)) {
                        selected.add(opt);
                    }
                }
            } else {
                for (CheckBox cb : group.checkBoxes) {
                    if (cb.isSelected() && cb.getUserData() instanceof ModifierOption) {
                        ModifierOption opt = (ModifierOption) cb.getUserData();
                        // Only add if not "None"
                        if (opt.id != 0 || !"None".equals(opt.name)) {
                            selected.add(opt);
                        }
                    }
                }
            }
        }
        return selected;
    }

    @FXML
    private void handleCancel() {
        result = null;
        ((Stage) txtQuantity.getScene().getWindow()).close();
    }

    public ProductOptionsResult getResult() {
        return result;
    }

    // Inner classes
    public static class VariantItem {
        public final int id;
        public final String name;
        public final BigDecimal price;
        public final int stock;

        public VariantItem(int id, String name, BigDecimal price, int stock) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.stock = stock;
        }

        @Override
        public String toString() {
            return name + " (₱" + price + ", Stock: " + stock + ")";
        }
    }

    public static class BundleItem {
        public final int id;
        public final String name;
        public final int quantity;

        public BundleItem(int id, String name, int quantity) {
            this.id = id;
            this.name = name;
            this.quantity = quantity;
        }

        @Override
        public String toString() {
            return name + " (Qty: " + quantity + ")";
        }
    }

    public static class ModifierOption {
        public final int id;
        public int modifierId;
        public final String name;
        public final BigDecimal price;

        public ModifierOption(int id, String name, BigDecimal price) {
            this.id = id;
            this.modifierId = 0; // Will be set by group
            this.name = name;
            this.price = price;
        }
    }

    private static class ModifierGroup {
        final int modifierId;
        final String name;
        final String type;
        final boolean required;
        List<ModifierOption> options;
        ToggleGroup toggleGroup;
        List<CheckBox> checkBoxes = new ArrayList<>(); // Store checkboxes for multiple type

        ModifierGroup(int modifierId, String name, String type, boolean required) {
            this.modifierId = modifierId;
            this.name = name;
            this.type = type;
            this.required = required;
            this.options = new ArrayList<>();
            if ("single".equalsIgnoreCase(type)) {
                this.toggleGroup = new ToggleGroup();
            }
        }
    }

    public static class ProductOptionsResult {
        public int quantity;
        public VariantItem variant;
        public BundleItem bundle;
        public List<ModifierOption> modifiers = new ArrayList<>();
        public BigDecimal unitPrice;
    }
}

