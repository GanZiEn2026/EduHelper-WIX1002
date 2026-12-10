package eduhelper.wix1002;

// Load and save all data using plain text files

// users.txt:
// STUDENT|id|name|password|contact|courseCode|subject|topic|budget|test1|test2|test1Done|teachingMode
// TUTOR|id|name|password|contact|courseCode|diagnosticScore|hourlyRate|ratingSum|ratingCount|teachingMode

// sessions.txt:
// sessionId|studentId|tutorId|agreedPrice|hours|test1|test2|rating|status
public class FileManager {

    // ============= USERS PART ==============
    // read users.txt and fill the given User[]
    public int loadUsers(User[] users) {
        int count = 0;
        java.io.File file = new java.io.File("users.txt");

        if (!file.exists()) {
            return 0;
        }

        try {
            java.util.Scanner reader = new java.util.Scanner(file);
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (line.equals("")) {
                    continue; // skip empty line
                }

                // Split "|" into parts
                String[] parts = line.split("\\|");
                
                //parts[0] tells STUDENT or TUTOR
                //Student (13 fields = includes teachingMode,
                //         12 fields = test1Done flag,
                //         11 fields = old format without it - all load)
                if(parts[0].equals("STUDENT") && parts.length >= 11){
                    Student s = new Student(parts[1],parts[2],parts[3],parts[4]);
                    s.setCourseCode(parts[5]);
                    s.setSubject(parts[6]);
                    s.setTopic(parts[7]);
                    s.setBudget(Double.parseDouble(parts[8]));
                    s.setTestScores(Integer.parseInt(parts[9]), Integer.parseInt(parts[10]));
                    // "1" in column 11 means Test 1 was taken (even with score 0).
                    // Old lines without this column keep working (score>0
                    // still implies done via isTest1Done()).
                    if (parts.length >= 12 && parts[11].equals("1")) {
                        s.markTest1Done();
                    }
                    if (parts.length >= 13 && !parts[12].trim().isEmpty()) {
                        s.setTeachingMode(parts[12].trim());
                    }
                    users[count]=s;
                    count ++;
                }
                // Tutor
                else if (parts[0].equals("TUTOR") && parts.length >= 10) {
                    int score = Integer.parseInt(parts[6]);
                    double rate = Double.parseDouble(parts[7]);

                    try {
                        Tutor t;
                        if (score == 0) {
                            t = Tutor.createPendingTutor(parts[1], parts[2], parts[3], parts[4]);
                        } else {
                            // Score 16-17 -> StandardTutor, 18-20 -> GoldTutor
                            t = Tutor.createTutor(parts[1], parts[2], parts[3], parts[4], score);
                        }
                        t.setCourseCode(parts[5]);
                        if (rate > 0) {
                            t.setCourseRate(rate);
                        }
                        t.setRatingData(Double.parseDouble(parts[8]), Integer.parseInt(parts[9]));
                        if (parts.length >= 11) {
                            t.setTeachingMode(parts[10]);
                        }
                        users[count] = t;
                        count++;
                    } catch (InvalidInputException e) {
                        System.out.println("Skipped bad tutor line in users.txt: " + e.getMessage());
                    }
                }
            }
            reader.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not read users.txt: " + e.getMessage());
        }
        return count;
    }

    // Write all users back into users.txt
    public void saveUsers(User[] users, int userCount) {
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter("users.txt");
            for (int i = 0; i < userCount; i++) {
                User u = users[i];
                if (u instanceof Student) {
                    Student s = (Student) u;
                    String mode = (s.teachingMode == null || s.teachingMode.trim().isEmpty())
                            ? "Online" : s.teachingMode.trim();
                    writer.println("STUDENT|" + s.userId + "|" + s.name + "|" + s.password
                            + "|" + s.contact + "|" + s.courseCode + "|" + s.subject
                            + "|" + s.topic + "|" + s.budget
                            + "|" + s.test1score + "|" + s.test2score
                            + "|" + (s.isTest1Done() ? "1" : "0")
                            + "|" + mode);
                } else if (u instanceof Tutor) {
                    Tutor t = (Tutor) u;
                    writer.println("TUTOR|" + t.userId + "|" + t.name + "|" + t.password
                            + "|" + t.contact + "|" + t.courseCode + "|" + t.diagnosticScore
                            + "|" + t.hourlyRate + "|" + t.ratingSum + "|" + t.ratingCount
                            + "|" + t.teachingMode);
                }
            }
            writer.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not save users.txt: " + e.getMessage());
        }
    }

    // ========== SESSION PART ============

    public int loadSessions(Session[] sessions, User[] users, int userCount) {
        int count = 0;
        java.io.File file = new java.io.File("sessions.txt");

        if (!file.exists()) {
            return 0;
        }

        try {
            java.util.Scanner reader = new java.util.Scanner(file);
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (line.equals("")) {
                    continue;
                }

                String[] parts = line.split("\\|");
                if (parts.length >= 9) {
                    Student s = findStudentById(users, userCount, parts[1]);
                    Tutor t = findTutorById(users, userCount, parts[2]);

                    Session session = new Session(parts[0], s, t,
                            Double.parseDouble(parts[3]), Integer.parseInt(parts[4]),
                            Integer.parseInt(parts[5]), Integer.parseInt(parts[6]),
                            Integer.parseInt(parts[7]), parts[8]);

                    sessions[count] = session;
                    count = count + 1;
                }
            }
            reader.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not read sessions.txt: " + e.getMessage());
        }
        return count;
    }

    public void saveSessions(Session[] sessions, int sessionCount) {
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter("sessions.txt");
            for (int i = 0; i < sessionCount; i++) {
                writer.println(sessions[i].toFileString());
            }
            writer.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not save sessions.txt: " + e.getMessage());
        }
    }

    // ============= AUTO USER ID ===============
    public String generateStudentId(User[] users, int userCount) {
        int studentTotal = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                studentTotal = studentTotal + 1;
            }
        }
        return String.format("S%03d", studentTotal + 1);
    }

    public String generateTutorId(User[] users, int userCount) {
        int tutorTotal = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                tutorTotal = tutorTotal + 1;
            }
        }
        return String.format("T%03d", tutorTotal + 1);
    }

    // ============= Find users by ID (HELPER) ================
    public User login(User[] users, int userCount, String inputName, String inputPass) {
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u.name.equalsIgnoreCase(inputName) && u.checkPassword(inputPass)) {
                return u;
            }
        }
        return null;
    }

    public Student findStudentById(User[] users, int userCount, String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student && users[i].userId.equals(id)) {
                return (Student) users[i];
            }
        }
        return null;
    }

    public Tutor findTutorById(User[] users, int userCount, String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor && users[i].userId.equals(id)) {
                return (Tutor) users[i];
            }
        }
        return null;
    }

    // ---------- REPORT ----------
    public void exportReport(User[] users, int userCount, Session[] sessions, int sessionCount) {
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter("report.txt");

            writer.println("===== EduHelper Summary Report =====");
            writer.println("");

            writer.println("--- Students ---");
            for (int i = 0; i < userCount; i++) {
                if (users[i] instanceof Student) {
                    Student s = (Student) users[i];
                    writer.println(s.name + " (" + s.userId + ") [" + s.teachingMode + "] : "
                            + "Pre-Test " + s.test1score + "/5, Post-Test " + s.test2score
                            + "/5, Improvement " + (s.test2score - s.test1score));
                }
            }

            writer.println("");
            writer.println("--- Tutors ---");
            for (int i = 0; i < userCount; i++) {
                if (users[i] instanceof Tutor) {
                    Tutor t = (Tutor) users[i];
                    writer.println(t.name + " (" + t.userId + ") [" + t.teachingMode + "] : "
                            + "Average rating " + t.getAverageRating() + "/5 from "
                            + t.ratingCount + " rating(s)");
                }
            }

            writer.println("");
            writer.println("--- Sessions ---");
            for (int i = 0; i < sessionCount; i++) {
                Session se = sessions[i];
                writer.println(se.sessionId + " : " + se.status
                        + " | Total cost RM" + se.getTotalCost()
                        + " | Score improvement " + se.getScoreImprovement());
            }

            writer.close();
            System.out.println("Report exported to report.txt");
        } catch (java.io.IOException e) {
            System.out.println("Could not write report.txt: " + e.getMessage());
        }
    }

    // ---------- SESSION RECEIPT ----------
    public String exportSessionReceipt(Session se) {
        String fileName = "receipt_" + se.sessionId + ".txt";
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter(fileName);
            writer.println(buildReceiptText(se));
            writer.println("Thank you for using EduHelper!");
            writer.close();
            System.out.println("Receipt saved to " + fileName);
        } catch (java.io.IOException e) {
            System.out.println("Could not write receipt: " + e.getMessage());
            fileName = null;
        }
        return fileName;
    }

    public String buildReceiptText(Session se) {
        String nl = "\n";
        String text = "==========================================" + nl
                + "        EDUHELPER SESSION RECEIPT         " + nl
                + "==========================================" + nl
                + "Session ID   : " + se.sessionId + nl
                + "Status       : " + se.status + nl
                + nl
                + "--- People ---" + nl;
        if (se.student != null) {
            text = text + "Student      : " + se.student.name + " (" + se.student.userId + ")" + nl
                    + "Mode Pref    : " + se.student.teachingMode + nl
                    + "Contact      : " + se.student.contact + nl;
        }
        if (se.tutor != null) {
            text = text + "Tutor        : " + se.tutor.name + " (" + se.tutor.userId + ")" + nl
                    + "Mode Pref    : " + se.tutor.teachingMode + nl
                    + "Contact      : " + se.tutor.contact + nl;
        }
        text = text + nl
                + "--- Payment ---" + nl
                + "Agreed rate  : RM" + se.agreedPrice + "/hr" + nl
                + "Hours        : " + se.hours + nl
                + "TOTAL        : RM" + se.getTotalCost() + nl
                + nl
                + "--- Learning Record ---" + nl
                + "Pre-Test 1   : " + se.test1Score + "/5" + nl
                + "Post-Test 2  : " + se.test2Score + "/5" + nl
                + "Improvement  : " + se.getScoreImprovement() + " point(s)" + nl
                + nl
                + "--- Review ---" + nl
                + (se.rating > 0 ? "Rating       : " + se.rating + "/5 stars" : "Rating       : Not rated yet") + nl
                + "==========================================";
        return text;
    }
}

