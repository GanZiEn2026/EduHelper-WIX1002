package eduhelper.wix1002;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextField;

public class TutorRequestsController {

    @FXML private ComboBox<String> requestComboBox;
    @FXML private Label studentInfoLabel;
    @FXML private Label offerDetailsLabel;
    @FXML private Label statusLabel;
    @FXML private TextField counterOfferField;
    @FXML private Button sendCounterBtn;
    @FXML private Button acceptOfferBtn;
    @FXML private Button rejectOfferBtn;
    @FXML private javafx.scene.control.Label contactTitleLabel;
    @FXML private javafx.scene.control.Label contactLabel;
    @FXML private javafx.scene.control.TextArea chatArea;
    @FXML private javafx.scene.control.Label nextStepLabel;

    private final AIHelper aiHelper = new AIHelper();

    private Tutor tutor;
    private User[] allUsers;
    private int allUserCount;
    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;

    // EduBuddy mascot - announces each request with a friendly voice.
    private final EduBuddy buddy = new EduBuddy(
            "Hi, I'm EduBuddy. Select a request and I'll summarise the key details for you.");

    private Session[] tutorRequests;
    private int requestCount = 0;
    private Session selectedSession;

    public void initData(Tutor t, FileManager fm, Session[] allSessions, int count) {
        initData(t, null, 0, fm, allSessions, count);
    }

    public void initData(Tutor t, User[] users, int userCount, FileManager fm, Session[] allSessions, int count) {
        this.tutor = t;
        this.allUsers = users;
        this.allUserCount = userCount;
        this.fileManager = fm;
        this.sessions = allSessions;
        this.sessionCount = count;

        if (studentInfoLabel != null) {
            studentInfoLabel.setWrapText(true);
        }

        // Drop EduBuddy into the page (last child of the VBox).
        if (requestComboBox != null && buddy.getParent() == null) {
            javafx.scene.Parent page = requestComboBox.getParent();
            while (page != null && !(page instanceof VBox)) {
                page = page.getParent();
            }
            if (page instanceof VBox) {
                ((VBox) page).getChildren().add(buddy);
                buddy.setAction("Prepare practice exercises", () -> {
                    if (selectedSession == null || selectedSession.student == null) {
                        return "Select a student request first, then I can prepare a few practice activities.";
                    }
                    Student student = selectedSession.student;
                    String course = (student.courseCode == null || student.courseCode.isEmpty())
                            ? "WIX1002" : student.courseCode;
                    String topic = (student.topic == null || student.topic.isEmpty())
                            ? "General Java" : student.topic;
                    String weakness = (student.userId.equals(AppContext.lastWeaknessStudentId)
                            && AppContext.lastWeaknessSummary != null
                            && !AppContext.lastWeaknessSummary.isEmpty())
                            ? AppContext.lastWeaknessSummary
                            : "The student's Pre-Test score was " + student.test1score
                                    + "/5. Focus on the topic " + topic + " and include short hints.";
                    return aiHelper.generateSessionPrep(course, topic, weakness);
                });
            }
        }

        refreshRequestList();
    }

    private void reloadSessionsFromDisk() {
        if (this.fileManager != null && this.sessions != null && this.allUsers != null) {
            this.sessionCount = this.fileManager.loadSessions(this.sessions, this.allUsers, this.allUserCount);
        }
    }

    private void refreshRequestList() {
        reloadSessionsFromDisk();

        String previousSessionId = (selectedSession != null) ? selectedSession.sessionId : null;
        tutorRequests = new Session[sessionCount];
        requestCount = 0;
        requestComboBox.getItems().clear();

        int selectedIdx = 0;
        for (int i = 0; i < sessionCount; i++) {
            Session s = sessions[i];
            if (s.tutor != null && s.tutor.userId.equals(tutor.userId)
                    && (s.isPendingTutor() || s.isPendingStudent() || s.status.equals("ACCEPTED"))) {
                if (previousSessionId != null && previousSessionId.equals(s.sessionId)) {
                    selectedIdx = requestCount;
                }
                tutorRequests[requestCount] = s;
                requestCount++;

                String turnTag;
                if (s.status.equals("ACCEPTED")) {
                    turnTag = "[ACCEPTED]";
                } else if (s.isPendingTutor()) {
                    turnTag = "[Action Needed]";
                } else {
                    turnTag = "[Waiting on Student]";
                }
                requestComboBox.getItems().add(
                    turnTag + " " + s.sessionId + " - " + s.student.name + " (RM" + s.agreedPrice + "/hr)"
                );
            }
        }

        if (requestCount > 0) {
            requestComboBox.getSelectionModel().select(selectedIdx);
            displaySession(tutorRequests[selectedIdx]);
        } else {
            studentInfoLabel.setText("No active student requests right now.");
            offerDetailsLabel.setText("-");
            statusLabel.setText("Status: IDLE");
            disableButtons();
        }
    }

    @FXML
    public void handleRequestSelected(ActionEvent event) {
        reloadSessionsFromDisk();
        int index = requestComboBox.getSelectionModel().getSelectedIndex();
        if (index >= 0 && index < requestCount) {
            displaySession(tutorRequests[index]);
        }
    }

    private void displaySession(Session s) {
        this.selectedSession = s;
        Student st = s.student;
        String studentMode = (st.teachingMode == null || st.teachingMode.isEmpty()) ? "Online" : st.teachingMode;

        // EduBuddy announces the request in a friendly voice.
        if (buddy != null) {
            if (s.isPendingTutor()) {
                buddy.mood("(o_o)!");
                buddy.say(st.name + " needs your help with '" + st.topic
                        + "' and offered RM" + String.format("%.2f", s.agreedPrice)
                        + "/hr - your turn to reply!");
            } else {
                buddy.mood("( ^_^ )");
                buddy.say("Waiting on " + st.name + " to answer your RM"
                        + String.format("%.2f", s.agreedPrice) + "/hr counter-offer.");
            }
        }

        String baseStudentInfo = "Student: " + st.name + " (" + st.userId + ") | Course: "
                + st.courseCode + " - " + st.topic + " | Mode: " + studentMode
                + " | Pre-Test: " + st.test1score + "/5";

        if (AppContext.lastWeaknessSummary != null
                && st.userId.equals(AppContext.lastWeaknessStudentId)) {
            studentInfoLabel.setText(baseStudentInfo + "\n\n" + AppContext.lastWeaknessSummary);
        } else {
            studentInfoLabel.setText(baseStudentInfo + "\n\nGenerating AI session prep...");
            String course = (st.courseCode == null || st.courseCode.isEmpty()) ? "WIX1002" : st.courseCode;
            String topic = (st.topic == null || st.topic.isEmpty()) ? "General Java" : st.topic;

            Task<String> prepTask = new Task<>() {
                @Override
                protected String call() {
                    return aiHelper.generateSessionPrep(
                            course, topic, "Preferred mode: " + studentMode + ". Student scored " + st.test1score + "/5 on Pre-Test 1.");
                }
            };
            prepTask.setOnSucceeded(e -> {
                if (this.selectedSession == s) {
                    studentInfoLabel.setText(baseStudentInfo + "\n\nAI Session Prep:\n" + prepTask.getValue());
                }
            });
            new Thread(prepTask).start();
        }

        offerDetailsLabel.setText("Current Offer: RM" + String.format("%.2f", s.agreedPrice) + "/hr | Hours: " + s.hours + " | Rounds Left: " + s.getRoundsLeft());

        // Step 7: once the deal is ACCEPTED, both contacts and preferred modes appear here.
        if (s.status.equals("ACCEPTED")) {
            String tutorMode = (tutor.teachingMode == null || tutor.teachingMode.isEmpty()) ? "Online" : tutor.teachingMode;
            contactTitleLabel.setText("Contacts (deal accepted - arrange your " + studentMode + " class):");
            contactLabel.setText("Student  " + st.name + " (" + st.userId + "): " + st.contact + " [" + studentMode + "]"
                    + "\nYou      " + tutor.name + " (" + tutor.userId + "): " + tutor.contact + " [" + tutorMode + "]");
        } else {
            contactTitleLabel.setText("");
            contactLabel.setText("");
        }

        if (s.status.equals("ACCEPTED")) {
            statusLabel.setText("Status: Deal Accepted");
            disableButtons();
        } else if (s.isPendingTutor()) {
            statusLabel.setText("Status: Student made an offer (Your Turn)");
            counterOfferField.setDisable(false);
            sendCounterBtn.setDisable(false);
            acceptOfferBtn.setDisable(false);
            rejectOfferBtn.setDisable(false);
        } else {
            statusLabel.setText("Status: Waiting for Student to respond to your RM" + String.format("%.2f", s.agreedPrice) + "/hr counter");
            disableButtons();
        }

        // Conversation view (bug 2): chat log + next-step guide for the tutor.
        if (chatArea != null) {
            chatArea.setText(s.getChatLog());
            chatArea.setScrollTop(Double.MAX_VALUE);
        }
        if (nextStepLabel != null) {
            nextStepLabel.setText("What happens next: " + s.getNextStepGuide(false));
        }
    }

    @FXML
    public void handleAcceptOffer(ActionEvent event) {
        if (selectedSession == null) return;
        selectedSession.acceptSession(selectedSession.agreedPrice, selectedSession.hours);
        // Add the acceptance to the conversation log.
        selectedSession.logTutorAccept(tutor);
        fileManager.saveSessions(sessions, sessionCount);

        showAlert(Alert.AlertType.INFORMATION, "Deal Accepted",
                "Session " + selectedSession.sessionId + " confirmed at RM" + selectedSession.agreedPrice + "/hr!\n\n"
                + "Next: check the student's contact below and arrange your class.\n"
                + "The student will take Test 2 after your session.");
        displaySession(selectedSession);
    }

    @FXML
    public void handleSendCounter(ActionEvent event) {
        if (selectedSession == null) return;
        try {
            double counter = Double.parseDouble(counterOfferField.getText().trim());
            if (counter <= 0 || counter > tutor.getMaxAllowedRate()) {
                showAlert(Alert.AlertType.WARNING, "Invalid Rate",
                        "Counter-offer must be between RM1 and your max rate RM" + tutor.getMaxAllowedRate() + "/hr.");
                return;
            }

            int nextRoundsLeft = selectedSession.getRoundsLeft() - 1;
            selectedSession.sendCounterToStudent(counter, nextRoundsLeft);
            // Add the counter to the conversation log.
            selectedSession.logTutorCounter(tutor, counter);
            fileManager.saveSessions(sessions, sessionCount);

            if (selectedSession.status.equals("CANCELLED")) {
                showAlert(Alert.AlertType.INFORMATION, "Negotiation Ended", "Max rounds reached. Session cancelled.");
            } else {
                showAlert(Alert.AlertType.INFORMATION, "Counter Sent",
                        "Sent counter-offer of RM" + counter + "/hr to student.\n\n"
                        + "Next: wait for the student to respond - you will see\n"
                        + "their answer the next time you open this page.");
            }
            counterOfferField.clear();
            refreshRequestList();

        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Invalid Input", "Please enter a valid number for your counter-offer.");
        }
    }

    @FXML
    public void handleRejectOffer(ActionEvent event) {
        if (selectedSession == null) return;
        selectedSession.cancelSession();
        // Add the decline to the conversation log.
        selectedSession.logTutorDecline(tutor);
        fileManager.saveSessions(sessions, sessionCount);

        showAlert(Alert.AlertType.INFORMATION, "Request Declined",
                "Session " + selectedSession.sessionId + " has been cancelled.\n"
                + "The student can send a new offer to another tutor.");
        refreshRequestList();
    }

    private void disableButtons() {
        counterOfferField.setDisable(true);
        sendCounterBtn.setDisable(true);
        acceptOfferBtn.setDisable(true);
        rejectOfferBtn.setDisable(true);
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}