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
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Main menu hub. Holds the shared data (users, sessions, FileManager)
 * and loads every page into contentArea.
 * Role-based unlocking:
 *   Student: Test 1 (5Q) must be done before Match & Negotiate unlocks.
 *   Tutor:   the 20-question diagnostic (Tutor.passMark or more) must be passed
 *            before Match & Negotiate unlocks.
 *
 * IMPORTANT RULE: this class never saves users or sessions on its own.
 * Each page saves its own changes straight away. Saving the main menu's copy of the
 * arrays (which can be older than the files) would overwrite newer data.
 * @author Alex Ting
 */
public class MainMenuController {

    @FXML
    private StackPane contentArea;

    @FXML
    private Label userLabel;

    @FXML
    private Label unlockHintLabel;

    @FXML
    private Label homeBuddyMessage;

    @FXML
    private Button logoutButton;

    @FXML
    private Button tutorButton;

    private FileManager fileManager = new FileManager();
    User[] users = new User[100];
    int userCount = 0;
    private Session[] sessions = new Session[100];
    private int sessionCount = 0;

    private User currentUser;

    public void displayName(String username) {
        if (userLabel != null) {
            userLabel.setText("Logged in: " + username);
        }
    }

    // Called by the login page right after a successful login.
    public void setLoggedInUser(User user) {
        this.currentUser = user;
        refreshData();
        syncCurrentUser();   // point currentUser at the fresh object inside users[]
        displayName(currentUser.name + " (" + currentUser.userId + ")");
        updateSidebarForRole();
    }

    // Reloads the txt files into the shared arrays.
    private void refreshData() {
        userCount = fileManager.loadUsers(users);
        sessionCount = fileManager.loadSessions(sessions, users, userCount);
    }

    // Keeps the same object fresh after a test changed it (e.g. tutor tier).
    public void reloadCurrentUser() {
        if (currentUser == null) {
            return;
        }
        refreshData();
        syncCurrentUser();
        updateSidebarForRole();
    }

    // After every loadUsers() the array holds FRESH object copies, but currentUser
    // would still point to the OLD object, so changes would be saved from a copy that
    // is not in the array. This re-points currentUser at the fresh copy inside the array.
    private void syncCurrentUser() {
        if (currentUser == null) {
            return;
        }
        for (int i = 0; i < userCount; i++) {
            // Match by userId and role only - a tutor's subclass may change
            // (e.g. StandardTutor -> GoldTutor after the test).
            boolean sameId = users[i].userId.equals(currentUser.userId);
            boolean sameRole = (users[i] instanceof Tutor) == (currentUser instanceof Tutor);
            if (sameId && sameRole) {
                currentUser = users[i];
                return;
            }
        }
    }

    // Shows a hint explaining what is still missing for this role.
    private void updateSidebarForRole() {
        if (unlockHintLabel != null) {
            if (currentUser instanceof Student) {
                Student s = (Student) currentUser;
                if (s.isTest1Done()) {
                    unlockHintLabel.setText("Negotiation unlocked (Test 1 done: "
                            + s.test1score + "/5).");
                } else {
                    unlockHintLabel.setText("Tip: take Test 1 (5 questions) in Test & Diagnostic first - "
                            + "tutors can only match with students who completed it.");
                }
            } else if (currentUser instanceof Tutor) {
                Tutor t = (Tutor) currentUser;
                if (t.diagnosticScore >= Tutor.passMark) {
                    unlockHintLabel.setText("Verified tutor (" + t.diagnosticScore
                            + "/20). Negotiation and Reviews unlocked.\n"
                            + "Retake the test anytime to upgrade to Gold Tutor.");
                } else {
                    unlockHintLabel.setText("Pending verification: pass the diagnostic\n("
                            + Tutor.passMark + "/20) in Test / Diagnostic to unlock\n"
                            + "Match & Negotiate and Reviews.");
                }
            } else {
                unlockHintLabel.setText("Unknown user role.");
            }
        }
        // The button is clickable for EVERYONE - the popup handles the "not ready yet" case.
        if (tutorButton != null) {
            tutorButton.setDisable(false);
        }
    }

    // True when a tutor has passed the diagnostic. Other roles return true here
    // (students are checked separately).
    private boolean tutorVerified() {
        if (currentUser instanceof Tutor) {
            return ((Tutor) currentUser).diagnosticScore >= Tutor.passMark;
        }
        return true;
    }

    // ---------- PAGE LOADING ----------

    // A quick nudge on the home screen, based on the user's saved progress.
    @FXML
    void askEduBuddy(ActionEvent event) {
        if (homeBuddyMessage == null) {
            return;
        }

        if (currentUser instanceof Student) {
            Student student = (Student) currentUser;
            if (!student.isTest1Done()) {
                homeBuddyMessage.setText("Start with the 5-question pre-test. It gives you a baseline and unlocks tutor matching.");
            } else if (student.test2score > 0) {
                homeBuddyMessage.setText("Nice work! Check Transaction History for your learning-progress advice and review your completed sessions.");
            } else if (student.budget <= 0) {
                homeBuddyMessage.setText("Set your hourly budget in My Profile first. Then we can look for a tutor who fits it.");
            } else {
                homeBuddyMessage.setText("Your next step is a peer-tutoring session. Open Find / Manage Tutor, then complete the post-test after your lesson.");
            }
        } else if (currentUser instanceof Tutor) {
            Tutor tutor = (Tutor) currentUser;
            if (tutor.diagnosticScore < Tutor.passMark) {
                homeBuddyMessage.setText("Complete the 20-question tutor assessment. A score of "
                        + Tutor.passMark + "/20 verifies your tutor account.");
            } else {
                homeBuddyMessage.setText("You're verified. Open Find / Manage Tutor to review student requests and prepare practice activities.");
            }
        } else {
            homeBuddyMessage.setText("Choose a section from the left to get started.");
        }
    }

    @FXML
    void openDiagnosisTest(ActionEvent event) {
        try {
            userCount = fileManager.loadUsers(users);
            syncCurrentUser();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("DiagnosisTest.fxml"));
            Parent root = loader.load();

            DiagnosisTestController testController = loader.getController();
            testController.initData(currentUser, users, userCount, fileManager, this);

            contentArea.getChildren().setAll(root);
        } catch (Exception e) {
            showPageError(e);
        }
    }

    @FXML
    void openProfile(ActionEvent event) {
        try {
            userCount = fileManager.loadUsers(users);
            syncCurrentUser();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("ProfilePage.fxml"));
            Parent root = loader.load();

            ProfilePageController profileController = loader.getController();
            profileController.initData(currentUser, users, userCount, fileManager);

            contentArea.getChildren().setAll(root);
        } catch (Exception e) {
            showPageError(e);
        }
    }

    @FXML
    void openTutorNegotiation(ActionEvent event) {
        try {
            // Sync FIRST, then check, so the guard always sees the newest data from the files.
            refreshData();
            syncCurrentUser();

            if (currentUser instanceof Student) {
                Student s = (Student) currentUser;
                if (!s.isTest1Done()) {
                    showAlert("Not so fast, challenger!",
                            "EduBuddy says ( ^_^ )/: you haven't taken Test 1 yet!\n\n"
                            + "Go to 'Test & Diagnostic' and complete the 5-question\n"
                            + "Pre-Test first. It records your starting level, generates\n"
                            + "your AI weakness report, and lets tutors match with you.\n\n"
                            + "It only takes a few minutes - then Find a Tutor opens!");
                    return;
                }
            }
            if (currentUser instanceof Tutor && !tutorVerified()) {
                showAlert("Almost there! ( ^_^ )/",
                        "EduBuddy says: your tutor account is created but NOT verified yet.\n\n"
                        + "How to verify (takes ~10 minutes):\n"
                        + "  1. Go to 'Test & Diagnostic' on the left\n"
                        + "  2. Choose your course and start the 20-question test\n"
                        + "     (30s per BASIC question, 45s per HARD question)\n"
                        + "  3. Score " + Tutor.passMark + "+ correct to become a Standard Tutor (max RM10/hr)\n"
                        + "     or 18+ to become a Gold Tutor (max RM15/hr)\n\n"
                        + "Once verified, student offers appear in 'Find a Tutor / Requests'\n"
                        + "and you can retake the test anytime to upgrade to Gold!");
                return;
            }

            FXMLLoader loader;
            Parent root;

            if (currentUser instanceof Tutor) {
                // Tutor logged in -> show incoming student requests & offers
                loader = new FXMLLoader(getClass().getResource("TutorRequestsView.fxml"));
                root = loader.load();

                TutorRequestsController reqController = loader.getController();
                reqController.initData((Tutor) currentUser, users, userCount,
                        fileManager, sessions, sessionCount);
                contentArea.getChildren().setAll(root);

            } else if (currentUser instanceof Student) {
                // Student logged in -> show tutor matching & negotiation
                loader = new FXMLLoader(getClass().getResource("TutorNegotiation.fxml"));
                root = loader.load();

                TutorNegotiationController negController = loader.getController();
                negController.initData((Student) currentUser, users, userCount,
                        fileManager, sessions, sessionCount);
                contentArea.getChildren().setAll(root);

            } else {
                showAlert("No User", "Please login first.");
            }
        } catch (Exception e) {
            showPageError(e);
        }
    }

    @FXML
    void openReviewPage(ActionEvent event) {
        try {
            // Sync first so the verification check sees fresh data.
            refreshData();
            syncCurrentUser();

            // Unverified tutors get a reminder - they have no sessions to review yet.
            if (currentUser instanceof Tutor && !tutorVerified()) {
                showAlert("Almost there! ( ^_^ )/",
                        "EduBuddy says: Reviews unlock after verification.\n\n"
                        + "Go to 'Test & Diagnostic' and take the 20-question test\n"
                        + "(" + Tutor.passMark + "+ = Standard Tutor, 18+ = Gold Tutor).\n"
                        + "After that, student offers and their reviews appear here.");
                return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("ReviewPage.fxml"));
            Parent root = loader.load();

            ReviewPageController controller = loader.getController();
            controller.initData(currentUser, users, userCount, fileManager,
                    sessions, sessionCount, this);
            contentArea.getChildren().setAll(root);
        } catch (Exception e) {
            showPageError(e);
        }
    }

    @FXML
    void exportReport(ActionEvent event) {
        try {
            refreshData();
            syncCurrentUser();   // keep currentUser pointing into the fresh array

            FXMLLoader loader = new FXMLLoader(getClass().getResource("ReportPage.fxml"));
            Parent root = loader.load();

            ReportPageController controller = loader.getController();
            controller.initData(currentUser, users, userCount, fileManager,
                    sessions, sessionCount, this);
            contentArea.getChildren().setAll(root);
        } catch (Exception e) {
            showPageError(e);
        }
    }

    // LOGOUT - available for BOTH roles.
    // Nothing is saved here: every page already saves its own changes, and this class's
    // copy of the arrays can be older than the files (saving it would delete new sessions).
    @FXML
    void logout(ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("Login.fxml"));
            contentArea.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Cannot log out", e.toString());
        }
    }

    // ---------- CALLBACKS from the test page ----------

    // Called after a student finishes a test or a tutor finishes the
    // diagnostic, so the sidebar unlocking is refreshed.
    public void onTestFinished() {
        reloadCurrentUser();
    }

    // ---------- HELPERS ----------

    public User getLoggedInUser() {
        return currentUser;
    }

    // Shows the real reason a page failed to open, instead of failing silently.
    private void showPageError(Exception e) {
        e.printStackTrace();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Cannot open page");
        alert.setHeaderText(null);
        alert.setContentText(e.toString());
        alert.showAndWait();
    }

    // Package-visible so the other pages can reuse it.
    void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}