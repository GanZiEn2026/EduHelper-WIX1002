package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

// Report page: history + receipts for BOTH roles.
//   - Overall summary (report.txt): every student's score improvement
//     and every tutor's average rating. Can be exported and viewed.
//   - Session records: ALL sessions of the logged-in user, each one
//     downloadable as a receipt (receipt_XXXX.txt) recording the tutor,
//     student, price, Test 1, Test 2, improvement and rating.
public class ReportPageController {

    @FXML private Button exportSummaryBtn;
    @FXML private Button viewSummaryBtn;
    @FXML private TextArea summaryArea;
    @FXML private Label summaryLabel;

    @FXML private ComboBox<String> historyComboBox;
    @FXML private Button downloadReceiptBtn;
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
    private java.util.ArrayList<Session> historySessions = new java.util.ArrayList<>();
    private Session selectedHistorySession;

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

        setupHistorySection();
    }

    // ---------- OVERALL SUMMARY ----------

    @FXML
    public void handleExportSummary(ActionEvent event) {
        fileManager.exportReport(users, userCount, sessions, sessionCount);
        mainMenu.showAlert("Report Exported",
                "The summary was saved to report.txt:\n"
                + "students' score improvements and tutors' ratings.");
        // Show it right away so the user sees what was written.
        handleViewSummary(event);
    }

    @FXML
    public void handleViewSummary(ActionEvent event) {
        // Read the summary text that exportReport builds (without rewriting).
        summaryArea.setVisible(true);
        summaryArea.setManaged(true);
        summaryArea.setText(buildSummaryText());
    }

    // Rebuilds the same content exportReport writes, for on-screen viewing.
    private String buildSummaryText() {
        StringBuilder sb = new StringBuilder();
        sb.append("===== EduHelper Summary Report =====\n\n");
        sb.append("--- Students ---\n");
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                Student s = (Student) users[i];
                sb.append(s.name).append(" (").append(s.userId).append(") : ")
                  .append("Pre-Test ").append(s.test1score).append("/5, Post-Test ")
                  .append(s.test2score).append("/5, Improvement ")
                  .append(s.test2score - s.test1score).append("\n");
            }
        }
        sb.append("\n--- Tutors ---\n");
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                Tutor t = (Tutor) users[i];
                sb.append(t.name).append(" (").append(t.userId).append(") : ")
                  .append("Average rating ").append(t.getAverageRating()).append("/5 from ")
                  .append(t.ratingCount).append(" rating(s)\n");
            }
        }
        sb.append("\n--- Sessions ---\n");
        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            sb.append(se.sessionId).append(" : ").append(se.status)
              .append(" | Total cost RM").append(se.getTotalCost())
              .append(" | Score improvement ").append(se.getScoreImprovement()).append("\n");
        }
        return sb.toString();
    }

    // ---------- SESSION HISTORY + RECEIPTS ----------

    // Lists EVERY session of the logged-in user (any status).
    private void setupHistorySection() {
        historySessions.clear();
        historyComboBox.getItems().clear();

        for (int i = 0; i < sessionCount; i++) {
            Session se = sessions[i];
            boolean mine = (isStudent && se.student == user)
                    || (!isStudent && se.tutor == user);
            if (mine) {
                historySessions.add(se);
                String otherSide;
                if (isStudent && se.tutor != null) {
                    otherSide = "Tutor: " + se.tutor.name;
                } else if (se.student != null) {
                    otherSide = "Student: " + se.student.name;
                } else {
                    otherSide = "-";
                }
                historyComboBox.getItems().add(se.sessionId + " | " + se.status
                        + " | " + otherSide
                        + " | RM" + se.agreedPrice + "/hr x " + se.hours + "h");
            }
        }

        if (historyComboBox.getItems().isEmpty()) {
            historyComboBox.setPromptText("No sessions yet - negotiate to create one");
            downloadReceiptBtn.setDisable(true);
        }
        receiptResultLabel.setText("");
    }

    @FXML
    public void handleHistorySelected(ActionEvent event) {
        int index = historyComboBox.getSelectionModel().getSelectedIndex();
        selectedHistorySession = null;
        if (index >= 0 && index < historySessions.size()) {
            selectedHistorySession = historySessions.get(index);
        }

        if (selectedHistorySession != null) {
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
}