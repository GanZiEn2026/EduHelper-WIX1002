/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.util.function.Supplier;

// EduBuddy - the little AI mascot!
// A reusable panel that any page can drop in with two lines:
//   EduBuddy buddy = new EduBuddy("Hi! I can help you pick a tutor.");
//   buddy.setAction("Ask EduBuddy", () -> ai.recommendTutor(...));
// It shows a cute robot face, a speech bubble, and an optional action
// button. AI answers run on a background thread so the UI never freezes;
// every AI method has a friendly offline fallback, so EduBuddy always
// says something useful even without internet.
public class EduBuddy extends VBox {

    private final Label faceLabel = new Label("( ^_^ )/");
    private final Label bubbleLabel = new Label();
    private final Button actionButton = new Button();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final HBox topRow = new HBox(10);

    public EduBuddy() {
        this("Hi! I'm EduBuddy, your study sidekick ( ^_^ )/");
    }

    public EduBuddy(String greeting) {
        bubbleLabel.setText(greeting);
        bubbleLabel.setWrapText(true);
        bubbleLabel.setStyle("-fx-text-fill: -color-fg-default;");

        faceLabel.setStyle("-fx-font-size: 26px;");
        spinner.setVisible(false);
        spinner.setPrefSize(18, 18);

        actionButton.setVisible(false);
        actionButton.setManaged(false);
        actionButton.getStyleClass().add("secondary-button");

        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.getChildren().addAll(faceLabel, spinner, actionButton);

        // Speech-bubble look.
        setStyle("-fx-background-color: -color-bg-raised;"
               + "-fx-border-color: -color-accent-fg;"
               + "-fx-border-radius: 10; -fx-background-radius: 10;"
               + "-fx-padding: 10;");
        setSpacing(6);
        getChildren().addAll(topRow, bubbleLabel);
    }

    // The mascot says something instantly (local text, no AI call).
    public void say(String message) {
        bubbleLabel.setText(message);
    }

    // Change the mascot's mood face.
    public void mood(String face) {
        faceLabel.setText(face);
    }

    // Show an action button. The supplier runs the (possibly slow) AI
    // call on a background thread; its return value becomes the speech.
    public void setAction(String buttonText, Supplier<String> aiCall) {
        actionButton.setText(buttonText);
        actionButton.setVisible(true);
        actionButton.setManaged(true);
        actionButton.setOnAction(e -> {
            actionButton.setDisable(true);
            spinner.setVisible(true);
            mood("(o_o)?");
            say("Thinking...");

            Thread worker = new Thread(() -> {
                String result;
                try {
                    result = aiCall.get();
                } catch (Exception ex) {
                    result = "Oops, something went wrong: " + ex.getMessage();
                }
                final String answer = result;
                javafx.application.Platform.runLater(() -> {
                    spinner.setVisible(false);
                    actionButton.setDisable(false);
                    mood("( ^_^ )b");
                    say(answer);
                });
            });
            worker.setDaemon(true);
            worker.start();
        });
    }

    // Hide the action button again.
    public void clearAction() {
        actionButton.setVisible(false);
        actionButton.setManaged(false);
    }
}