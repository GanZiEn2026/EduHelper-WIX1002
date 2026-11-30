package eduhelper.wix1002;

public class Question {

    String questionId;
    String courseCode;
    String topic;
    String difficulty; // "BASIC" or "HARD"
    String questionText;
    String[] options; // A, B, C, D
    char correctOption; // 'A', 'B', 'C', or 'D'

    public Question(String id, String course, String topicName, String diff,
                    String text, String[] opts, char answer) {
        questionId = id;
        courseCode = course;
        topic = topicName;
        difficulty = diff;
        questionText = text;
        options = opts;
        correctOption = Character.toUpperCase(answer);
    }

    public boolean checkAnswer(char userAnswer) {
        return Character.toUpperCase(userAnswer) == correctOption;
    }

    public void displayQuestion(int questionNumber) {
        System.out.println("\nQ" + questionNumber + " [" + topic + " | " + difficulty + "]: " + questionText);
        if (options != null) {
            for (int i = 0; i < options.length; i++) {
                System.out.println("   " + options[i]);
            }
        }
    }

    public static Question fromAILine(String id, String course, String topicName, String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|");
        if (parts.length < 7) {
            return null;
        }
        String diff = parts[0].trim().toUpperCase();
        String text = parts[1].trim();
        String[] opts = new String[]{
            "A. " + parts[2].trim().replaceFirst("^[Aa][.)]\\s*", ""),
            "B. " + parts[3].trim().replaceFirst("^[Bb][.)]\\s*", ""),
            "C. " + parts[4].trim().replaceFirst("^[Cc][.)]\\s*", ""),
            "D. " + parts[5].trim().replaceFirst("^[Dd][.)]\\s*", "")
        };
        char ans = parts[6].trim().toUpperCase().charAt(0);
        return new Question(id, course, topicName, diff, text, opts, ans);
    }
}
