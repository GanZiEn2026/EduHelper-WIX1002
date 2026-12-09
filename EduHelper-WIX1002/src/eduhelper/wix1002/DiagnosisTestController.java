package eduhelper.wix1002;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;

public class DiagnosisTestController {

    // Available courses - both roles must choose one before the test.
    private static final String[] AVAILABLE_COURSES = {"WIX1002"};

    @FXML private javafx.scene.control.ChoiceBox<String> courseChoiceBox;
    @FXML private javafx.scene.control.Label courseErrorLabel;
    @FXML private BorderPane startPane;
    @FXML private BorderPane quizPane;

    // Start Screen Controls
    @FXML private Label titleLabel;
    @FXML private Label historyLabel;
    @FXML private Button startButton;
    @FXML private Label weaknessLabel;

    // Quiz Screen Controls
    @FXML private Label questionLabel;
    @FXML private RadioButton option1;
    @FXML private RadioButton option2;
    @FXML private RadioButton option3;
    @FXML private RadioButton option4;
    @FXML private ToggleGroup optionsGroup;
    @FXML private Button nextButton;
    @FXML private Label progressLabel;
    @FXML private ProgressBar quizProgressBar;
    @FXML private javafx.scene.control.Label timerLabel;

    // Data & Session State
    private final AIHelper aiHelper = new AIHelper();
    private User currentUser = createDefaultStudent();
    private User[] users;
    private int userCount;
    private FileManager fileManager;
    private MainMenuController mainMenu;

    private Question[] quizQuestions;
    private char[] userAnswers;

    private final int[] attemptScores = new int[10];
    private int attemptCount = 0;

    private RadioButton[] optionButtons;
    private int currentIndex = 0;
    private int score = 0;
    // True once this page session has graded one attempt (used to stop
    // students from retaking Test 1).
    private boolean sTest1Finished = false;
    
    // Per-question countdown (tutor diagnostic only). 30s for BASIC,
    // 45s for HARD questions. When it hits 0 the question is answered
    // with '-' (counts as wrong). Student tests have no timer.
    private javafx.animation.Timeline countdown;
    private int secondsLeft = 0;
    private boolean[] timedOut = new boolean[20];
    private char[] recordedAnswers = new char[20];

    public void initData(User user, User[] users, int userCount, FileManager fileManager,
                         MainMenuController menu) {
        if (user != null) {
            this.currentUser = user;
        }
        this.users = users;
        this.userCount = userCount;
        this.fileManager = fileManager;
        this.mainMenu = menu;
        configureForRole();
    }

    // Kept for backwards compatibility if called directly
    public void setStudent(Student student) {
        if (student != null) {
            this.currentUser = student;
            configureForRole();
        }
    }

    private static Student createDefaultStudent() {
        Student s = new Student("S001", "Student", "", "");
        s.setCourseCode("WIX1002");
        s.setSubject("Computer Science");
        s.setTopic("General");
        return s;
    }

    @FXML
    public void initialize() {
        optionButtons = new RadioButton[]{option1, option2, option3, option4};

        startPane.setVisible(true);
        quizPane.setVisible(false);

        questionLabel.setWrapText(true);
        questionLabel.setMinHeight(Region.USE_PREF_SIZE);
        questionLabel.setPrefHeight(Region.USE_COMPUTED_SIZE);
        questionLabel.setMaxHeight(Double.MAX_VALUE);

        if (weaknessLabel != null) {
            weaknessLabel.setWrapText(true);
            weaknessLabel.setMinHeight(Region.USE_PREF_SIZE);
        }

        // Fill the course ChoiceBox (step 3 of the flow: choose course BEFORE the test).
        if (courseChoiceBox != null) {
            courseChoiceBox.getItems().addAll(AVAILABLE_COURSES);
            courseChoiceBox.getSelectionModel().selectFirst();
        }
        if (courseErrorLabel != null) {
            courseErrorLabel.setText("");
        }

        configureForRole();
    }

    private void configureForRole() {
        if (currentUser instanceof Tutor) {
            Tutor t = (Tutor) currentUser;
            if (titleLabel != null) {
                titleLabel.setText("Tutor Qualification Test (20 Questions)");
            }
            // Full rules for becoming a tutor, shown before the test starts.
            historyLabel.setText(
                "RULES FOR BECOMING A TUTOR\n"
                + "The diagnostic test has 20 questions (16 BASIC + 4 HARD).\n"
                + "  - 16-17 correct: STANDARD TUTOR - charge up to RM10/hr\n"
                + "  - 18-20 correct: GOLD TUTOR     - charge up to RM15/hr\n"
                + "  - Below 16: not qualified (you cannot teach yet)\n\n"
                + "REDO POLICY: you may retake this test as many times as you want -\n"
                + "  - to try again after failing,\n"
                + "  - or to improve your score and upgrade from Standard to Gold Tutor.\n"
                + "Your newest score replaces the old one.");
            String status;
            if (t.diagnosticScore == 0) {
                status = "Status: NOT VERIFIED YET (score 0/20). Pass with 16+ to unlock Match & Negotiate and Reviews.";
            } else if (t.diagnosticScore >= 18) {
                status = "Current status: GOLD TUTOR (" + t.diagnosticScore + "/20). "
                        + "Retake anytime to try for a higher score.";
            } else if (t.diagnosticScore >= Tutor.passMark) {
                status = "Current status: STANDARD TUTOR (" + t.diagnosticScore + "/20). "
                        + "Retake anytime - 18+ upgrades you to Gold Tutor (RM15/hr).";
            } else {
                status = "Current status: NOT QUALIFIED (score " + t.diagnosticScore
                        + "/20). You may retake the test as many times as you want.";
            }
            weaknessLabel.setText(status);
        } else if (currentUser instanceof Student) {
            Student s = (Student) currentUser;
            //boolean takingPostTest = s.test1score > 0;
            // BUG FIX: use the flag, not the score, to know which test comes next.
            boolean takingPostTest = s.isTest1Done();
            if (titleLabel != null) {
                titleLabel.setText(takingPostTest ? "Post-Lesson Assessment (Test 2)" : "Baseline Assessment (Pre-Test 1)");
            }
            historyLabel.setText("Pre-Test 1: " + s.test1score + "/5  |  Post-Test 2: " + s.test2score + "/5");
            weaknessLabel.setText("Topic: " + (s.topic.isEmpty() ? "General" : s.topic)
                    + "\nComplete this 5-question test to record your score and generate an AI weakness analysis.");
        }
    }

    @FXML
    void startQuiz(ActionEvent event) {
        // NEW RULE for students: Test 1 (Pre-Test) can only be taken ONCE.
        // Test 2 (Post-Test) is only unlocked AFTER the student completes a
        // negotiation with a tutor (a session with status ACCEPTED or later).
        // Trying Test 2 early shows a friendly tips popup.
        if (currentUser instanceof Student) {
            Student s = (Student) currentUser;

            boolean hasSession = hasAcceptedSession(s);

            // Both tests done within this round - no more attempts.
            // (The round resets automatically when a session COMPLETES.)
            if (s.isTest1Done() && s.test2score > 0 && hasSession) {
                Alert done = new Alert(Alert.AlertType.INFORMATION,
                        "You have completed both Pre-Test 1 (" + s.test1score + "/5) "
                        + "and Post-Test 2 (" + s.test2score + "/5).\n\n"
                        + "This learning round is complete! Complete + rate the session\n"
                        + "in 'Sessions & Reviews' to reset your scores and start a\n"
                        + "fresh round with a new Test 1.");
                done.showAndWait();
                return;
            }

            // Test 1 taken but no ACCEPTED session yet -> Test 2 is blocked.
            if (s.isTest1Done() && !hasSession) {
                Alert wait = new Alert(Alert.AlertType.WARNING,
                        "EduBuddy says ( ^_^ )/: Test 2 comes AFTER your tutoring class!\n\n"
                        + "Your next steps:\n"
                        + "  1. Open 'Find a Tutor / Requests' and pick a tutor\n"
                        + "  2. Send an offer and agree on a price with them\n"
                        + "  3. Attend your tutoring session\n"
                        + "  4. Come back here and take Test 2 to measure how much you improved!\n\n"
                        + "That way we can show you exactly how much you learned ( ^_^ )b");
                wait.showAndWait();
                return;
            }
        }

        String chosenCourse = "WIX1002";
        if (courseChoiceBox != null && courseChoiceBox.getValue() != null && !courseChoiceBox.getValue().trim().isEmpty()) {
            chosenCourse = courseChoiceBox.getValue().trim().toUpperCase();
        }
        if (courseErrorLabel != null) {
            courseErrorLabel.setText("");
        }

        // Save the chosen course on the user right away.
        currentUser.setCourseCode(chosenCourse);
        if (currentUser instanceof Student) {
            Student s = (Student) currentUser;
            if (s.subject == null || s.subject.isEmpty()) {
                s.setSubject(chosenCourse);
            }
        }

        startButton.setDisable(true);
        startButton.setText("Generating Questions...");

        Task<Question[]> fetchTask = new Task<>() {
            @Override
            protected Question[] call() {
                String notes = "";
                try {
                    notes = aiHelper.readLectureNotes("lecture_notes.txt");
                } catch (AIServiceException ignored) {
                    // Proceed with empty notes so fallback questions can still load
                }
                String course = (currentUser.courseCode == null || currentUser.courseCode.isEmpty())
                        ? "WIX1002" : currentUser.courseCode;

                if (currentUser instanceof Tutor) {
                    // 20-question qualification test with offline fallback
                    return aiHelper.generateTutorDiagnosticTestWithFallback(notes, course);
                } else {
                    // 5-question topic test with offline fallback
                    Student s = (Student) currentUser;
                    String topic = (s.topic == null || s.topic.isEmpty()) ? "General Java" : s.topic;
                    return aiHelper.generateStudentTopicTestWithFallback(notes, course, topic, 5);
                }
            }
        };

        fetchTask.setOnSucceeded(e -> {
            quizQuestions = fetchTask.getValue();
            userAnswers = new char[quizQuestions.length];
            timedOut = new boolean[quizQuestions.length];
            recordedAnswers = new char[quizQuestions.length];
            currentIndex = 0;
            score = 0;

            startButton.setDisable(false);
            nextButton.setText(quizQuestions.length == 1 ? "Submit" : "Next Question →");
            nextButton.setDisable(false);
            for (RadioButton btn : optionButtons) {
                btn.setVisible(true);
            }

            startPane.setVisible(false);
            quizPane.setVisible(true);
            loadQuestion(currentIndex);
            progressLabel.setText("Question 1 of " + quizQuestions.length);
        });

        fetchTask.setOnFailed(e -> {
            startButton.setDisable(false);
            startButton.setText("Start Assessment");
            Throwable err = fetchTask.getException();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Failed to load AI questions: " + err.getMessage());
            alert.showAndWait();
        });

        new Thread(fetchTask).start();
    }

    // True if this student has at least one session that reached ACCEPTED
    // (or further, like COMPLETED). Test 2 is only allowed after that.
    private boolean hasAcceptedSession(Student s) {
        Session[] sessions = new Session[100];
        FileManager fm = (fileManager != null) ? fileManager : new FileManager();
        int count = fm.loadSessions(sessions, users, userCount);
        for (int i = 0; i < count; i++) {
            Session se = sessions[i];
            if (se.student != null && se.student.userId.equals(s.userId)
                    && (se.status.equals("ACCEPTED") || se.status.equals("COMPLETED"))) {
                return true;
            }
        }
        return false;
    }

    private void finishQuiz() {
        if (attemptCount < attemptScores.length) {
            attemptScores[attemptCount] = score;
            attemptCount++;
        }

        quizPane.setVisible(false);
        startPane.setVisible(true);
        if (quizProgressBar != null) {
            quizProgressBar.setProgress(1.0);
        }
        //startButton.setText("Retake Assessment");

        if (currentUser instanceof Tutor) {
            handleTutorCompletion();
            startButton.setText("Retake Assessment");   // tutors may retake anytime
        } else if (currentUser instanceof Student) {
            handleStudentCompletion();
            // NEW RULE: Test 1 cannot be retaken. The next attempt is Test 2
            // (taken after a completed session). Block retaking the Pre-Test.
            if (!sTest1Finished) {
                sTest1Finished = true;   // this attempt WAS Test 1 (or Test 2)
            }
            Student s = (Student) currentUser;
            if (s.test2score > 0) {
                // Both tests done - no more attempts.
                startButton.setText("All Tests Completed");
                startButton.setDisable(true);
            } else {
                startButton.setText("Take Post-Test 2 (after your session)");
            }

        }
    }

    private void handleTutorCompletion() {
        Tutor oldTutor = (Tutor) currentUser;
        try {
            // Re-evaluate tier (16-17 Standard, 18-20 Gold)
            Tutor updatedTutor = Tutor.createTutor(
                    oldTutor.userId, oldTutor.name, oldTutor.password, oldTutor.contact, score);
            updatedTutor.setCourseCode(oldTutor.courseCode);
            updatedTutor.setRatingData(oldTutor.ratingSum, oldTutor.ratingCount);

            // Cap existing hourly rate if tier changed (e.g. Gold -> Standard retake)
            double safeRate = Math.min(oldTutor.hourlyRate, updatedTutor.getMaxAllowedRate());
            updatedTutor.setCourseRate(safeRate);

            // Replace object in users[] array and persist to users.txt
            if (users != null) {
                for (int i = 0; i < userCount; i++) {
                    if (users[i] != null && users[i].userId.equals(oldTutor.userId)) {
                        users[i] = updatedTutor;
                        break;
                    }
                }
            }
            this.currentUser = updatedTutor;
            saveUsersToFile();

            String tier = (updatedTutor instanceof GoldTutor) ? "Gold Tutor" : "Standard Tutor";
            historyLabel.setText("Diagnostic Score: " + score + " / " + quizQuestions.length + " (" + tier + ")");
            boolean wasVerified = oldTutor.diagnosticScore >= Tutor.passMark;
            weaknessLabel.setText("Congratulations! You are now a " + tier
                    + " (Max hourly rate: RM" + updatedTutor.getMaxAllowedRate() + "/hr)."
                    + "\nMatch & Negotiate is now UNLOCKED - you can teach students."
                    + "\nYou can retake the test anytime to upgrade to Gold Tutor.");
            // Refresh the sidebar (diagnostic passed -> negotiation unlocked).
            if (mainMenu != null) {
                mainMenu.onTestFinished();
            }

        } catch (InvalidInputException e) {
            // Retake failed (below 16). The account is kept with its best
            // previous score - the tutor simply stays unverified and can retry.
            historyLabel.setText("Diagnostic Score: " + score + " / " + quizQuestions.length
                    + " (BELOW PASS MARK)");
            String keepNote;
            if (oldTutor.diagnosticScore >= Tutor.passMark) {
                keepNote = "Your previous score (" + oldTutor.diagnosticScore
                        + "/20) is kept - you are still verified and nothing was taken away.";
            } else {
                keepNote = "Your account is still pending verification (score 0/20).";
            }
            weaknessLabel.setText(e.getMessage()
                    + "\n" + keepNote
                    + "\nYou may retake the test as many times as you want.");
        }
    }

    private void handleStudentCompletion() {
        Student s = (Student) currentUser;

        /*// First score goes to Pre-Test 1; subsequent score updates Post-Test 2
        if (s.test1score == 0) {*/
        // test this attempt was. Before, a student scoring 0/5 on Test 1
        // would overwrite Test 1 again on the next attempt.
        // Test 1 = first attempt (flag not set). Test 2 = any later attempt,
        // and students may take Test 2 IMMEDIATELY after Test 1 (no need to
        // wait for a negotiation session first).
        if (!s.isTest1Done()) {
            // This attempt was Pre-Test 1.
            s.setTestScores(score, s.test2score);
        } else {
            s.setTestScores(s.test1score, score);
        }
        // Mark that Test 1 was TAKEN - this unlocks Match & Negotiate
        // even when the score is 0/5 (all answers wrong).
        s.markTest1Done();
        saveUsersToFile();
        
        // Previously this only happened after the AI summary returned, which
        // can take up to 45s (or fail) - leaving Match & Negotiate locked
        // even though the test was done.
        if (mainMenu != null) {
            mainMenu.onTestFinished();
        }


        int improvement = s.test2score - s.test1score;
        String improvementText = (s.test2score > 0)
                ? "  |  Improvement: " + (improvement >= 0 ? "+" + improvement : improvement)
                : "";
        historyLabel.setText("Pre-Test 1: " + s.test1score + "/5  |  Post-Test 2: " + s.test2score + "/5" + improvementText);

        if (weaknessLabel != null) {
            weaknessLabel.setText("Analyzing weaknesses with AI...");
        }

        Task<String> analysisTask = new Task<>() {
            @Override
            protected String call() throws Exception {
                String summary = aiHelper.generateWeaknessSummary(s, quizQuestions, userAnswers);
                String course = (s.courseCode == null || s.courseCode.isEmpty()) ? "WIX1002" : s.courseCode;
                String topic = (s.topic == null || s.topic.isEmpty()) ? "General Java" : s.topic;
                String prepExercises = aiHelper.generateSessionPrep(course, topic, summary);
                return summary + "\n\nAI Session Prep (For Tutor):\n" + prepExercises;
            }
        };

        analysisTask.setOnSucceeded(e -> {
            String summary = analysisTask.getValue();
            if (weaknessLabel != null) {
                weaknessLabel.setText(summary);
            }
            // Remember the summary so the tutor can read it during negotiation.
            AppContext.lastWeaknessStudentId = s.userId;
            AppContext.lastWeaknessSummary = summary;
            saveCompleteDiagnosisRecord("ai_log.txt", s, quizQuestions, userAnswers, score, summary);
            /*// Refresh the sidebar (Test 1 done -> negotiation unlocked).
            if (mainMenu != null) {
                mainMenu.onTestFinished();
            }*/
            });
            analysisTask.setOnFailed(e -> {
            Throwable err = analysisTask.getException();
            if (weaknessLabel != null) {
            weaknessLabel.setText("Could not generate AI analysis: " + err.getMessage()
                    + "\n(Your test score was still saved.)");
            }
            // Even if the AI is offline, the score counts - unlock negotiation.
            /*if (mainMenu != null) {
                mainMenu.onTestFinished();
            }*/
            });
            new Thread(analysisTask).start();
}
    private void saveUsersToFile() {
        if (fileManager != null && users != null) {
        fileManager.saveUsers(users, userCount);
        }
        }
    
    private void loadQuestion(int index) {
        optionsGroup.selectToggle(null);
        Question q = quizQuestions[index];
        if (quizProgressBar != null && quizQuestions.length > 0) {
            quizProgressBar.setProgress((double) (index + 1) / quizQuestions.length);
        }
        questionLabel.setText((index + 1) + ". " + q.questionText);
        option1.setText(q.options[0]);
        option2.setText(q.options[1]);
        option3.setText(q.options[2]);
        option4.setText(q.options[3]);
        if (index == quizQuestions.length - 1) {
        nextButton.setText("Submit");
        } else {
        nextButton.setText("Next Question →");
        }
        // Start this question's timer (tutor diagnostic only).
        startTimerIfNeeded(index, q);
        }
    
    // ---------- PER-QUESTION TIMER (tutor diagnostic) ----------
    // 30s for BASIC questions, 45s for HARD. Student tests: no timer.

    private void startTimerIfNeeded(int index, Question q) {
        stopTimer();

        // Only tutors are timed (the qualification test must be fair).
        boolean isTutorTest = currentUser instanceof Tutor;
        if (!isTutorTest) {
            timerLabel.setText("No time limit");
            return;
        }

        secondsLeft = (q.difficulty != null && q.difficulty.equals("HARD")) ? 45 : 30;
        timerLabel.setText("Time left: " + secondsLeft + "s");
        if (timerLabel.getStyleClass().contains("text-danger")) {
            timerLabel.getStyleClass().remove("text-danger");
        }

        countdown = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(1), ev -> {
            secondsLeft--;
            if (secondsLeft <= 10) {
                timerLabel.getStyleClass().add("text-danger");
            }
            if (secondsLeft <= 0) {
                stopTimer();
                timerLabel.setText("TIME UP!");
                timedOut[index] = true;
                recordedAnswers[index] = '-';
                // Record the timeout as a wrong answer and move on.
                userAnswers[index] = '-';
                currentIndex = index + 1;
                if (currentIndex < quizQuestions.length) {
                    loadQuestion(currentIndex);
                    progressLabel.setText("Question " + (currentIndex + 1) + " of " + quizQuestions.length);
                } else {
                    finishQuiz();
                }
            } else {
                timerLabel.setText("Time left: " + secondsLeft + "s");
            }
        }));
        countdown.setCycleCount(javafx.animation.Animation.INDEFINITE);
        countdown.play();
    }

    private void stopTimer() {
        if (countdown != null) {
            countdown.stop();
            countdown = null;
        }
    }
    @FXML
    void handleNext(ActionEvent event) {
        RadioButton selected = (RadioButton) optionsGroup.getSelectedToggle();
        if (selected == null) {
        new Alert(Alert.AlertType.WARNING, "Please select an answer.").showAndWait();
        return;
        }
        stopTimer();
        char selectedLetter = ' ';
        for (int i = 0; i < optionButtons.length; i++) {
        if (optionButtons[i] == selected) {
        selectedLetter = (char) ('A' + i);
        break;
        }
        }
        userAnswers[currentIndex] = selectedLetter;
        recordedAnswers[currentIndex] = selectedLetter;
        if (quizQuestions[currentIndex].checkAnswer(selectedLetter)) {
        score++;
        }
        currentIndex++;
        if (currentIndex < quizQuestions.length) {
        loadQuestion(currentIndex);
        progressLabel.setText("Question " + (currentIndex + 1) + " of " + quizQuestions.length);
        } else {
        finishQuiz();
        }
        }
    private void saveCompleteDiagnosisRecord(String filePath, Student student, Question[] questions,
        char[] answers, int score, String weaknessSummary) {
        if (questions == null) return;
        try (PrintWriter out = new PrintWriter(
        new FileWriter(filePath, StandardCharsets.UTF_8, true))) {
        out.println("==================================================");
        out.println("STUDENT: " + student.name + " (" + student.userId + ")");
        out.println("SUBJECT: " + student.subject + " | TOPIC: " + student.topic);
        out.println("SCORE: " + score + " / " + questions.length);
        out.println();
        out.println("--- AI WEAKNESS ANALYSIS ---");
        out.println(weaknessSummary);
        out.println();
        out.println("--- QUESTIONS & STUDENT ANSWERS ---");
        for (int i = 0; i < questions.length; i++) {
        Question q = questions[i];
        if (q != null) {
        char userAns = (answers != null && i < answers.length) ? answers[i] : '-';
        String status = q.checkAnswer(userAns) ? "CORRECT" : "WRONG";
        out.println("Q" + (i + 1) + " [" + q.difficulty + "]: " + q.questionText);
        out.println("   " + q.options[0]);
        out.println("   " + q.options[1]);
        out.println("   " + q.options[2]);
        out.println("   " + q.options[3]);
        out.println("   Student Answer: " + userAns + " | Correct Answer: " + q.correctOption + " (" + status + ")");
        out.println();
        }
        }
        out.println("==================================================");
        out.println();
        } catch (IOException e) {
        e.printStackTrace();
        }
        }
    }
