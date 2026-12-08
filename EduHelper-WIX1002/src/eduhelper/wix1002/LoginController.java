/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.layout.GridPane;

/**
 * Login + Registration.
 * Student: account created immediately (course is chosen on the test page).
 * Tutor:   account created immediately as PENDING (score 0) - it only unlocks
 *          after passing the 20-question diagnostic (16+).
 * Login:   the role chosen in the ChoiceBox must match the account type,
 *          so a student cannot login on the tutor side by mistake.
 * @author Alex Ting
 */
public class LoginController {

    @FXML
    private TextField nameTextField;

    @FXML
    private PasswordField passwordTextField;

    @FXML
    private TextField contactTextField;

    @FXML
    private Label errorLabel;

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

    //handles login when button is pressed, if info is valid, transitions to next scenes, if not, popup error
    public void login(ActionEvent event) throws IOException {
        userCount = fileManager.loadUsers(users);
        String username = nameTextField.getText().trim();
        String password = passwordTextField.getText().trim();
        String selectedRole = roleChoiceBox.getValue();

        User loggedinUser = null;

        for (User u : users) {
            if (u != null && u.name.equalsIgnoreCase(username) && u.password.equals(password)) {
                // The role in the ChoiceBox must match the account type.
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
            stage.getScene().setRoot(root);
        } else {
            // Inline message (faster than building a modal Alert dialog).
            showMessage("Invalid Name, Password, or Role selected.", false);
        }
    }

    @FXML
    //handles registration: students instantly, tutors as pending accounts
    public void register(ActionEvent event){
    errorLabel.setText("");
    String username = nameTextField.getText().trim();
    String password = passwordTextField.getText().trim();
    String contact = contactTextField.getText().trim();
    String selectedRole = roleChoiceBox.getValue();

    // All checks use the fast inline label - no slow popups.
    if (username.isEmpty() || password.isEmpty()) {
        showMessage("Please enter both Name and Password.", false);
        return;
    }
    if (contact.isEmpty()) {
        showMessage("Please enter a contact number (shared after matching).", false);
        return;
    }
    if (userCount >= users.length) {
        showMessage("Maximum user limit reached.", false);
        return;
    }
    // the name is also the login, so two accounts cannot share it
    for (int i = 0; i < userCount; i++) {
        if (users[i].name.equalsIgnoreCase(username)) {
            showMessage("That name is already registered. Please login instead.", false);
            return;
        }
    }


    if (selectedRole.equals("Student")) {
            String id = fileManager.generateStudentId(users, userCount);
            Student s = new Student(id, username, password, contact);
            s.setCourseCode("");       // course is chosen on the test page
            s.setSubject("");
            s.setTopic("");
            s.setBudget(0.0);
            s.setTestScores(0, 0);

            users[userCount] = s;
            userCount++;
            fileManager.saveUsers(users, userCount);

            showMessage("Student registered! Your ID is " + id
               + ". Go to 'Test' to choose your course and take Test 1.", true);

        } else if (selectedRole.equals("Tutor")) {
            // Tutor account is created RIGHT AWAY, but it is "pending
            // verification" (score 0): Match & Negotiate and Reviews are
            // locked until they pass the 20-question diagnostic (16/20).
            try {
                String id = fileManager.generateTutorId(users, userCount);
                Tutor t = Tutor.createPendingTutor(id, username, password, contact);
                users[userCount] = t;
                userCount++;
                fileManager.saveUsers(users, userCount);

                showMessage("Tutor registered! Your ID is " + id
                    + ". Now take the 20-question test (16/20 to verify) and login.", true);
            } catch (InvalidInputException e) {
                showMessage(e.getMessage(), false);
                return;
            }
        }
        // end of role branches

        nameTextField.clear();
        passwordTextField.clear();
        contactTextField.clear();

    }

    // Shows a message on the login page itself - no popup needed.
    // Green = success, red = error. This avoids the slow Alert dialog
    // rendering on the JavaFX thread.
    private void showMessage(String msg, boolean ok) {
        errorLabel.getStyleClass().removeAll("message-ok", "message-error");
        errorLabel.getStyleClass().add(ok ? "message-ok" : "message-error");
        errorLabel.setText(msg);
    }

    public void switchtoScene1(ActionEvent e) throws IOException{
        root = FXMLLoader.load(getClass().getResource("MainMenu.fxml"));
        stage = (Stage)((Node)e.getSource()).getScene().getWindow();
        scene = new Scene(root);
        stage.setScene(scene);
        stage.show();

    }
    
    @FXML
    public void forgotPassword(ActionEvent event) {
        userCount = fileManager.loadUsers(users);
        String selectedRole = roleChoiceBox.getValue();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Verify your account details (" + selectedRole + ")");

        ButtonType resetButtonType = new ButtonType("Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 20));

        TextField verifyNameField = new TextField(nameTextField.getText().trim());
        verifyNameField.setPromptText("Registered name");

        TextField verifyContactField = new TextField(contactTextField.getText().trim());
        verifyContactField.setPromptText("Registered contact number");

        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Enter new password");

        PasswordField confirmPassField = new PasswordField();
        confirmPassField.setPromptText("Confirm new password");

        grid.add(new Label("Name:"), 0, 0);
        grid.add(verifyNameField, 1, 0);
        grid.add(new Label("Contact No:"), 0, 1);
        grid.add(verifyContactField, 1, 1);
        grid.add(new Label("New Password:"), 0, 2);
        grid.add(newPassField, 1, 2);
        grid.add(new Label("Confirm Password:"), 0, 3);
        grid.add(confirmPassField, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != resetButtonType) {
            return;
        }

        String inputName = verifyNameField.getText().trim();
        String inputContact = verifyContactField.getText().trim();
        String newPass = newPassField.getText().trim();
        String confirmPass = confirmPassField.getText().trim();

        if (inputName.isEmpty() || inputContact.isEmpty() || newPass.isEmpty()) {
            showMessage("Reset failed: all fields are required.", false);
            return;
        }
        if (!newPass.equals(confirmPass)) {
            showMessage("Reset failed: passwords do not match.", false);
            return;
        }

        User matchedUser = null;
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u != null
                    && u.name.equalsIgnoreCase(inputName)
                    && u.contact.equals(inputContact)) {
                boolean isStudentMatch = selectedRole.equals("Student") && (u instanceof Student);
                boolean isTutorMatch = selectedRole.equals("Tutor") && (u instanceof Tutor);
                if (isStudentMatch || isTutorMatch) {
                    matchedUser = u;
                    break;
                }
            }
        }

        if (matchedUser == null) {
            showMessage("No matching " + selectedRole + " account found for that name and contact.", false);
            return;
        }

        matchedUser.password = newPass;
        fileManager.saveUsers(users, userCount);

        nameTextField.setText(matchedUser.name);
        passwordTextField.clear();
        contactTextField.clear();
        showMessage("Password updated for " + matchedUser.name + " (" + matchedUser.userId + "). Please login.", true);
    }

}
