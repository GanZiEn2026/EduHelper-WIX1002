package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

// Tutor Matching & Rate Negotiation - STUDENT side (partner's async design).
//
// The negotiation is now ASYNCHRONOUS and saved in sessions.txt:
//   1. Student picks a matched tutor and sends an offer
//      -> session status becomes "PENDING_TUTOR:3" (tutor must reply)
//   2. Tutor sees the request on their "Incoming Requests" page
//      (TutorRequestsView) and accepts, counters, or declines
//   3. If countered, status becomes "PENDING_STUDENT:2" and the student
//      comes back here to accept the counter or offer again
//   4. Accept on either side locks the deal (status ACCEPTED)
// Rounds left is stored inside the status string, e.g. "PENDING_TUTOR:2".
public class TutorNegotiationController {

    @FXML private ComboBox<String> tutorComboBox;
    @FXML private Label tutorInfoLabel;
    @FXML private Label counterOfferLabel;
    @FXML private Label roundsLeftLabel;
    @FXML private Label statusLabel;
    @FXML private TextField hoursTextField;
    @FXML private TextField offerTextField;
    @FXML private Button makeOfferBtn;
    @FXML private Button acceptCounterBtn;

    private Matcher matcher = new Matcher();

    private Student student;
    private Tutor[] matchedTutors;
    private Tutor selectedTutor;
    private Session session;
    private double latestCounter = 0;

    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;

    public void initData(Student s, User[] users, int userCount, FileManager fm, Session[] allSessions, int count) {
        this.student = s;
        this.fileManager = fm;
        this.sessions = allSessions;
        this.sessionCount = count;

        // Reload latest sessions from file so student sees any new tutor counter-offers
        if (this.fileManager != null && this.sessions != null) {
            this.sessionCount = this.fileManager.loadSessions(this.sessions, users, userCount);
        }

        // 1. Extract all Tutor objects from users[] into a Tutor[] array for Matcher
        Tutor[] allTutors = new Tutor[userCount];
        int tutorCount = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                allTutors[tutorCount] = (Tutor) users[i];
                tutorCount++;
            }
        }

        // 2. Run Matcher to find and rank eligible tutors
        try {
            matchedTutors = matcher.findMatchingTutors(student, allTutors, tutorCount);

            tutorComboBox.getItems().clear();
            for (Tutor t : matchedTutors) {
                tutorComboBox.getItems().add(
                    t.userId + " - " + t.name + " (RM" + t.hourlyRate + "/hr | Score: " + t.diagnosticScore + ")"
                );
            }

            // Auto-select the #1 best-ranked tutor
            tutorComboBox.getSelectionModel().selectFirst();
            startSessionWithTutor(matchedTutors[0]);

        } catch (NoTutorFound e) {
            tutorInfoLabel.setText(e.getMessage());
            disableNegotiationUI();
        }
    }

    @FXML
    public void handleTutorSelected(ActionEvent event) {
        int index = tutorComboBox.getSelectionModel().getSelectedIndex();
        if (matchedTutors != null && index >= 0 && index < matchedTutors.length) {
            startSessionWithTutor(matchedTutors[index]);
        }
    }

    private void startSessionWithTutor(Tutor tutor) {
        this.selectedTutor = tutor;
        this.session = findActiveSession(student.userId, tutor.userId);

        if (this.session == null) {
            String sessionId = String.format("SES%03d", sessionCount + 1);
            this.session = new Session(sessionId, student, selectedTutor, selectedTutor.hourlyRate, parseHours());
            this.session.status = "NEGOTIATING:3";
        }

        tutorInfoLabel.setText("Tutor: " + selectedTutor.name + " | Asking Rate: RM" + selectedTutor.hourlyRate + "/hr");
        hoursTextField.setText(String.valueOf(session.hours));
        roundsLeftLabel.setText("Rounds Left: " + session.getRoundsLeft());

        if (session.isPendingTutor()) {
            statusLabel.setText("Status: Waiting for Tutor's reply...");
            counterOfferLabel.setText("Your Offer: RM" + String.format("%.2f", session.agreedPrice) + "/hr");
            disableNegotiationUI();
        } else if (session.isPendingStudent()) {
            latestCounter = session.agreedPrice;
            statusLabel.setText("Status: Tutor Countered (Your Turn)");
            counterOfferLabel.setText("Tutor Counter-Offer: RM" + String.format("%.2f", latestCounter) + "/hr");
            offerTextField.setDisable(false);
            makeOfferBtn.setDisable(false);
            acceptCounterBtn.setDisable(false);
        } else {
            statusLabel.setText("Status: Ready to Make Offer");
            counterOfferLabel.setText("Tutor Counter-Offer: None yet");
            offerTextField.setDisable(false);
            makeOfferBtn.setDisable(false);
            acceptCounterBtn.setDisable(true);
        }
    }

    private Session findActiveSession(String studentId, String tutorId) {
        for (int i = 0; i < sessionCount; i++) {
            Session s = sessions[i];
            if (s != null && s.student != null && s.tutor != null
                    && s.student.userId.equals(studentId)
                    && s.tutor.userId.equals(tutorId)
                    && (s.isPendingTutor() || s.isPendingStudent())) {
                return s;
            }
        }
        return null;
    }

    @FXML
    public void handleMakeOffer(ActionEvent event) {
        try {
            int hrs = parseHours();
            double offer = Double.parseDouble(offerTextField.getText().trim());

            if (offer <= 0) {
                showAlert("Invalid Offer", "Offer must be greater than RM0.");
                return;
            }
            if (offer > selectedTutor.getMaxAllowedRate()) {
                showAlert("Cap Exceeded", "Offer cannot exceed tutor's cap RM" + selectedTutor.getMaxAllowedRate() + "/hr.");
                return;
            }
            if (offer > student.budget) {
                showAlert("Over Budget", "Offer cannot exceed your budget RM" + student.budget + "/hr.");
                return;
            }

            int roundsLeft = session.getRoundsLeft();
            session.sendOfferToTutor(offer, hrs, roundsLeft);

            statusLabel.setText("Status: Sent to Tutor (Waiting for reply)");
            counterOfferLabel.setText("Your Offer: RM" + String.format("%.2f", offer) + "/hr");
            disableNegotiationUI();
            saveOrUpdateSession();

        } catch (NumberFormatException e) {
            showAlert("Invalid Input", "Please enter valid numbers for hours and offer.");
        }
    }

    @FXML
    public void handleAcceptCounter(ActionEvent event) {
        if (latestCounter > student.budget) {
            showAlert("Over Budget", "Counter RM" + latestCounter + "/hr exceeds your budget RM" + student.budget + "/hr.");
            return;
        }
        session.acceptSession(latestCounter, parseHours());
        statusLabel.setText("Status: ACCEPTED | Total: RM" + String.format("%.2f", session.getTotalCost()));
        counterOfferLabel.setText("Deal locked at RM" + String.format("%.2f", latestCounter) + "/hr!");
        disableNegotiationUI();
        saveOrUpdateSession();
    }

    private int parseHours() {
        try {
            int h = Integer.parseInt(hoursTextField.getText().trim());
            return (h > 0) ? h : 1;
        } catch (Exception e) {
            return 1;
        }
    }

    private void saveOrUpdateSession() {
        if (fileManager == null || sessions == null) return;

        boolean exists = false;
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].sessionId.equals(session.sessionId)) {
                sessions[i] = session;
                exists = true;
                break;
            }
        }
        if (!exists && sessionCount < sessions.length) {
            sessions[sessionCount] = session;
            sessionCount++;
        }
        fileManager.saveSessions(sessions, sessionCount);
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
