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

    // Generates 20 Tutor Diagnostic Questions (16 BASIC + 4 HARD)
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

    // Safe wrapper for Tutor Diagnostic Test with offline WIX1002 fallback
    public Question[] generateTutorDiagnosticTestWithFallback(String lectureNotes, String courseCode) {
        try {
            return generateTutorDiagnosticTest(lectureNotes, courseCode);
        } catch (AIServiceException e) {
            System.out.println("AI fallback triggered for Tutor Diagnostic Test: " + e.getMessage());
            return getFallbackQuestions(courseCode, "All Topics", 5);
        }
    }

    // Generates topic-specific questions for Student Test 1 or Test 2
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

    // Safe wrapper for Student Topic Test with offline WIX1002 fallback
    public Question[] generateStudentTopicTestWithFallback(String lectureNotes, String courseCode,
                                                           String topic, int numQuestions) {
        try {
            return generateStudentTopicTest(lectureNotes, courseCode, topic, numQuestions);
        } catch (AIServiceException e) {
            System.out.println("AI fallback triggered for Student Topic Test: " + e.getMessage());
            return getFallbackQuestions(courseCode, topic, numQuestions);
        }
    }

    // Generates a weakness summary for the tutor based on Student Test 1 answers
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

        try {
            return callILMU(prompt);
        } catch (AIServiceException e) {
            return "• Focus Area (" + student.topic + "): " + student.name + " missed " + wrongCount
                 + " out of " + questions.length + " diagnostic question(s).\n"
                 + "• Priority Concept: Walk through code tracing and edge cases on the missed items first.\n"
                 + "• Recommended Action: Start with a guided example before assigning Test 2.";
        }
    }

    // NEW: Computes a match percentage + 1-sentence AI rationale for recommended tutors
    public String evaluateTutorMatch(String studentWeakTopic, boolean topicMatched,
                                     boolean scheduleMatched, String tutorName,
                                     double tutorRating, boolean isGoldTutor) {
        int score = 0;
        if (topicMatched) score += 50;
        if (scheduleMatched) score += 25;
        score += (int) Math.round((Math.min(tutorRating, 5.0) / 5.0) * 20);
        if (isGoldTutor) score += 5;

        String prompt = String.format(
            "In 1 concise sentence (max 18 words), explain why tutor %s (Rating: %.1f/5, Gold Tutor: %b) "
            + "is a %d%% match for a Java student needing help with '%s'.",
            tutorName, tutorRating, isGoldTutor, score, studentWeakTopic
        );
        
        try {                                                                  // Line 164
            return score + "% Match — " + callILMU(prompt).trim();             // Line 165
        } catch (AIServiceException e) {                                       // Line 167
            return String.format("%d%% Match — Strong fit for %s (%.1f★%s).",  // Line 168
                    score, studentWeakTopic, tutorRating, isGoldTutor ? ", Gold Tutor" : ""); // Line 169
        }                                                                      // Line 170
    }                                                                          // Line 171

    // PASTE HERE (Line 172): Overloaded version taking Student & Tutor objects directly
    public String evaluateTutorMatch(Student student, Tutor tutor,
                                     boolean topicMatched, boolean scheduleMatched) {
        int score = 0;
        boolean withinBudget = tutor.hourlyRate <= student.budget;
        boolean isGold = tutor instanceof GoldTutor;

        if (topicMatched) score += 40;
        if (withinBudget) score += 25;
        if (scheduleMatched) score += 15;
        score += (int) Math.round((Math.min(tutor.getAverageRating(), 5.0) / 5.0) * 15);
        if (isGold) score += 5;

        String prompt = String.format(
            "In 1 concise sentence (max 18 words), explain why tutor %s (RM%.2f/hr, Rating: %.1f/5, Gold Tutor: %b) "
            + "is a %d%% match for student %s (Budget: RM%.2f/hr, Pre-Test: %d/5) studying '%s'.",
            tutor.name, tutor.hourlyRate, tutor.getAverageRating(), isGold,
            score, student.name, student.budget, student.test1score, student.topic
        );

        try {
            return score + "% Match — " + callILMU(prompt).trim();
        } catch (AIServiceException e) {
            return String.format("%d%% Match — RM%.2f/hr | %.1f★%s",
                    score, tutor.hourlyRate, tutor.getAverageRating(), isGold ? " | Gold Tutor" : "");
        }
    }

    // NEW: Generates 3 targeted practice exercises for the tutor before a session starts
    public String generateSessionPrep(String courseCode, String topic, String weaknessSummary) {
        String prompt = "You are a Java " + courseCode + " teaching assistant. "
                + "Based on this student weakness report for topic '" + topic + "':\n"
                + weaknessSummary + "\n"
                + "Generate 3 short hands-on coding exercises (with a 1-line hint each, no full answers) "
                + "for the peer tutor to use during their 1-on-1 session.";

        try {
            return callILMU(prompt);
        } catch (AIServiceException e) {
            return "1. Trace a loop over an array and predict the final output (Hint: track index bounds).\n"
                 + "2. Debug a method with a mismatched return type or parameter order (Hint: check method signature).\n"
                 + "3. Write a small helper method solving a core " + topic + " problem (Hint: test edge cases first).";
        }
    }

    // NEW: Converts raw tutor notes into a clean student recap after a session
    public String generateSessionRecap(String topic, String rawTutorNotes) {
        if (rawTutorNotes == null || rawTutorNotes.isBlank()) {
            return "Session completed for " + topic + ". Review your diagnostic weak areas and attempt Test 2 when ready.";
        }

        String prompt = "Rewrite these rough peer-tutoring notes on '" + topic + "' into a clean, encouraging "
                + "student summary with 3 short bullet points (Concepts Covered, Key Fixes, Next Steps):\n"
                + rawTutorNotes;

        try {
            return callILMU(prompt);
        } catch (AIServiceException e) {
            return "Session Recap (" + topic + "):\n" + rawTutorNotes;
        }
    }

    private Question[] getFallbackQuestions(String courseCode, String topic, int count) {
        String[] bank = {
            "BASIC|What is the default value of an uninitialized int element in a Java array?|0|null|-1|1|A",
            "BASIC|Which keyword is used to prevent a variable from being reassigned in Java?|static|final|const|private|B",
            "BASIC|What is the output of System.out.println(7 / 2) in Java?|3.5|3|4|3.0|B",
            "BASIC|Which loop checks its condition after executing the loop body at least once?|for|while|do-while|enhanced for|C",
            "HARD|What happens when accessing index arr.length in a standard Java array?|Returns last element|Returns 0|Throws ArrayIndexOutOfBoundsException|Compilation error|C"
        };

        int size = Math.min(count, bank.length);
        Question[] fallback = new Question[size];
        for (int i = 0; i < size; i++) {
            fallback[i] = Question.fromAILine("FB" + (i + 1), courseCode, topic, bank[i]);
        }
        return fallback;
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
        int idx = 0;
        while ((idx = json.indexOf(marker, idx)) != -1) {
            // Skip keys like "reasoning_content":
            if (idx == 0 || json.charAt(idx - 1) != '_') {
                break;
            }
            idx += marker.length();
        }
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