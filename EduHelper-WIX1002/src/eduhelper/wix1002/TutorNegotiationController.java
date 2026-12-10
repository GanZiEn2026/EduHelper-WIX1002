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
    @FXML private Label studentContextLabel;
    @FXML private Label matchCountLabel;
    @FXML private Label estimateLabel;
    @FXML private VBox buddyContainer;
    @FXML private Button viewProfileBtn;
    @FXML private Label profileTitleLabel;
    @FXML private Label profileLabel;
    // FB-style profile grid fields (bug 3).
    @FXML private javafx.scene.control.Label pTierLabel;
    @FXML private javafx.scene.control.Label pQualLabel;
    @FXML private javafx.scene.control.Label pCourseLabel;
    @FXML private javafx.scene.control.Label pModeLabel;
    @FXML private javafx.scene.control.Label pRateLabel;
    @FXML private javafx.scene.control.Label pRatingLabel;
    @FXML private Label counterOfferLabel;
    @FXML private Label roundsLeftLabel;
    @FXML private Label statusLabel;
    @FXML private TextField hoursTextField;
    @FXML private TextField offerTextField;
    @FXML private Button makeOfferBtn;
    @FXML private Button acceptCounterBtn;
    @FXML private javafx.scene.control.TextArea chatArea;
    @FXML private javafx.scene.control.Label nextStepLabel;

    private final Matcher matcher = new Matcher();
    private final AIHelper aiHelper = new AIHelper();

    // EduBuddy - the little AI mascot with the offer-coach button.
    private final EduBuddy buddy = new EduBuddy(
            "Hi, I'm EduBuddy. Choose a tutor and I can help you work out a fair hourly offer.");

    private Student student;
    private User[] allUsers;
    private int allUserCount;
    private Tutor[] matchedTutors;
    private Tutor selectedTutor;
    private Session session;
    private double latestCounter = 0;

    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;

    public void initData(Student s, User[] users, int userCount, FileManager fm, Session[] allSessions, int count) {
        this.student = s;
        this.allUsers = users;
        this.allUserCount = userCount;
        this.fileManager = fm;
        this.sessions = allSessions;
        this.sessionCount = count;

        if (tutorInfoLabel != null) {
            tutorInfoLabel.setWrapText(true);
        }
        if (counterOfferLabel != null) {
            counterOfferLabel.setWrapText(true);
        }

        // Place EduBuddy in its own section so it does not interrupt the matching flow.
        if (buddyContainer != null && buddy.getParent() == null) {
            buddy.setMaxWidth(Double.MAX_VALUE);
            buddyContainer.getChildren().setAll(buddy);
            buddy.setAction("Get a fair-price tip", () ->
                    selectedTutor == null
                    ? "Choose a tutor first, then I'll help you work out a fair hourly offer."
                    : aiHelper.suggestOffer(student, selectedTutor));
        }

        String course = (student.courseCode == null || student.courseCode.isBlank())
                ? "Not set" : student.courseCode;
        String learningMode = (student.teachingMode == null || student.teachingMode.isBlank())
                ? "Online" : student.teachingMode;
        if (studentContextLabel != null) {
            studentContextLabel.setText("Course: " + course
                    + "    •    Budget: RM" + String.format("%.2f", student.budget) + "/hr"
                    + "    •    Preferred mode: " + learningMode);
        }

        if (hoursTextField != null) {
            hoursTextField.textProperty().addListener((obs, oldValue, newValue) -> updateEstimate());
        }
        if (offerTextField != null) {
            offerTextField.textProperty().addListener((obs, oldValue, newValue) -> updateEstimate());
        }

        if (profileLabel != null) {
            profileLabel.setWrapText(true);
        }

        reloadSessionsFromDisk();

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

            String previousTutorId = (selectedTutor != null) ? selectedTutor.userId : null;
            tutorComboBox.getItems().clear();
            int selectedIdx = 0;
            for (int i = 0; i < matchedTutors.length; i++) {
                Tutor t = matchedTutors[i];
                if (previousTutorId != null && previousTutorId.equals(t.userId)) {
                    selectedIdx = i;
                }
                String tMode = (t.teachingMode == null || t.teachingMode.isEmpty()) ? "Online" : t.teachingMode;
                String tutorTier = (t instanceof GoldTutor) ? "Gold" : "Standard";
                String tutorRating = String.format("%.1f", t.getAverageRating());
                tutorComboBox.getItems().add(
                    t.name + "  ·  " + tutorTier + "  ·  RM" + String.format("%.2f", t.hourlyRate)
                    + "/hr  ·  " + tMode + "  ·  " + tutorRating + "/5"
                );
            }

            if (matchCountLabel != null) {
                matchCountLabel.setText(matchedTutors.length + " MATCH" + (matchedTutors.length == 1 ? "" : "ES"));
            }
            tutorComboBox.getSelectionModel().select(selectedIdx);
            startSessionWithTutor(matchedTutors[selectedIdx]);

        } catch (NoTutorFound e) {
            if (matchCountLabel != null) {
                matchCountLabel.setText("NO MATCHES YET");
            }
            tutorInfoLabel.setText(e.getMessage()
                    + "\n\nWhy this happens: tutors are matched by COURSE + your BUDGET + teaching MODE."
                    + "\n\nHow to fix it (pick one):"
                    + "\n  1. Raise your budget slightly in 'My Profile' (tutors charge RM10-15/hr)"
                    + "\n  2. Change your preferred teaching mode to 'Either' in 'My Profile'"
                    + "\n  3. Check back later - new tutors register all the time");
            if (viewProfileBtn != null) {
                viewProfileBtn.setDisable(true);
            }
            if (estimateLabel != null) {
                estimateLabel.setText("No estimate available until a tutor is selected.");
            }
            disableNegotiationUI();
        }
    }

    public void reloadSessionsFromDisk() {
        if (this.fileManager != null && this.sessions != null && this.allUsers != null) {
            this.sessionCount = this.fileManager.loadSessions(this.sessions, this.allUsers, this.allUserCount);
        }
    }

    @FXML
    public void handleTutorSelected(ActionEvent event) {
        reloadSessionsFromDisk();
        int index = tutorComboBox.getSelectionModel().getSelectedIndex();
        if (matchedTutors != null && index >= 0 && index < matchedTutors.length) {
            startSessionWithTutor(matchedTutors[index]);
        }
    }

    private void startSessionWithTutor(Tutor tutor) {
        this.selectedTutor = tutor;
        if (viewProfileBtn != null) {
            viewProfileBtn.setDisable(false);
        }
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
        tutorInfoLabel.setText(baseInfo + "\nMatch insight: Checking course and learning-mode fit...");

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
                tutorInfoLabel.setText(baseInfo + "\nMatch insight: " + matchTask.getValue());
            }
        });
        new Thread(matchTask).start();

        hoursTextField.setText(String.valueOf(session.hours));
        roundsLeftLabel.setText("Rounds left: " + session.getRoundsLeft());
        updateEstimate();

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
            offerTextField.setText(String.format("%.2f", session.agreedPrice));
            statusLabel.setText("Accepted · Total: RM" + String.format("%.2f", session.getTotalCost()));
            counterOfferLabel.setText("Deal locked at RM" + String.format("%.2f", session.agreedPrice) + "/hr!"
                    + "\nTutor Contact (" + tutor.name + "): " + tutor.contact + " [" + tutorMode + "]");
            disableNegotiationUI();
        } else if (session.isPendingTutor()) {
            offerTextField.setText(String.format("%.2f", session.agreedPrice));
            statusLabel.setText("Waiting for tutor reply");
            counterOfferLabel.setText("Your Offer: RM" + String.format("%.2f", session.agreedPrice) + "/hr");
            disableNegotiationUI();
        } else if (session.isPendingStudent()) {
            latestCounter = session.agreedPrice;
            offerTextField.setText(String.format("%.2f", latestCounter));
            statusLabel.setText("Tutor countered · Your turn");
            counterOfferLabel.setText("Tutor Counter-Offer: RM" + String.format("%.2f", latestCounter) + "/hr");
            offerTextField.setDisable(false);
            makeOfferBtn.setDisable(false);
            acceptCounterBtn.setDisable(false);
        } else {
            statusLabel.setText("Ready to make an offer");
            counterOfferLabel.setText("Tutor Counter-Offer: None yet");
            offerTextField.setDisable(false);
            makeOfferBtn.setDisable(false);
            acceptCounterBtn.setDisable(true);
        }

        // Conversation view: show the chat so far + what happens next.
        updateConversationView();
    }

    // Bug 2: refreshes the chat-style negotiation log and the
    // "what happens next" guide so the student always knows the state.
    private void updateConversationView() {
        if (chatArea != null && session != null) {
            chatArea.setText(session.getChatLog());
            // Scroll to the latest message.
            chatArea.setScrollTop(Double.MAX_VALUE);
        }
        if (nextStepLabel != null && session != null) {
            nextStepLabel.setText("What happens next: " + session.getNextStepGuide(true));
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

        // Bug 3: fill the FB-style profile grid (aligned label/value rows).
        String tier = (t instanceof GoldTutor) ? "GOLD TUTOR (max RM15/hr)"
                                             : "STANDARD TUTOR (max RM10/hr)";
        profileTitleLabel.setText("Tutor Profile: " + t.name + " (" + t.userId + ")");

        if (pTierLabel != null) {
            pTierLabel.setText(tier);
            pQualLabel.setText(t.diagnosticScore + "/20 diagnostic score"
                    + (t.diagnosticScore >= 18 ? " - top tier!" : ""));
            pCourseLabel.setText(t.courseCode);
            pModeLabel.setText(tutorMode);
            pRateLabel.setText("RM" + String.format("%.2f", t.hourlyRate) + "/hr"
                    + (t.hourlyRate <= student.budget
                        ? " (within your RM" + String.format("%.0f", student.budget) + " budget)"
                        : " (above your RM" + String.format("%.0f", student.budget) + " budget!)"));
            pRatingLabel.setText(String.format("%.1f", t.getAverageRating()) + "/5 from "
                    + t.ratingCount + " review(s)");
        }

        // Written reviews go into the reviews-only label below the grid.
        StringBuilder sb = new StringBuilder();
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
                        sb.append("\"").append(parts[3]).append("\"  -  ")
                          .append(parts[2]).append("/5 stars (session ").append(parts[4]).append(")\n");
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
            // Add the offer to the conversation log.
            session.logStudentOffer(student, offer, hrs);

            statusLabel.setText("Offer sent · Waiting for reply");
            counterOfferLabel.setText("Your Offer: RM" + String.format("%.2f", offer) + "/hr");
            disableNegotiationUI();
            updateConversationView();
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
        // Add the acceptance to the conversation log.
        session.logStudentAccept(student);
        String tutorMode = (selectedTutor.teachingMode == null || selectedTutor.teachingMode.isEmpty())
                ? "Online" : selectedTutor.teachingMode;
        statusLabel.setText("Accepted · Total: RM" + String.format("%.2f", session.getTotalCost()));
        counterOfferLabel.setText("Deal locked at RM" + String.format("%.2f", latestCounter) + "/hr!"
                + "\nTutor Contact (" + selectedTutor.name + "): " + selectedTutor.contact + " [" + tutorMode + "]");
        disableNegotiationUI();
        updateConversationView();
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

    /** Keeps a simple cost preview in sync with the student's inputs. */
    private void updateEstimate() {
        if (estimateLabel == null || selectedTutor == null) {
            return;
        }

        int hours;
        try {
            hours = Integer.parseInt(hoursTextField.getText().trim());
            if (hours <= 0) {
                estimateLabel.setText("Enter at least 1 hour to preview your session total.");
                return;
            }
        } catch (Exception ex) {
            estimateLabel.setText("Enter a valid number of hours to preview your session total.");
            return;
        }

        double rate = selectedTutor.hourlyRate;
        String typedOffer = offerTextField.getText().trim();
        if (!typedOffer.isEmpty()) {
            try {
                rate = Double.parseDouble(typedOffer);
                if (rate <= 0) {
                    estimateLabel.setText("Enter an hourly offer greater than RM0.00.");
                    return;
                }
            } catch (NumberFormatException ex) {
                estimateLabel.setText("Enter a valid RM amount to preview your session total.");
                return;
            }
        }

        double total = rate * hours;
        String rateSource = typedOffer.isEmpty() ? "asking rate" : "entered rate";
        if (rate > selectedTutor.getMaxAllowedRate()) {
            estimateLabel.setText("RM" + String.format("%.2f", total) + " estimated total  ·  "
                    + String.format("RM%.2f/hr", rate) + " is above this tutor's tier cap of "
                    + String.format("RM%.2f/hr", selectedTutor.getMaxAllowedRate()) + ".");
        } else if (rate > student.budget) {
            estimateLabel.setText("RM" + String.format("%.2f", total) + " estimated total  ·  "
                    + String.format("RM%.2f/hr", rate) + " is above your "
                    + String.format("RM%.2f/hr", student.budget) + " budget.");
        } else {
            estimateLabel.setText("RM" + String.format("%.2f", total) + " estimated total  ·  "
                    + String.format("RM%.2f/hr", rate) + " × " + hours + " hour(s) (" + rateSource + ").");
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