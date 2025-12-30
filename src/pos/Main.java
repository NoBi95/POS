
package pos;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application{

    public static void main(String[] args) {
        launch(args);   
    }

    @Override
    public void start(Stage stage) throws IOException {
        Parent parent = FXMLLoader.load(Main.class.getResource("/pos/view/Login.fxml"));
        
        Scene scene = new Scene(parent, 800, 500);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setTitle("tsokolet - Login");
        stage.show();
    }
    
}
