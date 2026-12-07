package eduhelper.wix1002;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class DashboardHomeController {

    @FXML private Label welcomeLabel;
    @FXML private Label roleSubtitleLabel;
    @FXML private Label statusHeaderLabel;
    @FXML private Label stepTitleLabel;
    @FXML private Label testStatusLabel;
    @FXML private Button startTestBtn;

    @FXML private Label negotiateDescLabel;
    @FXML private Button negotiateCardBtn;

    private MainMenuController mainController;

    public void initData(MainMenuController mainController, User user, int totalSessions) {
        this.mainController = mainController;
        welcomeLabel.setText("Welcome back, " + user.name + "!");

        if (user instanceof Student) {
            Student s = (Student) user;
            roleSubtitleLabel.setText("Student Account (" + s.userId + ") • Total System Sessions: " + totalSessions);
            negotiateDescLabel.setText("Browse verified WIX1002 tutors and negotiate hourly rates.");

            if (s.test1score > 0) {
                statusHeaderLabel.setText("Ready for Peer Tutoring");
                stepTitleLabel.setText("Pre-Test Completed (Score: " + s.test1score + "/5)");
                testStatusLabel.setText("Tutor matching is unlocked! You can also take post-tests in Test / Diagnostic.");
                startTestBtn.setText("View Tests");
                negotiateCardBtn.setDisable(false);
            } else {
                statusHeaderLabel.setText("Action Required");
                stepTitleLabel.setText("Step 1: Take Diagnostic Test 1 (5 Questions)");
                testStatusLabel.setText("Complete Test 1 to record your baseline score and unlock Match & Negotiate.");
                startTestBtn.setText("Take Test 1");
                negotiateCardBtn.setDisable(true);
            }

        } else if (user instanceof Tutor) {
            Tutor t = (Tutor) user;
            boolean verified = t.diagnosticScore >= Tutor.passMark;
            String tierName = t.getClass().getSimpleName(); // e.g., StandardTutor or GoldTutor

            roleSubtitleLabel.setText("Tutor Account (" + t.userId + " • " + tierName + ")");
            negotiateDescLabel.setText("Review incoming student requests and negotiate tutoring slots.");
            negotiateCardBtn.setDisable(false); // Kept clickable like your sidebar so alert triggers if unverified

            if (verified) {
                statusHeaderLabel.setText("Verified Tutor Status");
                stepTitleLabel.setText("Diagnostic Passed (" + t.diagnosticScore + "/20)");
                testStatusLabel.setText("You are verified to accept students. Score 18+ anytime to upgrade to Gold Tutor (max RM15/hr).");
                startTestBtn.setText("Retake Diagnostic");
            } else {
                statusHeaderLabel.setText("Verification Pending");
                stepTitleLabel.setText("Pass the 20-Question Tutor Diagnostic (Min 16/20)");
                testStatusLabel.setText("16+ unlocks Standard Tutor (max RM10/hr). 18+ unlocks Gold Tutor (max RM15/hr).");
                startTestBtn.setText("Start Diagnostic");
            }
        }
    }

    @FXML
    private void handleStartTest() {
        if (mainController != null) mainController.openDiagnosisTest(null);
    }

    @FXML
    private void handleOpenProfile() {
        if (mainController != null) mainController.openProfile(null);
    }

    @FXML
    private void handleOpenNegotiate() {
        if (mainController != null) mainController.openTutorNegotiation(null);
    }

    @FXML
    private void handleOpenReviews() {
        if (mainController != null) mainController.openReviewPage(null);
    }
}
