package eduhelper.wix1002;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class AIHelper {

    private String apiKey;
    private String apiUrl;
    private String modelName;

    public AIHelper() {
        apiUrl = "https://api.ilmu.ai/v1/chat/completions";
        modelName = "ilmu-glm-5.3";
        loadConfig("config.txt");
    }

    // Reads API_KEY, API_URL, and MODEL from local config.txt
    private void loadConfig(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            apiKey = System.getenv("ILMU_API_KEY");
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("API_KEY=")) {
                    apiKey = line.substring("API_KEY=".length()).trim();
                } else if (line.startsWith("API_URL=")) {
                    apiUrl = line.substring("API_URL=".length()).trim();
                } else if (line.startsWith("MODEL=")) {
                    modelName = line.substring("MODEL=".length()).trim();
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: Could not read config.txt (" + e.getMessage() + ")");
        }
    }

    // Reads uploaded lecture notes from a .txt file
    public String readLectureNotes(String noteFilePath) throws AIServiceException {
        File file = new File(noteFilePath);
        if (!file.exists()) {
            throw new AIServiceException("Lecture note file not found: " + noteFilePath);
        }
        StringBuilder content = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                content.append(line).append("\n");
            }
        } catch (IOException e) {
            throw new AIServiceException("Failed to read lecture notes.", e);
        }
        return content.toString();
    }

    // Step 5a: Generates 20 Tutor Diagnostic Questions (16 BASIC + 4 HARD)
    public Question[] generateTutorDiagnosticTest(String lectureNotes, String courseCode)
            throws AIServiceException {
        String prompt = "You are a Java university examiner for " + courseCode + ". "
                + "Based ONLY on the lecture notes below, generate EXACTLY 20 multiple-choice questions: "
                + "16 BASIC questions and 4 HARD questions. "
                + "Output EACH question on its own single line using this exact pipe-separated format with NO extra numbering or markdown:\n"
                + "DIFFICULTY|Question text|Option A|Option B|Option C|Option D|CorrectLetter\n"
                + "Example:\n"
                + "BASIC|What is the default value of an int array element in Java?|0|1|null|-1|A\n\n"
                + "Lecture Notes:\n" + lectureNotes;

        String rawResponse = callILMU(prompt);
        return parseQuestions(rawResponse, courseCode, "All Topics", 20);
    }

    // Step 5b & 8: Generates topic-specific questions for Student Test 1 or Test 2
    public Question[] generateStudentTopicTest(String lectureNotes, String courseCode,
                                               String topic, int numQuestions)
            throws AIServiceException {
        String prompt = "You are a Java tutor for " + courseCode + ". "
                + "Focus strictly on the topic '" + topic + "' from the lecture notes below. "
                + "Generate EXACTLY " + numQuestions + " multiple-choice questions. "
                + "Output EACH question on a single line in this exact format with NO extra text:\n"
                + "DIFFICULTY|Question text|Option A|Option B|Option C|Option D|CorrectLetter\n\n"
                + "Lecture Notes:\n" + lectureNotes;

        String rawResponse = callILMU(prompt);
        return parseQuestions(rawResponse, courseCode, topic, numQuestions);
    }

    // Step 5b: Generates a weakness summary for the tutor based on Student Test 1 answers
    public String generateWeaknessSummary(Student student, Question[] questions, char[] answers)
            throws AIServiceException {
        StringBuilder wrongList = new StringBuilder();
        int wrongCount = 0;

        for (int i = 0; i < questions.length; i++) {
            if (questions[i] != null && !questions[i].checkAnswer(answers[i])) {
                wrongCount++;
                wrongList.append("- Question: ").append(questions[i].questionText)
                         .append(" | Student answered: ").append(answers[i])
                         .append(" | Correct: ").append(questions[i].correctOption)
                         .append("\n");
            }
        }

        if (wrongCount == 0) {
            return "Student " + student.name + " scored 100% on topic " + student.topic
                 + ". Recommend advancing to challenging problem-solving exercises.";
        }

        String prompt = "You are an academic assistant preparing a brief report for a peer tutor. "
                + "Student " + student.name + " took a diagnostic quiz on topic '" + student.topic + "' "
                + "and missed the following questions:\n" + wrongList
                + "\nWrite a clear 3-bullet summary of the student's specific conceptual weaknesses and what the tutor should focus on first.";

        return callILMU(prompt);
    }

    private Question[] parseQuestions(String rawText, String courseCode, String topic, int expectedCount)
            throws AIServiceException {
        String[] lines = rawText.split("\\r?\\n");
        Question[] temp = new Question[expectedCount];
        int count = 0;

        for (int i = 0; i < lines.length && count < expectedCount; i++) {
            String line = lines[i].trim();
            if (line.contains("|")) {
                Question q = Question.fromAILine("Q" + (count + 1), courseCode, topic, line);
                if (q != null) {
                    temp[count] = q;
                    count++;
                }
            }
        }

        if (count == 0) {
            throw new AIServiceException("AI returned text, but no valid questions could be parsed.");
        }

        Question[] result = new Question[count];
        for (int i = 0; i < count; i++) {
            result[i] = temp[i];
        }
        return result;
    }

    private String callILMU(String userPrompt) throws AIServiceException {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("paste_your_ilmu_api_key_here")) {
            throw new AIServiceException("Missing ILMU API key in config.txt.");
        }

        HttpURLConnection conn = null;
        try {
            URL url = URI.create(apiUrl).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);

            String escapedPrompt = escapeJson(userPrompt);
            String jsonBody = "{"
                    + "\"model\": \"" + escapeJson(modelName) + "\","
                    + "\"messages\": ["
                    + "{\"role\": \"system\", \"content\": \"You are a helpful university computer science assistant.\"},"
                    + "{\"role\": \"user\", \"content\": \"" + escapedPrompt + "\"}"
                    + "],"
                    + "\"temperature\": 0.4"
                    + "}";

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            String responseJson = readStream(stream);
            if (status < 200 || status >= 300) {
                throw new AIServiceException("ILMU API HTTP " + status + ": " + responseJson);
            }

            return extractAssistantContent(responseJson);

        } catch (Exception e) {
            throw new AIServiceException("Error connecting to ILMU API: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String readStream(InputStream is) throws IOException {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "");
    }

    private String extractAssistantContent(String json) throws AIServiceException {
        String marker = "\"content\":";
        int idx = json.indexOf(marker);
        if (idx == -1) {
            throw new AIServiceException("Unexpected ILMU response format: " + json);
        }
        int startQuote = json.indexOf("\"", idx + marker.length());
        if (startQuote == -1) {
            throw new AIServiceException("Missing content string in ILMU response.");
        }

        StringBuilder content = new StringBuilder();
        boolean escaped = false;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') content.append('\n');
                else if (c == 't') content.append('\t');
                else if (c == 'r') content.append('\r');
                else content.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                content.append(c);
            }
        }
        return content.toString();
    }
}