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
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;

public class DiagnosisTestController {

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

    // Data & Session State
    private final AIHelper aiHelper = new AIHelper();
    private User currentUser = createDefaultStudent();
    private User[] users;
    private int userCount;
    private FileManager fileManager;

    private Question[] quizQuestions;
    private char[] userAnswers;

    private final int[] attemptScores = new int[10];
    private int attemptCount = 0;

    private RadioButton[] optionButtons;
    private int currentIndex = 0;
    private int score = 0;

    public void initData(User user, User[] users, int userCount, FileManager fileManager) {
        if (user != null) {
            this.currentUser = user;
        }
        this.users = users;
        this.userCount = userCount;
        this.fileManager = fileManager;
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

        configureForRole();
    }

    private void configureForRole() {
        if (currentUser instanceof Tutor) {
            Tutor t = (Tutor) currentUser;
            if (titleLabel != null) {
                titleLabel.setText("Tutor Qualification Test (20 Questions)");
            }
            historyLabel.setText("Current Diagnostic Score: " + t.diagnosticScore + " / 20 (Pass Mark: 16/20)");
            weaknessLabel.setText("Score 16–17 for Standard Tutor (max RM10/hr) or 18–20 for Gold Tutor (max RM15/hr).");
        } else if (currentUser instanceof Student) {
            Student s = (Student) currentUser;
            boolean takingPostTest = s.test1score > 0;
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
        startButton.setDisable(true);
        startButton.setText("Generating Questions...");

        Task<Question[]> fetchTask = new Task<>() {
            @Override
            protected Question[] call() throws Exception {
                String notes = aiHelper.readLectureNotes("lecture_notes.txt");
                String course = (currentUser.courseCode == null || currentUser.courseCode.isEmpty())
                        ? "WIX1002" : currentUser.courseCode;

                if (currentUser instanceof Tutor) {
                    // 20-question qualification test for tutors
                    return aiHelper.generateTutorDiagnosticTest(notes, course);
                } else {
                    // 5-question topic test for students (Pre-Test 1 / Post-Test 2)
                    Student s = (Student) currentUser;
                    String topic = (s.topic == null || s.topic.isEmpty()) ? "General Java" : s.topic;
                    return aiHelper.generateStudentTopicTest(notes, course, topic, 5);
                }
            }
        };

        fetchTask.setOnSucceeded(e -> {
            quizQuestions = fetchTask.getValue();
            userAnswers = new char[quizQuestions.length];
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

    private void finishQuiz() {
        if (attemptCount < attemptScores.length) {
            attemptScores[attemptCount] = score;
            attemptCount++;
        }

        quizPane.setVisible(false);
        startPane.setVisible(true);
        startButton.setText("Retake Assessment");

        if (currentUser instanceof Tutor) {
            handleTutorCompletion();
        } else if (currentUser instanceof Student) {
            handleStudentCompletion();
        }
    }

    private void handleTutorCompletion() {
        Tutor oldTutor = (Tutor) currentUser;
        try {
            // Re-evaluate tier (GoldTutor >= 18, StandardTutor >= 16)
            Tutor updatedTutor = Tutor.createTutor(
                    oldTutor.userId, oldTutor.name, oldTutor.password, oldTutor.contact, score);
            updatedTutor.setCourseCode(oldTutor.courseCode);
            updatedTutor.setRatingData(oldTutor.ratingSum, oldTutor.ratingCount);

            // Cap existing hourly rate if tier changed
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
            weaknessLabel.setText("Congratulations! You qualified as a " + tier
                    + " (Max hourly rate: RM" + updatedTutor.getMaxAllowedRate() + "/hr).");

        } catch (InvalidInputException e) {
            historyLabel.setText("Diagnostic Score: " + score + " / " + quizQuestions.length + " (NOT QUALIFIED)");
            weaknessLabel.setText(e.getMessage() + "\nPlease review the lecture notes and retake the test.");
        }
    }

    private void handleStudentCompletion() {
        Student s = (Student) currentUser;

        // First score goes to Pre-Test 1; subsequent score updates Post-Test 2
        if (s.test1score == 0) {
            s.setTestScores(score, s.test2score);
        } else {
            s.setTestScores(s.test1score, score);
        }
        saveUsersToFile();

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
                return aiHelper.generateWeaknessSummary(s, quizQuestions, userAnswers);
            }
        };

        analysisTask.setOnSucceeded(e -> {
            String summary = analysisTask.getValue();
            if (weaknessLabel != null) {
                weaknessLabel.setText(summary);
            }
            saveCompleteDiagnosisRecord("ai_log.txt", s, quizQuestions, userAnswers, score, summary);
            });
            analysisTask.setOnFailed(e -> {
            Throwable err = analysisTask.getException();
            if (weaknessLabel != null) {
            weaknessLabel.setText("Could not generate AI analysis: " + err.getMessage());
            }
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
        }
    @FXML
    void handleNext(ActionEvent event) {
        RadioButton selected = (RadioButton) optionsGroup.getSelectedToggle();
        if (selected == null) {
        new Alert(Alert.AlertType.WARNING, "Please select an answer.").showAndWait();
        return;
        }
        char selectedLetter = ' ';
        for (int i = 0; i < optionButtons.length; i++) {
        if (optionButtons[i] == selected) {
        selectedLetter = (char) ('A' + i);
        break;
        }
        }
        userAnswers[currentIndex] = selectedLetter;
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

