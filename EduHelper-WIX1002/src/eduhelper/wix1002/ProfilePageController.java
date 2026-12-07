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
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controller for ProfilePage.fxml (students and tutors).
 * Everyone: name, contact number, password, log out
 * Student:  maximum budget = the highest hourly fee the student accepts from a tutor
 * Tutor:    hourly rate (checked against the Gold/Standard maximum)
 * Course code, subject and topic are NOT edited here (they belong to the diagnostic test).
 */
public class ProfilePageController {

    // Change this if your login page file has a different name
    private static final String LOGIN_FXML = "Login.fxml";

    @FXML private Label initialsLabel, nameLabel, roleBadge, idLabel;
    @FXML private Label stat1Value, stat1Caption, stat2Value, stat2Caption;
    @FXML private Label budgetLabel, budgetHint, rateLabel, rateHint;
    @FXML private Label detailsMessageLabel, passwordMessageLabel;
    @FXML private TextField nameField, contactField, budgetField, rateField;
    @FXML private Node budgetBox, rateBox;     // the VBoxes that hold each field and its hint
    @FXML private PasswordField currentPasswordField, newPasswordField, confirmPasswordField;

    private User user;               // the logged-in user (the object inside users[])
    private User[] users;
    private int userCount;
    private FileManager fileManager;

    /** Called by MainMenuController right after loading ProfilePage.fxml. */
    public void initData(User loggedIn, User[] users, int userCount, FileManager fileManager) {
        this.users = users;
        this.userCount = userCount;
        this.fileManager = fileManager;

        // Always edit the object that is INSIDE users[], because saveUsers() writes the array
        this.user = loggedIn;
        for (int i = 0; i < userCount; i++) {
            if (users[i].userId.equals(loggedIn.userId)) {
                this.user = users[i];
            }
        }
        loadProfile();
    }

    /** Fills every control from the current user. */
    private void loadProfile() {
        nameField.setText(user.name);
        contactField.setText(user.contact);
        nameLabel.setText(user.name);
        idLabel.setText("ID: " + user.userId);
        initialsLabel.setText(initialsOf(user.name));

        boolean isStudent = user instanceof Student;
        boolean isTutor = user instanceof Tutor;
        setShown(isStudent, budgetLabel, budgetBox);
        setShown(isTutor, rateLabel, rateBox);

        if (isStudent) {
            Student s = (Student) user;
            roleBadge.setText("Student");
            budgetField.setText(String.valueOf(s.budget));
            budgetHint.setText("The highest hourly fee you will accept from a tutor");
            stat1Value.setText(s.test1score + "/5");
            stat1Caption.setText("Pre-test");
            stat2Value.setText(s.test2score + "/5");
            stat2Caption.setText("Post-test");
        } else if (isTutor) {
            Tutor t = (Tutor) user;
            roleBadge.setText(t instanceof GoldTutor ? "Gold tutor" : "Standard tutor");
            rateField.setText(String.valueOf(t.hourlyRate));
            rateHint.setText("Maximum RM" + t.getMaxAllowedRate() + "/hr for your tier");
            stat1Value.setText(String.format("%.1f/5", t.getAverageRating()));
            stat1Caption.setText("Average rating (" + t.ratingCount + " reviews)");
            stat2Value.setText(t.diagnosticScore + "/20");
            stat2Caption.setText("Diagnostic score");
        }
    }

    /**
     * Save name, contact and budget (student) or hourly rate (tutor).
     * Each field is only checked if the user actually changed it, so an old value
     * that does not meet today's rules can never block saving the other fields.
     * Everything is checked first; the user is changed only if all checks pass.
     */
    @FXML
    private void onSaveProfile() {
        try {
            String newName = nameField.getText().trim();
            // spaces and dashes are allowed when typing (012-345 6789) but only digits are saved
            String newContact = contactField.getText().trim().replace(" ", "").replace("-", "");

            if (newName.isEmpty()) {
                throw new InvalidInputException("Name cannot be empty.");
            }
            if (!newName.equals(user.name)) {
                checkNoSeparator(newName, "Name");
                // Login uses the name, so two users must never share one
                if (nameTakenByAnotherUser(newName)) {
                    throw new InvalidInputException("That name is already used by another account.");
                }
            }
            if (!newContact.equalsIgnoreCase("NoContact") && !newContact.matches("\\+?\\d{9,13}")) {
                throw new InvalidInputException("Contact number must be 9 to 13 digits, e.g. 0123456789.");
            }

            // ----- role specific checks (nothing is changed yet) -----
            double newBudget = 0;
            boolean budgetChanged = false;
            double newRate = 0;
            boolean rateChanged = false;

            if (user instanceof Student) {
                Student s = (Student) user;
                String budgetText = budgetField.getText().trim();
                budgetChanged = !budgetText.equals(String.valueOf(s.budget));
                if (budgetChanged) {
                    newBudget = parsePositive(budgetText, "Maximum budget");
                    if (newBudget > 1000) {
                        throw new InvalidInputException("Maximum budget cannot be more than RM1000 per hour.");
                    }
                }
            } else if (user instanceof Tutor) {
                Tutor t = (Tutor) user;
                String rateText = rateField.getText().trim();
                rateChanged = !rateText.equals(String.valueOf(t.hourlyRate));
                if (rateChanged) {
                    newRate = parsePositive(rateText, "Hourly rate");
                    t.setCourseRate(newRate);   // throws if above the Gold/Standard maximum
                }
            }

            // ----- all checks passed: apply the changes -----
            if (budgetChanged) {
                ((Student) user).setBudget(newBudget);
            }
            user.name = newName;
            user.contact = newContact;
            fileManager.saveUsers(users, userCount);

            loadProfile();
            showMessage(detailsMessageLabel, "Profile saved.", true);
        } catch (InvalidInputException e) {
            showMessage(detailsMessageLabel, e.getMessage(), false);
        } catch (Exception e) {
            // Shows any unexpected problem (for example a field missing from the FXML)
            // instead of failing silently
            e.printStackTrace();
            showMessage(detailsMessageLabel, "Unexpected error: " + e, false);
        }
    }

    /** Change password after checking the current one. */
    @FXML
    private void onChangePassword() {
        try {
            String current = currentPasswordField.getText();
            String next = newPasswordField.getText();
            String confirm = confirmPasswordField.getText();

            if (!user.checkPassword(current)) {
                throw new InvalidInputException("Current password is incorrect.");
            }
            if (next.length() < 4) {
                throw new InvalidInputException("New password must be at least 4 characters.");
            }
            if (!next.equals(confirm)) {
                throw new InvalidInputException("New password and confirmation do not match.");
            }
            checkNoSeparator(next, "Password");

            user.password = next;
            fileManager.saveUsers(users, userCount);

            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            showMessage(passwordMessageLabel, "Password updated. Use it next time you log in.", true);
        } catch (InvalidInputException e) {
            showMessage(passwordMessageLabel, e.getMessage(), false);
        } catch (Exception e) {
            e.printStackTrace();
            showMessage(passwordMessageLabel, "Unexpected error: " + e, false);
        }
    }

    /** Ask for confirmation, then replace the whole window with the login page. */
    @FXML
    private void onLogout(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Do you want to log out?", ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Log out");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().get() != ButtonType.OK) {
            return;
        }

        try {
            Parent loginRoot = FXMLLoader.load(getClass().getResource(LOGIN_FXML));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(loginRoot));
            stage.show();
        } catch (IOException e) {
            showMessage(detailsMessageLabel, "Could not open the login page: " + e.getMessage(), false);
        }
    }

    // ---------- helpers ----------

    /** True if a DIFFERENT user already has this name (ignoring upper/lower case). */
    private boolean nameTakenByAnotherUser(String name) {
        for (int i = 0; i < userCount; i++) {
            if (!users[i].userId.equals(user.userId) && users[i].name.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private double parsePositive(String text, String label) throws InvalidInputException {
        double value;
        try {
            value = Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(label + " must be a number, e.g. 12.50.");
        }
        if (value <= 0) {
            throw new InvalidInputException(label + " must be more than 0.");
        }
        return value;
    }

    /** '|' splits the fields in users.txt, so it must never appear inside a value. */
    private void checkNoSeparator(String text, String label) throws InvalidInputException {
        if (text.contains("|")) {
            throw new InvalidInputException(label + " cannot contain the '|' character.");
        }
    }

    /** Shows a green (ok) or red (error) message in the given label. */
    private void showMessage(Label target, String text, boolean ok) {
        target.setText(text);
        target.getStyleClass().removeAll("message-ok", "message-error");
        target.getStyleClass().add(ok ? "message-ok" : "message-error");
    }

    /** Show or hide controls, and remove hidden ones from the layout. */
    private void setShown(boolean shown, Node... nodes) {
        for (int i = 0; i < nodes.length; i++) {
            nodes[i].setVisible(shown);
            nodes[i].setManaged(shown);
        }
    }

    /** "Ahmad Fariz" -> "AF" */
    private String initialsOf(String name) {
        String[] parts = name.trim().split("\\s+");
        String result = parts[0].substring(0, 1);
        if (parts.length > 1) {
            result += parts[parts.length - 1].substring(0, 1);
        }
        return result.toUpperCase();
    }}