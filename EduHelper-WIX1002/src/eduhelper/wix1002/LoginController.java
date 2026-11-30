/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 *
 * @author Alex Ting
 */
public class LoginController {
    
    @FXML
    private TextField nameTextField;
    
    @FXML
    private TextField passwordTextField;
    
    @FXML
    private ChoiceBox<String> roleChoiceBox;
    
    private String[] roles = {"Student","Tutor"};
    
    private User[] users = new User[100];
       
    
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML
    public void initialize(){
        roleChoiceBox.getItems().addAll(roles);
        roleChoiceBox.setValue("Student");
    }
            
    
    
    //loads txt file and transform it into array for reading
    private void loadUsersFromFile() {
    File file = new File("users.txt");
    if (!file.exists()) return; // No registered users yet

    try (Scanner scanner = new Scanner(file)) {
        int index = 0;
        while (scanner.hasNextLine() && index < users.length) {
            String line = scanner.nextLine();
            String[] parts = line.split(",");
            if (parts.length == 6) {
                String id = parts[0];
                String name = parts[1];
                String pw = parts[2];
                String course = parts[3];
                String subj = parts[4];
                double money = Double.parseDouble(parts[5]);

                users[index] = new Student(id, name, pw, course, subj, money);
                index++;
            }
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}
    //handles login when button is pressed, if info is valid, transitions to next scenes, if not, popup error
    public void login(ActionEvent event) throws IOException{
        loadUsersFromFile();
        String username = nameTextField.getText();
        String password = passwordTextField.getText();
        
        User loggedinUser = null;
        
        for(User u: users){
            if(u != null && u.name.equals(username) && u.password.equals(password)){
            loggedinUser = u;
            break;
            }
        }
            
        if(loggedinUser != null){    
        FXMLLoader loader = new FXMLLoader(getClass().getResource("MainMenu.fxml"));
        root = loader.load();
        
        MainMenuController MainMenuController = loader.getController();
        MainMenuController.displayName(username);
        
        //root = FXMLLoader.load(getClass().getResource("mainmenu.fxml"));
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
        }
        else{
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Login Failed");
            alert.setHeaderText(null);
            alert.setContentText("Invalid Name or Password.");
            alert.showAndWait();
        }
        
        
    }
    @FXML
    //handles registration
    public void register(ActionEvent event){
        String username = nameTextField.getText().trim();
    String password = passwordTextField.getText().trim();

    if (username.isEmpty() || password.isEmpty()) {
        showAlert(Alert.AlertType.WARNING, "Missing Info", "Please enter both Name and Password.");
        return;
    }
    
    String id = "S" + (int)(Math.random() * 900 + 100);
    String course = "Computer Science";
    String subject = "WIX1002";
    double budget = 0.0;
    
    try (BufferedWriter writer = new BufferedWriter(new FileWriter("users.txt", true))) {
        writer.write(id + "," + username + "," + password + "," + course + "," + subject + "," + budget);
        writer.newLine();
        
        showAlert(Alert.AlertType.INFORMATION, "Success", "Account registered for " + username + "!");
        nameTextField.clear();
        passwordTextField.clear();
    } catch (IOException e) {
        showAlert(Alert.AlertType.ERROR, "File Error", "Could not save user to file.");
        e.printStackTrace();
    }        
        
    }
        
    private void showAlert(Alert.AlertType type, String title, String msg) {
    Alert alert = new Alert(type);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(msg);
    alert.showAndWait();
    }
    
    public void switchtoScene1(ActionEvent e) throws IOException{
        root = FXMLLoader.load(getClass().getResource("mainmenu.fxml"));
        stage = (Stage)((Node)e.getSource()).getScene().getWindow();
        scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
        
    }
    
}
