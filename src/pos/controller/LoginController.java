
package pos.controller;

import pos.model.DBconnection;
import pos.util.AlertUtil;
import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import session.UserSession;

public class LoginController implements Initializable {

    @FXML
    private AnchorPane loginBody;
    @FXML
    private PasswordField textPassword;
    @FXML
    private Button loginButton;

    private Connection conn;
    @FXML
    private Hyperlink signupLink;
    @FXML
    private TextField textEmail;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        conn = DBconnection.getConnection();
    }

    @FXML
    private void handleLoginButton(ActionEvent event) throws IOException {
        
        if (event.getSource() == loginButton) {
            String email = textEmail.getText().trim();
            String password = textPassword.getText().trim();

            if (email.isEmpty() || password.isEmpty()) {
                AlertUtil.warning("Login Error", "Please fill in all fields!");
                return;
            }

            try {
                if (conn == null || conn.isClosed()) {
                    conn = DBconnection.getConnection();
                }

                String sql = "SELECT * FROM user WHERE email = ? AND password = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, email);
                ps.setString(2, password);
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    String role = rs.getString("role");
                    UserSession.setUser(email, role);
                    checkRole(role, email);
                } else {
                    AlertUtil.error("Login Failed", "Invalid email or password. Please try again.");
                }
                rs.close();
                ps.close();

            } catch (Exception e) {
                AlertUtil.error("Database Error", "An error occurred while connecting to the database: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleSignupLink(ActionEvent event) throws IOException {
        if(event.getSource() == signupLink){
            
            Stage loginStage = (Stage) loginButton.getScene().getWindow();
            loginStage.close();
                    
            Parent parent = FXMLLoader.load(getClass().getResource("/pos/view/Register.fxml"));
            Stage stage = new Stage();
            stage.setScene(new Scene(parent, 800, 500));
            stage.setResizable(false);
            stage.setTitle("tsokolet - Register");
            stage.show();
        }
    }
    
    private void checkRole(String role, String email)throws IOException{
        
        Parent root;
        FXMLLoader loader;
        Stage stage = new Stage();
        
        if(role.equalsIgnoreCase("admin")){
            loader = new FXMLLoader(getClass().getResource("/pos/view/Dashboard.fxml"));
            root = loader.load();
            stage.setTitle("tsokolet - Dashboard");
        }else{
            loader = new FXMLLoader(getClass().getResource("/pos/view/pos.fxml"));
            root = loader.load();
            stage.setTitle("tsokolet - Cashier");
        }
        
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.setMinWidth(1440);
        stage.setMinHeight(800);
        stage.show();

        closeWindow();
    }
    
    private void switchScene(String fxmlPath) throws IOException {
        Stage currentStage = (Stage) loginButton.getScene().getWindow();
        currentStage.close();

        Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.show();
    }
    
    private void closeWindow(){
        Stage loginStage = (Stage) loginButton.getScene().getWindow();
        loginStage.close();
    }
}
