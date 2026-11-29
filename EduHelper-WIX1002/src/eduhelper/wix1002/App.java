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
        try{
        Parent root = FXMLLoader.load(getClass().getResource("mainmenu.fxml"));
        Scene scene = new Scene(root,600,600);
        stage.setScene(scene);
        
        stage.setMaximized(true);
        stage.show();
    } catch (Exception e){
    e.printStackTrace();
    }

    

}
    
}
