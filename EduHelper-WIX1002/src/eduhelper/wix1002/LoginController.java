/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

import java.io.File;
import java.io.IOException;
import java.util.Scanner;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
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
    
    private FileManager fileManager = new FileManager();
    private User[] users = new User[100];
    private int userCount = 0;
       
    
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML
    public void initialize(){
        roleChoiceBox.getItems().addAll(roles);
        roleChoiceBox.setValue("Student");
        
        userCount = fileManager.loadUsers(users);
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
                String info = parts[3];
                

                users[index] = new Student(id, name, pw, info);
                index++;
            }
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}
    //handles login when button is pressed, if info is valid, transitions to next scenes, if not, popup error
    public void login(ActionEvent event) throws IOException {
        userCount = fileManager.loadUsers(users);
        String username = nameTextField.getText().trim();
        String password = passwordTextField.getText().trim();
        String selectedRole = roleChoiceBox.getValue();

        User loggedinUser = null;

        for (User u : users) {
            if (u != null && u.name.equals(username) && u.password.equals(password)) {
                boolean isStudentMatch = selectedRole.equals("Student") && (u instanceof Student);
                boolean isTutorMatch = selectedRole.equals("Tutor") && (u instanceof Tutor);

                if (isStudentMatch || isTutorMatch) {
                    loggedinUser = u;
                    break;
                }
            }
        }

        if (loggedinUser != null) {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("MainMenu.fxml"));
            root = loader.load();

            MainMenuController mainMenuController = loader.getController();
            mainMenuController.setLoggedInUser(loggedinUser);

            stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            scene = new Scene(root);
            stage.setScene(scene);
            stage.show();
        } else {
            showAlert(Alert.AlertType.ERROR, "Login Failed", "Invalid Name, Password, or Role selected.");
        }
    }

    @FXML
    //handles registration
    public void register(ActionEvent event){
    String username = nameTextField.getText().trim();
    String password = passwordTextField.getText().trim();
    String selectedRole = roleChoiceBox.getValue();

    if (username.isEmpty() || password.isEmpty()) {
        showAlert(Alert.AlertType.WARNING, "Missing Info", "Please enter both Name and Password.");
        return;
    }
    if (userCount >= users.length) {
            showAlert(Alert.AlertType.ERROR, "Storage Full", "Maximum user limit reached.");
            return;
        }
    
       
    if (selectedRole.equals("Student")) {
            String id = fileManager.generateStudentId(users, userCount);
            Student s = new Student(id, username, password, "No Contact");
            s.setCourseCode("WIX1002");
            s.setSubject("Computer Science");
            s.setTopic("General");
            s.setBudget(0.0);
            s.setTestScores(0, 0);

            users[userCount] = s;
            userCount++;

        } else if (selectedRole.equals("Tutor")) {
            try {
                String id = fileManager.generateTutorId(users, userCount);
                // Default diagnostic score 80 (adjust to match your Tutor.createTutor rules)
                Tutor t = Tutor.createTutor(id, username, password, "No Contact", 15);
                t.setCourseCode("WIX1002");
                t.setCourseRate(10.0);
                t.setRatingData(0.0, 0);

                users[userCount] = t;
                userCount++;
            } catch (InvalidInputException e) {
                showAlert(Alert.AlertType.ERROR, "Registration Error", e.getMessage());
                return;
            }
        }

        // 5. Save the updated array back to users.txt via FileManager
        fileManager.saveUsers(users, userCount);

        showAlert(Alert.AlertType.INFORMATION, "Success", selectedRole + " account registered for " + username + "!");
        nameTextField.clear();
        passwordTextField.clear();
        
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
