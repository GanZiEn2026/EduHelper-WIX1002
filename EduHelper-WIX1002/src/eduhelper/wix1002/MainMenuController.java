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
<<<<<<< Updated upstream
=======
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
>>>>>>> Stashed changes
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

    private FileManager fileManager = new FileManager();
    private User[] users = new User[100];
    private int userCount = 0;
    private Session[] sessions = new Session[100];
    private int sessionCount = 0;

    private User currentUser;
    private Tutor selectedTutor;
    private Session currentSession;

    public void setLoggedInUser(User user) {
        this.currentUser = user;
<<<<<<< Updated upstream
        displayName(user.name);
=======
        displayName(user.name + " (" + user.userId + ")");
        refreshData();
        updateSidebarForRole();
        openDashboardHome();
>>>>>>> Stashed changes
    }

    // Matches the On Action name for Button 1
    @FXML
    void openDiagnosisTest(ActionEvent event) {
        try {
            userCount = fileManager.loadUsers(users);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("DiagnosisTest.fxml"));
            Parent root = loader.load();

            DiagnosisTestController testController = loader.getController();
            User activeUser = (currentUser != null) ? currentUser : findFirstAvailableStudent();
            testController.initData(activeUser, users, userCount, fileManager);

            contentArea.getChildren().setAll(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    public void openDashboardHome() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("DashboardHome.fxml"));
            Parent root = loader.load();

            DashboardHomeController dashController = loader.getController();
            dashController.initData(this, currentUser, sessionCount);

            contentArea.getChildren().setAll(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @FXML
    void goHome(MouseEvent event) {
        refreshData();
        openDashboardHome();
    }
    @FXML
    void openProfile(ActionEvent event) {
        try {
            userCount = fileManager.loadUsers(users);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("ProfilePage.fxml"));
            Parent root = loader.load();

            ProfilePageController profileController = loader.getController();
            User activeUser = (currentUser != null) ? currentUser : findFirstAvailableStudent();
            profileController.initData(activeUser, users, userCount, fileManager);

            contentArea.getChildren().setAll(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void openTutorNegotiation(ActionEvent event) {
        try {
            // Reload latest users and sessions from files
            userCount = fileManager.loadUsers(users);
            sessionCount = fileManager.loadSessions(sessions, users, userCount);

            FXMLLoader loader;
            Parent root;

            if (currentUser instanceof Tutor) {
                // Tutor logged in -> show incoming student requests
                loader = new FXMLLoader(getClass().getResource("TutorRequestsView.fxml"));
                root = loader.load();

                TutorRequestsController reqController = loader.getController();
                reqController.initData((Tutor) currentUser, fileManager, sessions, sessionCount);

            } else {
                // Student logged in -> show tutor matching & negotiation
                loader = new FXMLLoader(getClass().getResource("TutorNegotiation.fxml"));
                root = loader.load();

                TutorNegotiationController negController = loader.getController();

                Student student = (currentUser instanceof Student)
                        ? (Student) currentUser
                        : findFirstAvailableStudent();

                if (student != null) {
                    negController.initData(student, users, userCount, fileManager, sessions, sessionCount);
                }
            }

            contentArea.getChildren().setAll(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    
    private Student findFirstAvailableStudent() {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                return (Student) users[i];
            }
        }
        // Fallback student if users.txt has no students yet
        Student fallback = new Student("S001", "Test Student", "1234", "0123456789");
        fallback.setSubject("WIX1002");
        fallback.setBudget(50.0);
        return fallback;
    }

    private Tutor findFirstAvailableTutor() {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                return (Tutor) users[i];
            }
        }
        try {
            Tutor dummy = Tutor.createTutor("T001", "DefaultTutor", "1234", "0123456789", 18);
            dummy.setCourseCode("WIX1002");
            dummy.setCourseRate(15.0);
            return dummy;
        } catch (InvalidInputException e) {
            e.printStackTrace();
            return null;
        }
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
