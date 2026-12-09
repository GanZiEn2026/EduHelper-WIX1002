package eduhelper.wix1002;

import java.io.File;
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
            Parent root = loadFXML("Login.fxml");
            Scene scene = new Scene(root, 1180, 820);

            stage.setTitle("EduHelper | Peer Learning Space");
            stage.setScene(scene);
            stage.setMinWidth(1080);
            stage.setMinHeight(740);
            stage.setWidth(1180);
            stage.setHeight(820);

            try (java.io.InputStream logoStream = getResource("logo.jpg")) {
                if (logoStream != null) {
                    stage.getIcons().add(new Image(logoStream));
                }
            }
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Loads an FXML file. Tries the classpath first (normal when NetBeans
    // has done a full Clean and Build, which copies the .fxml files into
    // build/classes). If it is missing - e.g. after "Run Single File",
    // which compiles only one .java - it falls back to reading straight
    // from the src folder so the app still starts.
    private Parent loadFXML(String fxmlName) throws Exception {
        java.net.URL url = getClass().getResource(fxmlName);
        if (url != null) {
            return FXMLLoader.load(url);
        }
        // Fallback: src folder next to the project.
        File srcFile = new File("src/eduhelper/wix1002/" + fxmlName);
        if (srcFile.exists()) {
            return FXMLLoader.load(srcFile.toURI().toURL());
        }
        // One level up (in case the working directory differs).
        srcFile = new File("EduHelper-WIX1002/src/eduhelper/wix1002/" + fxmlName);
        if (srcFile.exists()) {
            return FXMLLoader.load(srcFile.toURI().toURL());
        }
        throw new IllegalStateException(
            fxmlName + " not found. Do a full Clean and Build in NetBeans (F11), then Run (F6).");
    }

    // Same fallback logic for images and other resources.
    private java.io.InputStream getResource(String name) {
        java.io.InputStream in = getClass().getResourceAsStream("/eduhelper/wix1002/" + name);
        if (in != null) {
            return in;
        }
        try {
            File f = new File("src/eduhelper/wix1002/" + name);
            if (f.exists()) {
                return new java.io.FileInputStream(f);
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
