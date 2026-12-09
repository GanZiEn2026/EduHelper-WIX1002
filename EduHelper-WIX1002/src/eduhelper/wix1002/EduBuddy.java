package eduhelper.wix1002;

import java.io.InputStream;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * A reusable study buddy panel. The mascot gives the student a visual guide,
 * while the action button runs a real helper task and shows its result.
 */
public class EduBuddy extends HBox {

    private final ImageView avatarView = new ImageView();
    private final Label statusLabel = new Label("READY TO HELP");
    private final Label bubbleLabel = new Label();
    private final Button actionButton = new Button();
    private final ProgressIndicator spinner = new ProgressIndicator();

    public EduBuddy() {
        this("Hi! I'm EduBuddy. Tell me what you're working on and I'll help you take the next step.");
    }

    public EduBuddy(String greeting) {
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(14);
        getStyleClass().add("edubuddy-card");

        InputStream avatarStream = getClass().getResourceAsStream("edubuddy-avatar.png");
        if (avatarStream != null) {
            avatarView.setImage(new Image(avatarStream));
        }
        avatarView.setFitWidth(112);
        avatarView.setFitHeight(112);
        avatarView.setPreserveRatio(true);
        avatarView.setSmooth(true);

        bubbleLabel.setText(greeting);
        bubbleLabel.setWrapText(true);
        bubbleLabel.getStyleClass().add("buddy-message");
        bubbleLabel.setMaxWidth(620);

        statusLabel.getStyleClass().add("buddy-status");
        Label nameLabel = new Label("EduBuddy");
        nameLabel.getStyleClass().add("buddy-name");

        spinner.setVisible(false);
        spinner.setManaged(false);
        spinner.setPrefSize(18, 18);

        actionButton.setVisible(false);
        actionButton.setManaged(false);
        actionButton.getStyleClass().add("buddy-action");

        VBox copy = new VBox(6, nameLabel, statusLabel, bubbleLabel, actionButton);
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(copy, javafx.scene.layout.Priority.ALWAYS);

        VBox avatarBox = new VBox(avatarView);
        avatarBox.setAlignment(Pos.CENTER);
        avatarBox.getStyleClass().add("buddy-avatar-wrap");

        HBox actionRow = new HBox(8, spinner);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        actionRow.getChildren().add(actionButton);

        copy.getChildren().remove(actionButton);
        copy.getChildren().add(actionRow);
        getChildren().addAll(avatarBox, copy);
    }

    /** Show a message from the mascot without making an AI call. */
    public void say(String message) {
        bubbleLabel.setText(message);
    }

    /** Update the small status beside the mascot instead of displaying text faces. */
    public void mood(String face) {
        if (face == null) {
            statusLabel.setText("READY TO HELP");
        } else if (face.contains("o_o")) {
            statusLabel.setText("THINKING");
        } else if (face.contains("b")) {
            statusLabel.setText("GOT IT");
        } else {
            statusLabel.setText("READY TO HELP");
        }
    }

    /**
     * Display a practical action. The supplied task runs in the background so
     * the JavaFX interface remains responsive while the helper prepares an answer.
     */
    public void setAction(String buttonText, Supplier<String> aiCall) {
        actionButton.setText(buttonText);
        actionButton.setVisible(true);
        actionButton.setManaged(true);
        actionButton.setOnAction(e -> {
            actionButton.setDisable(true);
            spinner.setVisible(true);
            spinner.setManaged(true);
            mood("(o_o)?");
            say("Let me work that out for you...");

            Thread worker = new Thread(() -> {
                String result;
                try {
                    result = aiCall.get();
                    if (result == null || result.trim().isEmpty()) {
                        result = "I couldn't find a useful answer this time. Try again after checking the details above.";
                    }
                } catch (Exception ex) {
                    result = "I couldn't finish that just now. Please check the details and try again.";
                }
                final String answer = result;
                Platform.runLater(() -> {
                    spinner.setVisible(false);
                    spinner.setManaged(false);
                    actionButton.setDisable(false);
                    mood("( ^_^ )b");
                    say(answer);
                });
            }, "EduBuddy-helper");
            worker.setDaemon(true);
            worker.start();
        });
    }
}
