package eduhelper.wix1002;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class TutorNegotiationController {

    @FXML private ComboBox<String> tutorComboBox;
    @FXML private Label tutorInfoLabel;
    @FXML private Button viewProfileBtn;
    @FXML private Label profileTitleLabel;
    @FXML private Label profileLabel;
    @FXML private Label counterOfferLabel;
    @FXML private Label roundsLeftLabel;
    @FXML private Label statusLabel;
    @FXML private TextField hoursTextField;
    @FXML private TextField offerTextField;
    @FXML private Button makeOfferBtn;
    @FXML private Button acceptCounterBtn;

    private final Matcher matcher = new Matcher();
    private final AIHelper aiHelper = new AIHelper();
    
    // EduBuddy - the little AI mascot with the offer-coach button.
    private final EduBuddy buddy = new EduBuddy(
            "Hi! I'm EduBuddy ( ^_^ )/ Pick a tutor, and ask me for a fair-price tip before you offer!");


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

        if (tutorInfoLabel != null) {
            tutorInfoLabel.setWrapText(true);
        }
        if (counterOfferLabel != null) {
            counterOfferLabel.setWrapText(true);
        }
        
        // Drop the EduBuddy mascot into the page (last child of the VBox).
        if (tutorComboBox != null && buddy.getParent() == null) {
            javafx.scene.Parent page = tutorComboBox.getParent();
            if (page instanceof VBox) {
                ((VBox) page).getChildren().add(buddy);
                buddy.setAction("Ask EduBuddy for an Offer Tip", () ->
                        aiHelper.suggestOffer(student, selectedTutor));
            }
        }

        if (profileLabel != null) {
            profileLabel.setWrapText(true);
        }

        if (this.fileManager != null && this.sessions != null) {
            this.sessionCount = this.fileManager.loadSessions(this.sessions, users, userCount);
        }

        Tutor[] allTutors = new Tutor[userCount];
        int tutorCount = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                allTutors[tutorCount] = (Tutor) users[i];
                tutorCount++;
            }
        }

        try {
            matchedTutors = matcher.findMatchingTutors(student, allTutors, tutorCount);

            tutorComboBox.getItems().clear();
            for (Tutor t : matchedTutors) {
                String tMode = (t.teachingMode == null || t.teachingMode.isEmpty()) ? "Online" : t.teachingMode;
                tutorComboBox.getItems().add(
                    t.userId + " - " + t.name + " (RM" + t.hourlyRate + "/hr | " + tMode + " | Score: " + t.diagnosticScore + ")"
                );
            }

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

        String tutorMode = (tutor.teachingMode == null || tutor.teachingMode.isEmpty()) ? "Online" : tutor.teachingMode;
        String studentMode = (student.teachingMode == null || student.teachingMode.isEmpty()) ? "Online" : student.teachingMode;

        String baseInfo = "Tutor: " + tutor.name + " | Rate: RM" + String.format("%.2f", tutor.hourlyRate)
                + "/hr | Mode: " + tutorMode + " (Your pref: " + studentMode + ")";
        tutorInfoLabel.setText(baseInfo + "\nAI Match: Evaluating compatibility...");

        boolean topicMatched = tutor.courseCode != null
                && tutor.courseCode.equalsIgnoreCase(student.courseCode);
        boolean modeMatched = tutorMode.equalsIgnoreCase("Either")
                || studentMode.equalsIgnoreCase("Either")
                || tutorMode.equalsIgnoreCase(studentMode);

        Task<String> matchTask = new Task<>() {
            @Override
            protected String call() {
                return aiHelper.evaluateTutorMatch(student, tutor, topicMatched, modeMatched);
            }
        };
        matchTask.setOnSucceeded(e -> {
            if (this.selectedTutor == tutor) {
                tutorInfoLabel.setText(baseInfo + "\nAI Match: " + matchTask.getValue());
            }
        });
        new Thread(matchTask).start();

        hoursTextField.setText(String.valueOf(session.hours));
        roundsLeftLabel.setText("Rounds Left: " + session.getRoundsLeft());

        
        // EduBuddy comments on the new tutor selection.
        if (buddy != null) {
            buddy.say("You picked " + tutor.name + " ("
                    + (tutor instanceof GoldTutor ? "Gold Tutor" : "Standard Tutor")
                    + ", RM" + tutor.hourlyRate + "/hr). Ask me for a fair-price tip!");
        }

        // Fresh profile each time a tutor is picked.
        if (profileTitleLabel != null) {
            profileTitleLabel.setText("");
        }
        if (profileLabel != null) {
            profileLabel.setText("");
        }

        if (session.status.equals("ACCEPTED")) {
            statusLabel.setText("Status: ACCEPTED | Total: RM" + String.format("%.2f", session.getTotalCost()));
            counterOfferLabel.setText("Deal locked at RM" + String.format("%.2f", session.agreedPrice) + "/hr!"
                    + "\nTutor Contact (" + tutor.name + "): " + tutor.contact + " [" + tutorMode + "]");
            disableNegotiationUI();
        } else if (session.isPendingTutor()) {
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
                    && (s.isPendingTutor() || s.isPendingStudent() || s.status.equals("ACCEPTED"))) {
                return s;
            }
        }
        return null;
    }

    // ---------- TUTOR PROFILE (feature 3) ----------
    // The student clicks "View Tutor Profile" to check the tutor's tier,
    // qualification score, mode, rating and written reviews BEFORE sending an offer.

    @FXML
    public void handleViewProfile(ActionEvent event) {
        if (selectedTutor == null) {
            return;
        }
        Tutor t = selectedTutor;
        String tutorMode = (t.teachingMode == null || t.teachingMode.isEmpty()) ? "Online" : t.teachingMode;

        String tier = (t instanceof GoldTutor) ? "GOLD TUTOR (max RM15/hr)"
                                             : "STANDARD TUTOR (max RM10/hr)";
        profileTitleLabel.setText("Tutor Profile: " + t.name + " (" + t.userId + ")");

        StringBuilder sb = new StringBuilder();
        sb.append("Tier           : ").append(tier).append("\n");
        sb.append("Qualification  : ").append(t.diagnosticScore).append("/20 diagnostic score\n");
        sb.append("Course         : ").append(t.courseCode).append("\n");
        sb.append("Teaching mode  : ").append(tutorMode).append("\n");
        sb.append("Hourly rate    : RM").append(t.hourlyRate).append("/hr\n");
        sb.append("Rating         : ").append(String.format("%.1f", t.getAverageRating()))
          .append("/5 from ").append(t.ratingCount).append(" review(s)\n");

        java.io.File f = new java.io.File("reviews.txt");
        int reviewCount = 0;
        if (f.exists()) {
            try {
                java.util.Scanner sc = new java.util.Scanner(f);
                while (sc.hasNextLine()) {
                    String line = sc.nextLine().trim();
                    if (line.isEmpty()) continue;
                    String[] parts = line.split("\\|");
                    if (parts.length >= 5 && parts[1].equals(t.userId)) {
                        reviewCount++;
                        sb.append("  \"").append(parts[3]).append("\" (")
                          .append(parts[2]).append("/5 stars, session ").append(parts[4]).append(")\n");
                    }
                }
                sc.close();
            } catch (java.io.IOException e) {
                sb.append("(could not read reviews.txt)").append("\n");
            }
        }
        if (reviewCount == 0) {
            sb.append("No written reviews yet - be the first to review this tutor!");
        }

        profileLabel.setText(sb.toString());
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
        String tutorMode = (selectedTutor.teachingMode == null || selectedTutor.teachingMode.isEmpty())
                ? "Online" : selectedTutor.teachingMode;
        statusLabel.setText("Status: ACCEPTED | Total: RM" + String.format("%.2f", session.getTotalCost()));
        counterOfferLabel.setText("Deal locked at RM" + String.format("%.2f", latestCounter) + "/hr!"
                + "\nTutor Contact (" + selectedTutor.name + "): " + selectedTutor.contact + " [" + tutorMode + "]");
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