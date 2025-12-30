package pos.controller;

import java.net.URL;
import java.sql.Connection;
import java.util.ResourceBundle;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import pos.model.*;
import pos.util.AlertUtil;

public class ModifierOptionsController implements Initializable {

    @FXML private Label lblTitle;
    @FXML private TableView<ProductModifierOption> tableView;
    @FXML private TableColumn<ProductModifierOption,Integer> colId;
    @FXML private TableColumn<ProductModifierOption,String> colName;
    @FXML private TableColumn<ProductModifierOption,java.math.BigDecimal> colPrice;

    @FXML private TextField txtName, txtPrice;
    @FXML private Button btnAdd, btnUpdate, btnDelete;

    private Connection conn;
    private int modifierId;

    public void setModifier(int modifierId, String modifierName){
        this.modifierId = modifierId;
        lblTitle.setText("Options - " + modifierName);
        reload();
    }

    @Override public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));

        setupButtonStates();
    }
    
    private void setupButtonStates() {
        // Initially disable update and delete buttons
        btnUpdate.setDisable(true);
        btnDelete.setDisable(true);
        // Add button is enabled when no selection
        btnAdd.setDisable(false);
        
        // Listen to table selection changes
        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            btnUpdate.setDisable(!hasSelection);
            btnDelete.setDisable(!hasSelection);
            // Disable Add button when a row is selected
            btnAdd.setDisable(hasSelection);
            
            if (hasSelection) {
                ProductModifierOption opt = newSelection;
                txtName.setText(opt.getName());
                txtPrice.setText(opt.getPrice() == null ? "0" : opt.getPrice().toString());
            } else {
                clearFields();
            }
        });
    }
    
    private void clearFields() {
        txtName.clear();
        txtPrice.clear();
    }

    private void reload(){
        if(modifierId <= 0) return;
        tableView.setItems(ModifierOptionDAO.getByModifier(conn, modifierId));
    }

    @FXML private void addOption(){
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Option name is required.");
            return;
        }
        
        try {
            ModifierOptionDAO.insert(conn, modifierId, txtName.getText().trim(), parseD(txtPrice.getText()));
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            AlertUtil.info("Success", "Option added successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to add option.\n" + e.getMessage());
        }
    }

    @FXML private void updateOption(){
        ProductModifierOption opt = tableView.getSelectionModel().getSelectedItem();
        if(opt == null) {
            AlertUtil.warning("No Selection", "Please select an option to update.");
            return;
        }
        
        if (txtName.getText().trim().isEmpty()) {
            AlertUtil.warning("Validation", "Option name is required.");
            return;
        }
        
        try {
            ModifierOptionDAO.update(conn, opt.getId(), txtName.getText().trim(), parseD(txtPrice.getText()));
            reload();
            AlertUtil.info("Success", "Option updated successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to update option.\n" + e.getMessage());
        }
    }

    @FXML private void deleteOption(){
        ProductModifierOption opt = tableView.getSelectionModel().getSelectedItem();
        if(opt == null) {
            AlertUtil.warning("No Selection", "Please select an option to delete.");
            return;
        }
        
        boolean confirmed = AlertUtil.confirm("Delete Option", 
            "Are you sure you want to delete the option '" + opt.getName() + "'?");
        
        if (!confirmed) return;
        
        try {
            ModifierOptionDAO.delete(conn, opt.getId());
            clearFields();
            tableView.getSelectionModel().clearSelection();
            reload();
            AlertUtil.info("Success", "Option deleted successfully!");
        } catch (Exception e) {
            e.printStackTrace();
            AlertUtil.error("Error", "Failed to delete option.\n" + e.getMessage());
        }
    }

    private double parseD(String s){ try { return Double.parseDouble(s.trim()); } catch(Exception e){ return 0; } }
}
