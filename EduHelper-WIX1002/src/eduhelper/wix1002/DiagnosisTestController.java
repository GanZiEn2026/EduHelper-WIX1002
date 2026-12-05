/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/javafx/FXMLController.java to edit this template
 */
package eduhelper.wix1002;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;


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

    
    @FXML private Label questionLabel;
    @FXML private RadioButton option1;
    @FXML private RadioButton option2;
    @FXML private RadioButton option3;
    @FXML private RadioButton option4;
    @FXML private ToggleGroup optionsGroup;
    @FXML private Button nextButton;
    @FXML private Label progressLabel;

    // 2. Java Arrays for Questions, Options, and Answers
    private final String[] questions = {
        "Which keyword is used to inherit a class in Java?",
        "What is the default value of an int variable in Java?",
        "Which method is the entry point of a Java program?"
    };

    private final String[][] options = {
        {"implements", "extends", "inherits", "super"},
        {"0", "null", "-1", "undefined"},
        {"start()", "init()", "main()", "run()"}
    };

    private final int[] correctAnswers = {1, 0, 2}; // 0-based index of correct option

    private static final int[] attemptScores = new int[10];
    private static int attemptCount = 0;

    private RadioButton[] optionButtons;
    private int currentIndex = 0;
    private int score = 0;

    // 3. Runs automatically when DiagnosisTest.fxml is loaded
    @FXML
    public void initialize() {
        // Group the FXML RadioButtons into a standard Java array
        optionButtons = new RadioButton[]{option1, option2, option3, option4};
        
        startPane.setVisible(true);
        quizPane.setVisible(false);
        
        updateHistoryDisplay();
    }

    private void loadQuestion(int index) {
        optionsGroup.selectToggle(null); // Clear previous selection
        questionLabel.setText((index + 1) + ". " + questions[index]);

        for (int i = 0; i < optionButtons.length; i++) {
            optionButtons[i].setText(options[index][i]);
        }

        if (index == questions.length - 1) {
            nextButton.setText("Submit");
        }
    }
    @FXML
    void startQuiz(ActionEvent event) {
        // Reset state for a fresh attempt
        currentIndex = 0;
        score = 0;
        nextButton.setText("Next");
        nextButton.setDisable(false);
        for (RadioButton btn : optionButtons) {
            btn.setVisible(true);
        }

        // Switch from Start Screen to Quiz Screen
        startPane.setVisible(false);
        quizPane.setVisible(true);
        loadQuestion(currentIndex);
        progressLabel.setText("Question " + 1 + " of " + questions.length);
    }
    
    private void finishQuiz() {
        // Save score to the static array
        if (attemptCount < attemptScores.length) {
            attemptScores[attemptCount] = score;
            attemptCount++;
        }

        // Return to the Start Screen and show updated attempts
        quizPane.setVisible(false);
        startPane.setVisible(true);
        startButton.setText("Retake Quiz");
        updateHistoryDisplay();
    }
    
    private void updateHistoryDisplay() {
        if (attemptCount == 0) {
            historyLabel.setText("Previous Attempts: None yet");
            return;
        }

        StringBuilder sb = new StringBuilder("Previous Attempts:\n");
        for (int i = 0; i < attemptCount; i++) {
            sb.append("Attempt ").append(i + 1).append(": ")
              .append(attemptScores[i]).append(" / ").append(questions.length).append("\n");
        }
        historyLabel.setText(sb.toString());
    }


    @FXML
    void handleNext(ActionEvent event) {
        RadioButton selected = (RadioButton) optionsGroup.getSelectedToggle();

        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please select an answer.");
            alert.showAndWait();
            return;
        }

        // Check selected index against correctAnswers array
        int selectedIndex = -1;
        for (int i = 0; i < optionButtons.length; i++) {
            if (optionButtons[i] == selected) {
                selectedIndex = i;
                break;
            }
        }

        if (selectedIndex == correctAnswers[currentIndex]) {
            score++;
        }

        currentIndex++;
        if (currentIndex < questions.length) {
            loadQuestion(currentIndex);
            progressLabel.setText("Question " + (currentIndex+1) + " of " + questions.length);
        } else {
            finishQuiz();
        }
    }

    private void showResult() {
        questionLabel.setText("Diagnosis Completed! Your Score: " + score + " / " + questions.length);
        for (RadioButton btn : optionButtons) {
            btn.setVisible(false); // Hide radio buttons when finished
        }
        nextButton.setDisable(true);
    }
    
}
