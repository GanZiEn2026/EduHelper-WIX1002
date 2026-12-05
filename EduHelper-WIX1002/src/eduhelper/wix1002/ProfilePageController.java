/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for Profile.fxml.
 * Everyone:  name, contact number, password
 * Student:   course code, subject, topic, budget (pre/post test shown read-only)
 * Tutor:     hourly rate (checked against Gold/Standard maximum);
 *            qualified course, rating and diagnostic score are read-only,
 *            because a tutor must pass the diagnostic test to teach a course.
 * The page only reads inputs, calls the model and FileManager, and shows messages.
 */
public class ProfilePageController {
    
    @FXML private Label initialsLabel, nameLabel, roleBadge, idLabel;
    @FXML private Label stat1Value, stat1Caption, stat2Value, stat2Caption;
    @FXML private Label courseLabel, subjectLabel, topicLabel, budgetLabel, rateLabel, rateHint, messageLabel;
    @FXML private TextField nameField, contactField, courseField, subjectField, topicField, budgetField, rateField;
    @FXML private PasswordField currentPasswordField, newPasswordField, confirmPasswordField;
    @FXML private Button saveButton, passwordButton;

    private User user;               // the logged-in user (the object inside users[])
    private User[] users;
    private int userCount;
    private FileManager fileManager;

    /** Called by MainMenuController right after loading Profile.fxml. */
    public void initData(User user, User[] users, int userCount, FileManager fileManager) {
        this.user = user;
        this.users = users;
        this.userCount = userCount;
        this.fileManager = fileManager;
        loadProfile();
    }

    /** Fills every control from the current user. */
    private void loadProfile() {
        nameField.setText(user.name);
        contactField.setText(user.contact);
        courseField.setText(user.courseCode);
        nameLabel.setText(user.name);
        idLabel.setText("ID: " + user.userId);
        initialsLabel.setText(initialsOf(user.name));

        boolean isStudent = user instanceof Student;
        boolean isTutor = user instanceof Tutor;
        setShown(isStudent, subjectLabel, subjectField, topicLabel, topicField, budgetLabel, budgetField);
        setShown(isTutor, rateLabel, rateField, rateHint);

        // Tutors cannot change their course here (they qualified for it by the diagnostic test)
        courseField.setEditable(isStudent);
        courseField.getStyleClass().remove("locked");
        if (isStudent) {
            courseLabel.setText("Course code");
        } else {
            courseLabel.setText("Qualified course");
            courseField.getStyleClass().add("locked");
        }

        if (isStudent) {
            Student s = (Student) user;
            roleBadge.setText("Student");
            subjectField.setText(s.subject);
            topicField.setText(s.topic);
            budgetField.setText(String.valueOf(s.budget));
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

    /** Validate everything first; change the user only if every check passes. */
    @FXML
    private void onSaveProfile() {
        try {
            String newName = nameField.getText().trim();
            String newContact = contactField.getText().trim();

            if (newName.isEmpty()) {
                throw new InvalidInputException("Name cannot be empty.");
            }
            checkNoSeparator(newName, "Name");
            // Login uses the name, so two users must never share one
            if (nameTakenByAnotherUser(newName)) {
                throw new InvalidInputException("That name is already used by another account.");
            }
            if (!newContact.matches("\\d{9,12}")) {
                throw new InvalidInputException("Contact number must be 9 to 12 digits, numbers only.");
            }

            if (user instanceof Student) {
                String course = courseField.getText().trim().toUpperCase();
                String subject = subjectField.getText().trim();
                String topic = topicField.getText().trim();
                checkNoSeparator(course, "Course code");
                checkNoSeparator(subject, "Subject");
                checkNoSeparator(topic, "Topic");
                if (course.length() > 10) {
                    throw new InvalidInputException("Course code is too long (maximum 10 characters).");
                }

                double budget = parsePositive(budgetField.getText(), "Budget");
                if (budget > 1000) {
                    throw new InvalidInputException("Budget cannot be more than RM1000 per hour.");
                }

                Student s = (Student) user;
                s.setCourseCode(course);
                s.setSubject(subject);
                s.setTopic(topic);
                s.setBudget(budget);
            } else if (user instanceof Tutor) {
                double rate = parsePositive(rateField.getText(), "Hourly rate");
                // Throws InvalidInputException above the Gold/Standard maximum,
                // before anything else is changed
                ((Tutor) user).setCourseRate(rate);
            }

            user.name = newName;
            user.contact = newContact;
            fileManager.saveUsers(users, userCount);

            loadProfile();
            showMessage("Profile saved.", true);
        } catch (InvalidInputException e) {
            showMessage(e.getMessage(), false);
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
            showMessage("Password updated.", true);
        } catch (InvalidInputException e) {
            showMessage(e.getMessage(), false);
        }
    }

    // ---------- helpers ----------

    /** True if a DIFFERENT user already has this name (ignoring upper/lower case). */
    private boolean nameTakenByAnotherUser(String name) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] != user && users[i].name.equalsIgnoreCase(name)) {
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

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("message-ok", "message-error");
        messageLabel.getStyleClass().add(ok ? "message-ok" : "message-error");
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
}
}