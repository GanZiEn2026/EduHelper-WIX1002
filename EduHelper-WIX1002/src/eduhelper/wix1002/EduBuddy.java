package eduhelper.wix1002;

import java.io.InputStream;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.Scene;

/**
 * A reusable study buddy panel. The mascot gives the student a visual guide,
 * while the action button runs a real helper task and shows its result.
 * Bug 1 fix: the speech bubble follows the page width and long AI answers
 * scroll inside a fixed-height area instead of being cut off.
 */
public class EduBuddy extends HBox {

    private final ImageView avatarView = new ImageView();
    private final Label statusLabel = new Label("READY TO HELP");
    private final Label bubbleLabel = new Label();
    private final Button actionButton = new Button();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final ScrollPane bubbleScroll = new ScrollPane(bubbleLabel);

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
        // Bug 1 fix: no fixed max width - the bubble stretches with the page.
        bubbleLabel.setMaxWidth(Double.MAX_VALUE);

        bubbleScroll.setFitToWidth(true);
        bubbleScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bubbleScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        bubbleScroll.setMaxHeight(200);   // long AI answers scroll instead of clipping
        bubbleScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        bubbleScroll.setPadding(new Insets(0));

        statusLabel.getStyleClass().add("buddy-status");
        Label nameLabel = new Label("EduBuddy");
        nameLabel.getStyleClass().add("buddy-name");
        
        // Bug fix: expand button so the user can read long AI answers in a
        // big popup window instead of scrolling the small bubble.
        Button expandButton = new Button("Expand");
        expandButton.getStyleClass().add("secondary-button");
        expandButton.setOnAction(e -> openExpandedWindow());


        spinner.setVisible(false);
        spinner.setManaged(false);
        spinner.setPrefSize(18, 18);

        actionButton.setVisible(false);
        actionButton.setManaged(false);
        actionButton.getStyleClass().add("buddy-action");

        VBox copy = new VBox(6, nameLabel, statusLabel, bubbleScroll, actionButton);
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(copy, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(bubbleScroll, javafx.scene.layout.Priority.ALWAYS);

        VBox avatarBox = new VBox(avatarView);
        avatarBox.setAlignment(Pos.CENTER);
        avatarBox.getStyleClass().add("buddy-avatar-wrap");

        //HBox actionRow = new HBox(8, spinner);
        HBox actionRow = new HBox(8, spinner, expandButton);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        actionRow.getChildren().add(actionButton);

        copy.getChildren().remove(actionButton);
        copy.getChildren().add(actionRow);
        getChildren().addAll(avatarBox, copy);
    }
    
    // Opens the full EduBuddy message in a large read-only window,
    // so long AI answers are easy to read.
    private void openExpandedWindow() {
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setTitle("EduBuddy - full message");

        Label bigLabel = new Label(bubbleLabel.getText());
        bigLabel.setWrapText(true);
        bigLabel.getStyleClass().add("buddy-message");
        bigLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #25382f; -fx-padding: 4;");

        Button closeButton = new Button("Close");
        closeButton.getStyleClass().add("primary-button");
        closeButton.setOnAction(e -> popup.close());

        VBox layout = new VBox(14, bigLabel, closeButton);
        layout.setAlignment(Pos.TOP_LEFT);
        layout.setStyle("-fx-background-color: -color-bg-default; -fx-padding: 18;");

        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Scene scene = new Scene(scroll, 640, 520);
        popup.setScene(scene);
        popup.show();
    }


    /** Show a message from the mascot without making an AI call. */
    public void say(String message) {
        bubbleLabel.setText(message);
        bubbleScroll.setVvalue(0);   // start reading from the top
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