package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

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
    private Negotiator negotiator = new Negotiator();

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
        int hours = parseHours();

        // Create a new Session using your 5-argument constructor
        String sessionId = String.format("SES%03d", sessionCount + 1);
        this.session = new Session(sessionId, student, selectedTutor, selectedTutor.hourlyRate, hours);

        negotiator.startNegotiation(student, selectedTutor, session);

        tutorInfoLabel.setText("Tutor: " + selectedTutor.name + " | Asking Rate: RM" + selectedTutor.hourlyRate + "/hr");
        statusLabel.setText("Status: " + session.status);
        roundsLeftLabel.setText("Rounds Left: " + negotiator.getRoundsLeft());
        counterOfferLabel.setText("Tutor Counter-Offer: None yet");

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
            disableNegotiationUI();
            saveNewSession();
        } catch (BudgetTooLowException e) {
            showAlert("Over Budget", e.getMessage());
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

