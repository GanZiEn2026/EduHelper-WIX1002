package eduhelper.wix1002;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

public class SessionWorkspaceController {

    @FXML private Label workspaceHeaderLabel;
    @FXML private TextArea notesArea;
    @FXML private TextArea codeArea;

    private Session activeSession;

    public void initWorkspace(Session session) {
        this.activeSession = session;
        String mode = (session.tutor != null && session.tutor.teachingMode != null)
                ? session.tutor.teachingMode : "Online";
        String studentName = (session.student != null) ? session.student.name : "Student";
        String tutorName = (session.tutor != null) ? session.tutor.name : "Tutor";

        workspaceHeaderLabel.setText(
            "Session " + session.sessionId + " | " + studentName + " & " + tutorName
            + " [" + mode + " | " + session.scheduledSlot + "]"
        );

        File file = new File("workspace_" + session.sessionId + ".txt");
        if (file.exists()) {
            try {
                String content = Files.readString(file.toPath());
                String[] sections = content.split("===CODE_SECTION===");
                notesArea.setText(sections[0].trim());
                if (sections.length > 1) {
                    codeArea.setText(sections[1].trim());
                }
            } catch (IOException ignored) { }
        }
    }

    @FXML
    public void handleSaveWorkspace() {
        if (activeSession == null) return;
        File file = new File("workspace_" + activeSession.sessionId + ".txt");
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(notesArea.getText() + "\n===CODE_SECTION===\n" + codeArea.getText());
            workspaceHeaderLabel.setText("Session " + activeSession.sessionId + " — Saved");
        } catch (IOException e) {
            workspaceHeaderLabel.setText("Error saving workspace");
        }
    }
}