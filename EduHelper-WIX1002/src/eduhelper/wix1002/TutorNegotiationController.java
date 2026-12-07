package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

// Tutor Matching & Rate Negotiation - works for BOTH roles:
//
// STUDENT view: pick a matched tutor, make offers, accept counter-offers.
// TUTOR view:   matched students appear in the combo box together with
//               the student's AI weakness summary and their latest offer;
//               the tutor accepts or counters. When both sides accept,
//               BOTH contacts are shown on screen (step 7 of the flow).
public class TutorNegotiationController {

    @FXML private ComboBox<String> tutorComboBox;
    @FXML private Label pageTitleLabel;
    @FXML private Label comboBoxCaption;
    @FXML private Label partnerInfoLabel;
    @FXML private Label weaknessTitleLabel;
    @FXML private Label weaknessSummaryLabel;
    @FXML private Label counterOfferLabel;
    @FXML private Label roundsLeftLabel;
    @FXML private Label statusLabel;
    @FXML private Label offerCaption;
    @FXML private TextField hoursTextField;
    @FXML private TextField offerTextField;
    @FXML private Button makeOfferBtn;
    @FXML private Button acceptCounterBtn;
    @FXML private Label contactTitleLabel;
    @FXML private Label contactLabel;

    private Matcher matcher = new Matcher();
    private Negotiator negotiator = new Negotiator();

    // Role state: exactly one of these is set.
    private Student student;          // student view
    private Tutor tutor;              // tutor view
    private Student[] matchedStudents;  // tutor view: students matched to this tutor
    private int matchedStudentCount = 0;

    // Student view state
    private Tutor[] matchedTutors;
    private Tutor selectedTutor;

    // Shared state
    private Session session;
    private double latestCounter = 0;
    private boolean isTutorView = false;

    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;

    // ==================== STUDENT VIEW ====================

    public void initData(Student s, User[] users, int userCount, FileManager fm,
                         Session[] allSessions, int count) {
        isTutorView = false;
        this.student = s;
        this.fileManager = fm;
        this.sessions = allSessions;
        this.sessionCount = count;

        pageTitleLabel.setText("Match & Negotiate (Student)");
        comboBoxCaption.setText("Select Matched Tutor:");
        offerCaption.setText("Hourly Offer (RM):");
        weaknessTitleLabel.setText("");
        weaknessSummaryLabel.setText("");

        // Extract all Tutor objects from users[] into a Tutor[] array for Matcher.
        Tutor[] allTutors = new Tutor[userCount];
        int tutorCount = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                allTutors[tutorCount] = (Tutor) users[i];
                tutorCount++;
            }
        }

        // Run Matcher to find and rank eligible tutors.
        try {
            matchedTutors = matcher.findMatchingTutors(s, allTutors, tutorCount);

            tutorComboBox.getItems().clear();
            for (Tutor t : matchedTutors) {
                tutorComboBox.getItems().add(
                    t.userId + " - " + t.name + " (RM" + t.hourlyRate + "/hr | Rating: "
                    + String.format("%.1f", t.getAverageRating()) + "/5)"
                );
            }

            // Auto-select the #1 best-ranked tutor.
            tutorComboBox.getSelectionModel().selectFirst();
            startSessionWithTutor(matchedTutors[0]);

        } catch (NoTutorFound e) {
            partnerInfoLabel.setText(e.getMessage());
            disableNegotiationUI();
        }
    }

    @FXML
    public void handleTutorSelected(ActionEvent event) {
        int index = tutorComboBox.getSelectionModel().getSelectedIndex();
        if (isTutorView) {
            handleStudentSelected(index);
        } else if (matchedTutors != null && index >= 0 && index < matchedTutors.length) {
            startSessionWithTutor(matchedTutors[index]);
        }
    }

    private void startSessionWithTutor(Tutor t) {
        this.selectedTutor = t;
        int hours = parseHours();

        // Create a new Session in the NEGOTIATING stage.
        String sessionId = String.format("SES%03d", sessionCount + 1);
        this.session = new Session(sessionId, student, t, t.hourlyRate, hours);

        negotiator.startNegotiation(student, t, session);

        partnerInfoLabel.setText("Tutor: " + t.name + " | Asking Rate: RM" + t.hourlyRate + "/hr");
        statusLabel.setText("Status: " + session.status);
        roundsLeftLabel.setText("Rounds Left: " + negotiator.getRoundsLeft());
        counterOfferLabel.setText("Tutor Counter-Offer: None yet");
        contactTitleLabel.setText("");
        contactLabel.setText("");

        offerTextField.setDisable(false);
        makeOfferBtn.setDisable(false);
        acceptCounterBtn.setDisable(true);
    }

    @FXML
    public void handleMakeOffer(ActionEvent event) {
        try {
            session.hours = parseHours();
            double offer = Double.parseDouble(offerTextField.getText().trim());

            double result = negotiator.makeOffer(student, selectedTutor, offer, session);

            if (session.status.equals("ACCEPTED")) {
                statusLabel.setText("Status: ACCEPTED | Total: RM" + String.format("%.2f", session.getTotalCost()));
                counterOfferLabel.setText("Deal locked at RM" + result + "/hr!");
                showContacts();                 // step 7: contacts after matching
                disableNegotiationUI();
                saveNewSession();
            } else {
                latestCounter = result;
                counterOfferLabel.setText("Tutor Counter-Offer: RM" + String.format("%.2f", latestCounter) + "/hr");
                roundsLeftLabel.setText("Rounds Left: " + negotiator.getRoundsLeft());
                acceptCounterBtn.setDisable(false);
            }

        } catch (NumberFormatException e) {
            showAlert("Invalid Input", "Please enter valid numbers for hours and offer.");
        } catch (BudgetTooLowException e) {
            showAlert("Budget / Cap Issue", e.getMessage());
        } catch (NegotiationFailedException e) {
            statusLabel.setText("Status: CANCELLED");
            counterOfferLabel.setText(e.getMessage());
            roundsLeftLabel.setText("Rounds Left: 0");
            disableNegotiationUI();
            saveNewSession();
        }
    }

    @FXML
    public void handleAcceptCounter(ActionEvent event) {
        try {
            session.hours = parseHours();
            double agreedRate = negotiator.acceptCounter(student, selectedTutor, latestCounter, session);

            statusLabel.setText("Status: ACCEPTED | Total: RM" + String.format("%.2f", session.getTotalCost()));
            counterOfferLabel.setText("Counter-offer accepted at RM" + String.format("%.2f", agreedRate) + "/hr!");
            showContacts();                     // step 7: contacts after matching
            disableNegotiationUI();
            saveNewSession();
        } catch (BudgetTooLowException e) {
            showAlert("Over Budget", e.getMessage());
        }
    }

    // ==================== TUTOR VIEW ====================

    public void initDataForTutor(Tutor t, User[] users, int userCount, FileManager fm,
                                 Session[] allSessions, int count) {
        isTutorView = true;
        this.tutor = t;
        this.fileManager = fm;
        this.sessions = allSessions;
        this.sessionCount = count;

        pageTitleLabel.setText("Match & Negotiate (Tutor)");
        comboBoxCaption.setText("Matched Students:");
        offerCaption.setText("Student Offer (RM/hr):");
        makeOfferBtn.setText("Accept Offer");
        acceptCounterBtn.setText("Counter-Offer");

        // Find all students whose course matches this tutor's course.
        matchedStudents = new Student[userCount];
        matchedStudentCount = 0;

        tutorComboBox.getItems().clear();
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u instanceof Student && u.courseCode.equalsIgnoreCase(t.courseCode)) {
                Student s = (Student) u;
                matchedStudents[matchedStudentCount] = s;
                matchedStudentCount++;
                tutorComboBox.getItems().add(
                    s.userId + " - " + s.name + " (Budget: RM" + s.budget
                    + "/hr | Test1: " + s.test1score + "/5)"
                );
            }
        }

        if (matchedStudentCount == 0) {
            partnerInfoLabel.setText("No students matched for course " + t.courseCode + " yet.");
            disableNegotiationUI();
            return;
        }

        tutorComboBox.getSelectionModel().selectFirst();
        startSessionWithStudent(matchedStudents[0]);
    }

    // Tutor picked a student: show the AI weakness summary and the
    // student's latest offer (the tutor's asking rate is the default offer).
    private void startSessionWithStudent(Student s) {
        this.student = s;
        int hours = parseHours();

        String sessionId = String.format("SES%03d", sessionCount + 1);
        this.session = new Session(sessionId, s, tutor, tutor.hourlyRate, hours);
        negotiator.startNegotiation(s, tutor, session);

        partnerInfoLabel.setText("Student: " + s.name + " | Budget: RM" + s.budget
                + "/hr | Topic: " + (s.topic.isEmpty() ? "General" : s.topic));

        // The AI weakness summary generated after the student's Test 1.
        weaknessTitleLabel.setText("AI Weakness Summary (from Test 1):");
        if (s.userId.equals(AppContext.lastWeaknessStudentId)
                && !AppContext.lastWeaknessSummary.isEmpty()) {
            weaknessSummaryLabel.setText(AppContext.lastWeaknessSummary);
        } else {
            weaknessSummaryLabel.setText("No AI summary yet for this student - "
                    + "it appears here after they finish Test 1 (see ai_log.txt for older records).");
        }

        statusLabel.setText("Status: " + session.status);
        roundsLeftLabel.setText("Rounds Left: " + negotiator.getRoundsLeft());
        counterOfferLabel.setText("Student Offer: enter the student's offer below, or wait for one.");
        contactTitleLabel.setText("");
        contactLabel.setText("");

        offerTextField.setDisable(false);
        makeOfferBtn.setDisable(false);
        acceptCounterBtn.setDisable(true);
    }

    private void handleStudentSelected(int index) {
        if (matchedStudents != null && index >= 0 && index < matchedStudentCount) {
            startSessionWithStudent(matchedStudents[index]);
        }
    }

    // ==================== SHARED ====================

    private void showContacts() {
        // Step 7: once the deal is accepted, both contacts appear.
        if (session != null && session.status.equals("ACCEPTED")
                && session.student != null && session.tutor != null) {
            contactTitleLabel.setText("Contacts (deal accepted - arrange your class):");
            contactLabel.setText("Student  " + session.student.name + " (" + session.student.userId
                    + "): " + session.student.contact
                    + "\nTutor    " + session.tutor.name + " (" + session.tutor.userId
                    + "): " + session.tutor.contact);
        }
    }

    private int parseHours() {
        try {
            int h = Integer.parseInt(hoursTextField.getText().trim());
            return (h > 0) ? h : 1;
        } catch (Exception e) {
            return 1;
        }
    }

    private void saveNewSession() {
        if (fileManager != null && sessions != null && sessionCount < sessions.length) {
            sessions[sessionCount] = session;
            sessionCount++;
            fileManager.saveSessions(sessions, sessionCount);
        }
    }

    private void disableNegotiationUI() {
        makeOfferBtn.setDisable(true);
        acceptCounterBtn.setDisable(true);
        offerTextField.setDisable(true);
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
