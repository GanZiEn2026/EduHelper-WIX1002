package eduhelper.wix1002;

import javafx.application.*;
import javafx.stage.*;
import javafx.scene.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.image.Image;


/**
 * JavaFX App
 */
public class App extends Application {
    
   

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage){
        Application.setUserAgentStylesheet(
        getClass().getResource("nord-dark.css").toExternalForm()
    );
        try{            
        Parent root = FXMLLoader.load(getClass().getResource("Login.fxml"));
        Scene scene = new Scene(root);
        
        stage.setTitle("EduHelper");
        stage.setScene(scene);
        Image logo = new Image(getClass().getResourceAsStream("logo.jpg"));
        stage.getIcons().add(logo);
        stage.setMaximized(false);
        stage.show();
    } catch (Exception e){
    e.printStackTrace();
    }

    

}
    
}
