package eduhelper.wix1002;

import javafx.application.*;
import javafx.stage.*;
import javafx.scene.*;
import javafx.fxml.FXMLLoader;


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
        stage.setScene(scene);
        
        stage.setMaximized(false);
        stage.setMinWidth(1000);
        stage.setMinHeight(640);        
        stage.centerOnScreen();
        stage.show();
        
        
    } catch (Exception e){
    e.printStackTrace();
    }

    

}
    
}
