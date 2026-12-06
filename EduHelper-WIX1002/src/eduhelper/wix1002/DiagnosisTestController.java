package eduhelper.wix1002;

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

/**
 * FXML Controller class
 *
 * @author Alex Ting
 */
public class DiagnosisTestController {

    @FXML private BorderPane startPane;
    @FXML private BorderPane quizPane;

    // Start Screen Controls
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
    private Student currentStudent = createDefaultStudent();

    private Question[] quizQuestions;
    private char[] userAnswers;

    private static final int[] attemptScores = new int[10];
    private static int attemptCount = 0;

    private RadioButton[] optionButtons;
    private int currentIndex = 0;
    private int score = 0;

    // Setter in case your login/dashboard screen passes the logged-in Student object
    public void setStudent(Student student) {
        if (student != null) {
            this.currentStudent = student;
        }
    }
    private static Student createDefaultStudent() {
        Student s = new Student("S001", "Student", "", "");
        s.setSubject("WIX1002");
        s.setTopic("All Topics");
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

        updateHistoryDisplay();
    }

    @FXML
    void startQuiz(ActionEvent event) {
        startButton.setDisable(true);
        startButton.setText("Generating Questions...");

        Task<Question[]> fetchTask = new Task<>() {
            @Override
            protected Question[] call() throws Exception {
                String notes = aiHelper.readLectureNotes("lecture_notes.txt");
                return aiHelper.generateTutorDiagnosticTest(notes, "WIX1002");
            }
        };

        fetchTask.setOnSucceeded(e -> {
            quizQuestions = fetchTask.getValue();
            userAnswers = new char[quizQuestions.length];
            currentIndex = 0;
            score = 0;

            startButton.setDisable(false);
            nextButton.setText("Next");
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
        startButton.setText("Retake Quiz");
        updateHistoryDisplay();

        if (weaknessLabel != null) {
            weaknessLabel.setText("Analyzing weaknesses with AI...");
        }

        Task<String> analysisTask = new Task<>() {
            @Override
            protected String call() throws Exception {
                return aiHelper.generateWeaknessSummary(currentStudent, quizQuestions, userAnswers);
            }
        };

        analysisTask.setOnSucceeded(e -> {
            String summary = analysisTask.getValue();
            if (weaknessLabel != null) {
                weaknessLabel.setText(analysisTask.getValue());
            }
            
            saveCompleteDiagnosisRecord("ai_log.txt", currentStudent,
                    quizQuestions, userAnswers, score, summary);
        });

        analysisTask.setOnFailed(e -> {
            Throwable err = analysisTask.getException();
            err.printStackTrace();
            if (weaknessLabel != null) {
                weaknessLabel.setText("Could not generate AI analysis: " + err.getMessage());
            }
        });

        new Thread(analysisTask).start();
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

    private void updateHistoryDisplay() {
        if (attemptCount == 0 || quizQuestions == null) {
            historyLabel.setText("Previous Attempts: None yet");
            return;
        }

        StringBuilder sb = new StringBuilder("Previous Attempts:\n");
        for (int i = 0; i < attemptCount; i++) {
            sb.append("Attempt ").append(i + 1).append(": ")
              .append(attemptScores[i]).append(" / ").append(quizQuestions.length).append("\n");
        }
        historyLabel.setText(sb.toString());
    }

    private void showResult() {
        questionLabel.setText("Diagnosis Completed! Your Score: " + score + " / " + quizQuestions.length);
        for (RadioButton btn : optionButtons) {
            btn.setVisible(false);
        }
        nextButton.setDisable(true);
    }
    
    private void saveCompleteDiagnosisRecord(String filePath, Student student, Question[] questions,
                                         char[] answers, int score, String weaknessSummary) {
        if (questions == null) return;

        try (java.io.PrintWriter out = new java.io.PrintWriter(
                new java.io.FileWriter(filePath, java.nio.charset.StandardCharsets.UTF_8, true))) {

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

        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

}
