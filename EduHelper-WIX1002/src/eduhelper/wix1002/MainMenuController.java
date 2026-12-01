/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;


import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

/**
 *
 * @author Alex Ting
 */
public class MainMenuController {
    
    
    
    public void displayName(String username) {
        
        
    }
    @FXML
    private StackPane contentArea;

    // Matches the On Action name for Button 1
    @FXML
    void openDiagnosisTest(ActionEvent event) {
        loadPage("DiagnosisTest.fxml");
    }
    private void loadPage(String fxmlFileName) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlFileName));
            contentArea.getChildren().setAll(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
}
