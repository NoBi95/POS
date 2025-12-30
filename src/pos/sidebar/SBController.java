/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package pos.sidebar;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import session.UserSession;

public class SBController implements Initializable {

    @FXML
    private AnchorPane sidebar;
    @FXML
    private ImageView profileImage;
    @FXML
    private Label cashierName;
    @FXML
    private Label roleType;
    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnProduct;
    @FXML
    private Button btnReport;
    @FXML
    private Button btnLogout;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cashierName.setText(UserSession.getEmail());
        roleType.setText(UserSession.getRole());
        
        boolean isCashier = UserSession.getRole() != null
            && UserSession.getRole().equalsIgnoreCase("cashier");
        
        if (isCashier) {
            // show ONLY transaction (sales)
            btnDashboard.setVisible(false); btnDashboard.setManaged(false);
            btnProduct.setVisible(false);   btnProduct.setManaged(false);
            btnReport.setVisible(false);    btnReport.setManaged(false);
        } else {
            // Don't set default active button here - let each view set its own active button
            // This prevents conflicts when loading different views
        }
    }

    @FXML
    private void handleLogoutAction(ActionEvent event) throws IOException {
        if(event.getSource() == btnLogout){
            Parent parent = FXMLLoader.load(getClass().getResource("/pos/view/Login.fxml"));
            Stage stage = new Stage();
            stage.setScene(new Scene(parent, 800, 500));
            stage.setResizable(false);
            stage.setTitle("tsokolet - Login");
            stage.show();

            Stage logoutStage = (Stage) btnLogout.getScene().getWindow();
            logoutStage.close();
        }
    }

    @FXML
    private void handleProductAction(ActionEvent event) throws IOException {
        if (event.getSource() == btnProduct) {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/Product.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            
            // Get current window dimensions to maintain size
            double currentWidth = stage.getWidth();
            double currentHeight = stage.getHeight();
            boolean wasMaximized = stage.isMaximized();
            
            Scene scene = new Scene(root, currentWidth > 0 ? currentWidth : 1440, currentHeight > 0 ? currentHeight : 800);
            stage.setScene(scene);
            
            if (wasMaximized) {
                stage.setMaximized(true);
            } else {
                // Ensure minimum size
                stage.setMinWidth(1440);
                stage.setMinHeight(800);
            }
            
            stage.setTitle("tsokolet - Product Management");
            stage.show();
            
            // Force layout recalculation
            root.requestLayout();
            
            // Set active state
            setActiveButton(btnProduct);
        }
    }
    
    @FXML
    private void handleDashboardAction(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/Dashboard.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        
        // Get current window dimensions to maintain size
        double currentWidth = stage.getWidth();
        double currentHeight = stage.getHeight();
        boolean wasMaximized = stage.isMaximized();
        
        Scene scene = new Scene(root, currentWidth > 0 ? currentWidth : 1440, currentHeight > 0 ? currentHeight : 800);
        stage.setScene(scene);
        
        if (wasMaximized) {
            stage.setMaximized(true);
        } else {
            // Ensure minimum size
            stage.setMinWidth(1440);
            stage.setMinHeight(800);
        }
        
        stage.setTitle("tsokolet - Dashboard");
        stage.show();
        
        // Force layout recalculation
        root.requestLayout();
        
        // Set active state
        setActiveButton(btnDashboard);
    }
    
    private void setActiveButton(Button activeButton) {
        // Remove active class from all buttons (with null checks)
        if (btnDashboard != null) {
            btnDashboard.getStyleClass().remove("active");
        }
        if (btnProduct != null) {
            btnProduct.getStyleClass().remove("active");
        }
        if (btnReport != null) {
            btnReport.getStyleClass().remove("active");
        }
        
        // Add active class to the selected button
        if (activeButton != null && !activeButton.getStyleClass().contains("active")) {
            activeButton.getStyleClass().add("active");
        }
    }
    
    // Public method to set active button from external controllers
    public void setActiveButtonByName(String buttonName) {
        if (buttonName == null || buttonName.isEmpty()) {
            return;
        }
        
        switch (buttonName.toLowerCase()) {
            case "dashboard":
                if (btnDashboard != null) {
                    setActiveButton(btnDashboard);
                }
                break;
            case "product":
                if (btnProduct != null) {
                    setActiveButton(btnProduct);
                }
                break;
            case "report":
                if (btnReport != null) {
                    setActiveButton(btnReport);
                }
                break;
            default:
                break;
        }
    }

    @FXML
    private void handleReportAction(ActionEvent event) throws IOException {
        if (event.getSource() == btnReport) {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/pos/view/Report.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            
            // Get current window dimensions to maintain size
            double currentWidth = stage.getWidth();
            double currentHeight = stage.getHeight();
            boolean wasMaximized = stage.isMaximized();
            
            Scene scene = new Scene(root, currentWidth > 0 ? currentWidth : 1440, currentHeight > 0 ? currentHeight : 800);
            stage.setScene(scene);
            
            if (wasMaximized) {
                stage.setMaximized(true);
            } else {
                // Ensure minimum size
                stage.setMinWidth(1440);
                stage.setMinHeight(800);
            }
            
            stage.setTitle("tsokolet - Reports");
            stage.show();
            
            // Force layout recalculation
            root.requestLayout();
            
            // Set active state
            setActiveButton(btnReport);
        }
    }


}
