package eduhelper.wix1002;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/** Starts EduHelper with the JavaFX student interface. */
public class App extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("Login.fxml"));
            Scene scene = new Scene(root, 1120, 780);

            stage.setTitle("EduHelper | Peer Learning Space");
            stage.setScene(scene);
            stage.setMinWidth(980);
            stage.setMinHeight(700);
            stage.setWidth(1120);
            stage.setHeight(780);

            try (java.io.InputStream logoStream = getClass().getResourceAsStream("logo.jpg")) {
                if (logoStream != null) {
                    stage.getIcons().add(new Image(logoStream));
                }
            }
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
