package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextArea;

// Transaction History page - works for BOTH roles.
// Shows EVERY session belonging to the logged-in user, in any status:
//   ACCEPTED / COMPLETED (done deals),
//   PENDING_TUTOR / PENDING_STUDENT (still negotiating),
//   CANCELLED (failed negotiations).
// The user can filter by status, preview a session, and download its
// receipt as receipt_XXXX.txt. A full summary can also be exported
// to report.txt.
public class ReportPageController {

    @FXML private ComboBox<String> statusFilterBox;
    @FXML private ComboBox<String> historyComboBox;
    @FXML private Button downloadReceiptBtn;
    @FXML private Button exportSummaryBtn;
    @FXML private Label historyHintLabel;
    @FXML private Label sessionDetailLabel;
    @FXML private Label receiptPreviewTitleLabel;
    @FXML private TextArea receiptPreviewArea;
    @FXML private Label receiptResultLabel;

    private User user;
    private FileManager fileManager;
    private Session[] sessions;
    private int sessionCount;
    private User[] users;
    private int userCount;
    private MainMenuController mainMenu;

    private boolean isStudent;
    // Plain arrays are used to comply with the project coding restrictions.
    // Separate counters track how many session references are currently stored.
    private Session[] mySessions = new Session[100];
    private int mySessionCount = 0;
    private Session[] shownSessions = new Session[100];
    private int shownSessionCount = 0;
    private Session selectedHistorySession;
    
    // EduBuddy mascot - offers the AI Growth Advisor for students.
    private final AIHelper aiHelper = new AIHelper();
    private EduBuddy buddy;


    public void initData(User u, User[] allUsers, int uCount, FileManager fm,
                         Session[] allSessions, int count, MainMenuController menu) {
        user = u;
        users = allUsers;
        userCount = uCount;
        fileManager = fm;
        sessions = allSessions;
        sessionCount = count;
        mainMenu = menu;
        isStudent = (u instanceof Student);

        // Filter choices for the transaction list.
        statusFilterBox.getItems().clear();
        statusFilterBox.getItems().addAll(
                "All statuses", "COMPLETED", "ACCEPTED",
                "PENDING (negotiating)", "CANCELLED");
        statusFilterBox.getSelectionModel().selectFirst();

        
        // EduBuddy mascot: students get the AI Growth & Next-Step Advisor.
        if (statusFilterBox.getParent() != null && buddy == null) {
            javafx.scene.Parent page = statusFilterBox.getParent().getParent();
            if (page instanceof VBox) {
                buddy = new EduBuddy("Hi, I'm EduBuddy. Review your sessions below and I can help you plan your next learning step.");
                if (isStudent) {
                    Student s = (Student) u;
                    if (s.test2score > 0) {
                        buddy.setAction("Check my learning progress", () ->
                                aiHelper.generateGrowthAdvice(s));
                    } else {
                        buddy.say("Take Post-Test 2 first, then I'll tell you if you're exam-ready!");
                    }
                }
                ((VBox) page).getChildren().add(buddy);
            }
        }
        loadMySessions();
        applyFilter();
    }

    // Collects every session of the logged-in user (any status).
    private void loadMySessions() {
        mySessions = new Session[sessions == null ? 100 : sessions.length];
        mySessionCount = 0;
        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            boolean mine = (isStudent && se.student != null && se.student.userId.equals(user.userId))
                    || (!isStudent && se.tutor != null && se.tutor.userId.equals(user.userId));
            if (mine && mySessionCount < mySessions.length) {
                mySessions[mySessionCount] = se;
                mySessionCount++;
            }
        }
    }

    // Applies the status filter and refills the combo box.
    private void applyFilter() {
        shownSessions = new Session[mySessions.length];
        shownSessionCount = 0;
        selectedHistorySession = null;
        downloadReceiptBtn.setDisable(true);
        receiptPreviewArea.setVisible(false);
        receiptPreviewArea.setManaged(false);
        receiptPreviewTitleLabel.setVisible(false);
        receiptPreviewTitleLabel.setManaged(false);
        historyComboBox.getItems().clear();

        String filter = statusFilterBox.getValue();
        boolean filterPending = filter != null && filter.startsWith("PENDING");

        for (int i = 0; i < mySessionCount; i++) {
            Session se = mySessions[i];
            boolean keep;
            if (filter == null || filter.equals("All statuses")) {
                keep = true;
            } else if (filterPending) {
                keep = se.isPendingTutor() || se.isPendingStudent();
            } else {
                keep = se.status.equals(filter);
            }
            if (keep && shownSessionCount < shownSessions.length) {
                shownSessions[shownSessionCount] = se;
                shownSessionCount++;
                historyComboBox.getItems().add(describe(se));
            }
        }

        if (shownSessionCount == 0) {
            String selectedFilter = (filter == null) ? "All statuses" : filter;
            historyComboBox.setPromptText(selectedFilter.equals("All statuses")
                    ? "No sessions yet - negotiate to create one"
                    : "No sessions with this status");
            downloadReceiptBtn.setDisable(true);
            receiptPreviewArea.setVisible(false);
            receiptPreviewArea.setManaged(false);
            receiptPreviewTitleLabel.setVisible(false);
            receiptPreviewTitleLabel.setManaged(false);
            sessionDetailLabel.setText("");
        }
        receiptResultLabel.setText("");
    }

    // One-line description of a session for the combo box.
    private String describe(Session se) {
        String otherSide;
        if (isStudent && se.tutor != null) {
            otherSide = "Tutor: " + se.tutor.name;
        } else if (se.student != null) {
            otherSide = "Student: " + se.student.name;
        } else {
            otherSide = "-";
        }
        // Friendly status text.
        String status = se.status;
        if (se.isPendingTutor()) {
            status = "NEGOTIATING (waiting for tutor)";
        } else if (se.isPendingStudent()) {
            status = "NEGOTIATING (waiting for you)";
        }
        return se.sessionId + " | " + status + " | " + otherSide
                + " | RM" + se.agreedPrice + "/hr x " + se.hours + "h";
    }

    @FXML
    public void handleFilterChanged(ActionEvent event) {
        applyFilter();
    }

    @FXML
    public void handleHistorySelected(ActionEvent event) {
        int index = historyComboBox.getSelectionModel().getSelectedIndex();
        selectedHistorySession = null;
        if (index >= 0 && index < shownSessionCount) {
            selectedHistorySession = shownSessions[index];
        }

        if (selectedHistorySession != null) {
            sessionDetailLabel.setText(selectedHistorySession.getSessionSummary());
            receiptPreviewTitleLabel.setVisible(true);
            receiptPreviewTitleLabel.setManaged(true);
            receiptPreviewArea.setVisible(true);
            receiptPreviewArea.setManaged(true);
            receiptPreviewArea.setText(fileManager.buildReceiptText(selectedHistorySession));
            downloadReceiptBtn.setDisable(false);
            receiptResultLabel.setText("");
        }
    }

    @FXML
    public void handleDownloadReceipt(ActionEvent event) {
        if (selectedHistorySession == null) {
            return;
        }
        String fileName = fileManager.exportSessionReceipt(selectedHistorySession);
        if (fileName != null) {
            receiptResultLabel.setText("Receipt saved as \"" + fileName
                    + "\" in the project folder. Both you and your "
                    + (isStudent ? "tutor" : "student")
                    + " can open the same record.");
            mainMenu.showAlert("Receipt Downloaded",
                    "Saved to: " + fileName
                    + "\nIt records the tutor, student, price, Test 1, Test 2 and rating.");
        } else {
            mainMenu.showAlert("Error", "Could not write the receipt file.");
        }
    }

    // Writes the full summary (all users' improvements, ratings, sessions).
    @FXML
    public void handleExportSummary(ActionEvent event) {
        fileManager.exportReport(users, userCount, sessions, sessionCount);
        mainMenu.showAlert("Summary Exported",
                "The summary was saved to report.txt.");
    }
}