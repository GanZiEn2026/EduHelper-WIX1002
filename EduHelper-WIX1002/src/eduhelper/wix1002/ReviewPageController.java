package eduhelper.wix1002;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

// Sessions & Reviews page (step 8-9 of the flow) - works for BOTH roles:
//
// STUDENT view: pick an ACCEPTED session, take Post-Test 2 first
//   (the score is saved on the student by the test page), then rate the
//   tutor 1-5 stars (+ optional written review). The session becomes
//   COMPLETED, the tutor's average rating is updated, and an AI recap is generated.
// TUTOR view: sees every COMPLETED session with the student's stars
//   and written reviews, plus the overall average rating.
public class ReviewPageController {

    @FXML private javafx.scene.layout.VBox ratingSection;
    @FXML private javafx.scene.layout.VBox reviewsSection;
    @FXML private Label pageTitleLabel;
    @FXML private Label instructionLabel;
    @FXML private Label comboBoxCaption;
    @FXML private ComboBox<String> sessionComboBox;
    @FXML private Label sessionDetailLabel;
    @FXML private Label ratingTitleLabel;
    @FXML private HBox ratingBox;
    @FXML private ComboBox<String> ratingComboBox;
    @FXML private Button completeBtn;
    @FXML private Label reviewCaption;
    @FXML private TextField reviewField;
    @FXML private Label resultLabel;
    @FXML private Label reviewsTitleLabel;
    @FXML private TextArea reviewsArea;

    private final AIHelper aiHelper = new AIHelper();

    private User user;               // the logged-in user
    private User[] users;
    private int userCount;
    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;
    private MainMenuController mainMenu;

    private Session selectedSession;
    private boolean isStudent;

    public void initData(User u, User[] allUsers, int uCount, FileManager fm,
                         Session[] allSessions, int count, MainMenuController menu) {
        user = u;
        users = allUsers;
        userCount = uCount;
        fileManager = fm;
        sessions = allSessions;
        sessionCount = count;
        mainMenu = menu;

        if (resultLabel != null) {
            resultLabel.setWrapText(true);
        }

        ratingComboBox.getItems().addAll("1 star", "2 stars", "3 stars", "4 stars", "5 stars");

        isStudent = (u instanceof Student);
        if (isStudent) {
            setupStudentView();
        } else if (u instanceof Tutor) {
            setupTutorView();
        } else {
            pageTitleLabel.setText("No user - please login.");
        }
    }

    // ---------- STUDENT VIEW ----------

    private void setupStudentView() {
        Student s = (Student) user;
        pageTitleLabel.setText("Sessions & Reviews (Student)");
        comboBoxCaption.setText("My ACCEPTED session:");

        // Test 2 must be done BEFORE the session can be completed.
        if (s.test2score == 0) {
            instructionLabel.setText("Step 1: take Post-Test 2 in 'Test / Diagnostic' (it saves as your Post-Test).\n"
                    + "Step 2: come back here, rate your tutor and complete the session.");
            ratingSection.setVisible(false);
            ratingSection.setManaged(false);
            reviewsSection.setVisible(false);
            reviewsSection.setManaged(false);
        } else {
            instructionLabel.setText("Your Post-Test 2 score is " + s.test2score + "/5. "
                    + "Choose your session, rate the tutor, and complete the session.");
            ratingBox.setVisible(true);
            ratingBox.setManaged(true);
            reviewCaption.setVisible(true);
            reviewCaption.setManaged(true);
            reviewField.setVisible(true);
            reviewField.setManaged(true);
            reviewsSection.setVisible(false);
            reviewsSection.setManaged(false);
        }

        // List this student's ACCEPTED sessions.
        sessionComboBox.getItems().clear();
        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            if (se.student == s && se.status.equals("ACCEPTED")) {
                sessionComboBox.getItems().add(se.sessionId + " - Tutor: " + se.tutor.name
                        + " (RM" + se.agreedPrice + "/hr x " + se.hours + "h)");
            }
        }
        if (sessionComboBox.getItems().isEmpty()) {
            sessionComboBox.setPromptText("No ACCEPTED sessions - negotiate first");
        }

        ratingTitleLabel.setText("Rate your tutor (1-5 stars):");
    }

    @FXML
    public void handleSessionSelected(ActionEvent event) {
        selectedSession = null;
        int index = sessionComboBox.getSelectionModel().getSelectedIndex();

        // Walk the sessions array and pick the matching one for this student.
        int shown = 0;
        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            if (isStudent && se.student == user && se.status.equals("ACCEPTED")) {
                if (shown == index) {
                    selectedSession = se;
                    break;
                }
                shown++;
            }
        }

        if (selectedSession != null) {
            sessionDetailLabel.setText(selectedSession.getSessionSummary());
            completeBtn.setDisable(false);
        }
    }

    @FXML
    public void handleCompleteSession(ActionEvent event) {
        if (selectedSession == null) {
            return;
        }
        Student s = (Student) user;

        // Guard: Test 2 must be done first (step 8 requires it).
        if (s.test2score == 0) {
            mainMenu.showAlert("Post-Test 2 Required",
                    "Please take Post-Test 2 in 'Test / Diagnostic' BEFORE completing the session.");
            return;
        }
        int stars = ratingComboBox.getSelectionModel().getSelectedIndex() + 1;
        if (stars < 1) {
            mainMenu.showAlert("No Rating", "Please choose a star rating first.");
            return;
        }

        try {
            // Store the test scores on the session record FIRST (before the
            // reset in completeSession clears the student's round).
            selectedSession.recordTestScores(s.test1score, s.test2score);
            // COMPLETED status + tutor's average rating + student round reset
            // (fresh start for the next session) happen inside.
            selectedSession.completeSession(stars);

            String writtenReview = reviewField.getText().trim();
            // Save the written review into reviews.txt (one line per review).
            saveReviewLine(selectedSession, stars, writtenReview);

            fileManager.saveSessions(sessions, sessionCount);
            fileManager.saveUsers(users, userCount);

            // The session keeps the score record; the student's round is reset.
            int pre = selectedSession.test1Score;
            int post = selectedSession.test2Score;

            String completionHeader = "Session " + selectedSession.sessionId + " COMPLETED!\n"
                    + "You rated " + selectedSession.tutor.name + " " + stars + "/5 stars.\n"
                    + "Tutor's new average rating: " + String.format("%.1f", selectedSession.tutor.getAverageRating()) + "/5\n"
                    + "Improvement: " + (post - pre) + " points.\n\n"
                    + "This learning round is done - your test scores have been reset,\n"
                    + "so you can take a new Test 1 and start a fresh session anytime!";

            resultLabel.setText(completionHeader + "\n\nGenerating AI Session Recap...");
            completeBtn.setDisable(true);

            String topic = (s.topic == null || s.topic.isEmpty()) ? "WIX1002" : s.topic;
            String recapNotes = "Pre-Test 1: " + pre + "/5, Post-Test 2: " + post + "/5. "
                    + (writtenReview.isEmpty() ? "Completed 1-on-1 tutoring session." : "Session notes: " + writtenReview);

            Task<String> recapTask = new Task<>() {
                @Override
                protected String call() {
                    return aiHelper.generateSessionRecap(topic, recapNotes);
                }
            };
            recapTask.setOnSucceeded(e ->
                resultLabel.setText(completionHeader + "\n\nAI Session Recap:\n" + recapTask.getValue())
            );
            new Thread(recapTask).start();

            mainMenu.showAlert("Done", "The session is COMPLETED. Thank you for reviewing!");
        } catch (InvalidInputException e) {
            mainMenu.showAlert("Invalid Rating", e.getMessage());
        }
    }

    // Appends one review line: studentId|tutorId|stars|comment|sessionId
    private void saveReviewLine(Session se, int stars, String comment) {
        try {
            java.io.PrintWriter w = new java.io.PrintWriter(
                    new java.io.FileWriter("reviews.txt", true));
            String safeComment = comment.replace("|", "/");
            w.println(se.student.userId + "|" + se.tutor.userId + "|" + stars
                    + "|" + safeComment + "|" + se.sessionId);
            w.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not save review: " + e.getMessage());
        }
    }

    // ---------- TUTOR VIEW ----------

    private void setupTutorView() {
        Tutor t = (Tutor) user;
        pageTitleLabel.setText("Sessions & Reviews (Tutor)");
        comboBoxCaption.setText("My completed sessions:");
        instructionLabel.setText("Check your reviews and overall rating to improve your teaching.");

        // Students see the tutor's rating - show it big and clear here.
        ratingTitleLabel.setText("Your overall rating: "
                + String.format("%.1f", t.getAverageRating()) + "/5 from "
                + t.ratingCount + " review(s)");

        // List this tutor's COMPLETED sessions.
        sessionComboBox.getItems().clear();
        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            if (se.tutor == t && se.status.equals("COMPLETED")) {
                sessionComboBox.getItems().add(se.sessionId + " - Student: " + se.student.name
                        + " (" + se.rating + "/5 stars)");
            }
        }
        if (sessionComboBox.getItems().isEmpty()) {
            sessionComboBox.setPromptText("No completed sessions yet");
        }

        // Build the reviews text from reviews.txt (all reviews for this tutor).
        reviewsTitleLabel.setText("All written reviews:");
        reviewsArea.setVisible(true);
        reviewsArea.setManaged(true);
        reviewsSection.setVisible(true);
        reviewsSection.setManaged(true);
        ratingSection.setVisible(false);
        ratingSection.setManaged(false);
        reviewsArea.setText(loadReviewsFor(t.userId));

        ratingBox.setVisible(false);
        ratingBox.setManaged(false);
        reviewCaption.setVisible(false);
        reviewCaption.setManaged(false);
        reviewField.setVisible(false);
        reviewField.setManaged(false);
        completeBtn.setDisable(true);
    }

    // Reads reviews.txt and collects the lines for this tutor.
    private String loadReviewsFor(String tutorId) {
        StringBuilder sb = new StringBuilder();
        java.io.File f = new java.io.File("reviews.txt");
        if (!f.exists()) {
            return "No written reviews yet.";
        }
        try {
            java.util.Scanner sc = new java.util.Scanner(f);
            int count = 0;
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length >= 5 && parts[1].equals(tutorId)) {
                    count++;
                    sb.append("Student ").append(parts[0]).append(" gave ")
                      .append(parts[2]).append("/5 stars on session ")
                      .append(parts[4]).append(":\n  \"").append(parts[3]).append("\"\n\n");
                }
            }
            sc.close();
            if (count == 0) {
                sb.append("No written reviews yet.");
            }
        } catch (java.io.IOException e) {
            return "Could not read reviews.txt: " + e.getMessage();
        }
        return sb.toString();
    }
}