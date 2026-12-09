package eduhelper.wix1002;

public class Session {

    String sessionId;
    Student student;
    Tutor tutor;
    double agreedPrice;
    int hours;
    int test1Score;
    int test2Score;
    int rating;
    String status; // "NEGOTIATING", "ACCEPTED", "COMPLETED", "CANCELLED"

    // Constructor when a new session starts in the NEGOTIATING stage
    public Session(String id, Student s, Tutor t, double price, int sessionHours) {
        sessionId = id;
        student = s;
        tutor = t;
        agreedPrice = price;
        hours = sessionHours;
        test1Score = (s != null) ? s.test1score : 0;
        test2Score = 0;
        rating = 0;
        status = "NEGOTIATING";
    }

    // Overloaded constructor used by FileManager when loading saved sessions from sessions.txt
    public Session(String id, Student s, Tutor t, double price, int sessionHours,
                   int t1, int t2, int savedRating, String savedStatus) {
        sessionId = id;
        student = s;
        tutor = t;
        agreedPrice = price;
        hours = sessionHours;
        test1Score = t1;
        test2Score = t2;
        rating = savedRating;
        status = savedStatus;
    }

    // Updates agreed price and marks the booking as ACCEPTED after negotiation succeeds
    public void acceptSession(double finalPrice, int sessionHours) {
        agreedPrice = finalPrice;
        hours = sessionHours;
        status = "ACCEPTED";
    }

    // Marks the session as CANCELLED if negotiation fails
    public void cancelSession() {
        status = "CANCELLED";
    }

    // Records Pre-Test 1 and Post-Test 2 scores on both Session and Student
    public void recordTestScores(int t1, int t2) {
        test1Score = t1;
        test2Score = t2;
        if (student != null) {
            student.setTestScores(t1, t2);
        }
    }

    // Records student rating (1-5 stars), updates Tutor's rating, and sets status to COMPLETED
    public void completeSession(int stars) throws InvalidInputException {
        if (stars < 1 || stars > 5) {
            throw new InvalidInputException("Rating must be between 1 and 5 stars. Got: " + stars);
        }
        rating = stars;
        status = "COMPLETED";
        if (tutor != null) {
            tutor.updateRating(stars);
        }
        // Bug 1: the learning round is finished. Reset the student so they
        // can start a fresh round (new Test 1 -> new match -> new session).
        // Their old scores stay safe in the completed session record above.
        if (student != null) {
            student.setTestScores(0, 0);
            student.resetRound();
        }
    }

    // Calculates total session fee (hourly agreedPrice * hours)
    public double getTotalCost() {
        return agreedPrice * hours;
    }

    // Calculates learning score improvement (Post-Test 2 minus Pre-Test 1)
    public int getScoreImprovement() {
        return test2Score - test1Score;
    }

    // Displays formatted session details in the console
    public String getSessionSummary() {
        String studentInfo = (student != null) ? student.name + " (" + student.userId + ")" : "Unknown Student";
        String tutorInfo = (tutor != null) ? tutor.name + " (" + tutor.userId + ")" : "Unknown Tutor";
        return "Session [" + sessionId + "] | Status: " + status
             + "\n   Student: " + studentInfo + " | Tutor: " + tutorInfo
             + "\n   Rate: RM" + agreedPrice + "/hr x " + hours + " hr(s) = RM" + getTotalCost()
             + "\n   Pre-Test 1: " + test1Score + "/5 | Post-Test 2: " + test2Score + "/5"
             + " (Improvement: +" + getScoreImprovement() + ")"
             + "\n   Rating: " + (rating > 0 ? rating + "/5 stars" : "Not rated yet");
    }

    // Formats the session as a pipe-delimited line for sessions.txt
    public String toFileString() {
        String sId = (student != null) ? student.userId : "NONE";
        String tId = (tutor != null) ? tutor.userId : "NONE";
        return sessionId + "|" + sId + "|" + tId + "|" + agreedPrice + "|"
             + hours + "|" + test1Score + "|" + test2Score + "|" + rating + "|" + status;
    }
    
    
    public int getRoundsLeft() {
        if (status != null && status.contains(":")) {
            try {
                return Integer.parseInt(status.split(":")[1]);
            } catch (NumberFormatException e) {
                return 3;
            }
        }
        return 3;
    }

    public boolean isPendingTutor() {
        return status != null && status.startsWith("PENDING_TUTOR");
    }

    public boolean isPendingStudent() {
        return status != null && status.startsWith("PENDING_STUDENT");
    }

    public void sendOfferToTutor(double offer, int sessionHours, int roundsLeft) {
        this.agreedPrice = offer;
        this.hours = sessionHours;
        this.status = "PENDING_TUTOR:" + roundsLeft;
    }

    public void sendCounterToStudent(double counterOffer, int roundsLeft) {
        if (roundsLeft <= 0) {
            cancelSession();
        } else {
            this.agreedPrice = counterOffer;
            this.status = "PENDING_STUDENT:" + roundsLeft;
        }
    }

    // ==================== NEGOTIATION CHAT LOG (bug 2) ====================
    // Records every offer / counter / accept / decline as a conversation.
    // The chat is PERSISTED to negotiation_chat.txt so the student AND the
    // tutor both see the full history, even after closing the app - it
    // works like a real chat dialog box shared between the two sides.
    private StringBuilder chat = new StringBuilder();
    private boolean chatLoaded = false;

    // Loads this session's saved conversation from the shared chat file.
    private void loadChat() {
        if (chatLoaded) {
            return;   // already loaded for this object
        }
        chatLoaded = true;
        java.io.File f = new java.io.File("negotiation_chat.txt");
        if (!f.exists()) {
            return;
        }
        try {
            java.util.Scanner sc = new java.util.Scanner(f);
            StringBuilder found = new StringBuilder();
            boolean mine = false;
            while (sc.hasNextLine()) {
                String line = sc.nextLine();
                if (line.startsWith("### ")) {
                    // a session block header: ### SES001
                    mine = line.equals("### " + sessionId);
                    if (mine) {
                        found = new StringBuilder();
                    }
                } else if (mine && !line.isEmpty()) {
                    if (found.length() > 0) {
                        found.append("\n");
                    }
                    found.append(line);
                }
            }
            sc.close();
            chat = found;
        } catch (java.io.IOException e) {
            // no chat saved yet - start empty
        }
    }

    // Saves this session's conversation back to the shared chat file
    // (replaces this session's block, keeps all the other sessions').
    public void saveChat() {
        try {
            java.io.File f = new java.io.File("negotiation_chat.txt");
            StringBuilder out = new StringBuilder();
            StringBuilder current = new StringBuilder();
            String currentId = null;
            boolean replaced = false;

            if (f.exists()) {
                java.util.Scanner sc = new java.util.Scanner(f);
                while (sc.hasNextLine()) {
                    String line = sc.nextLine();
                    if (line.startsWith("### ")) {
                        // finish the previous block
                        if (currentId != null) {
                            if (currentId.equals(sessionId)) {
                                out.append(serializeChat());
                                replaced = true;
                            } else {
                                out.append(current);
                            }
                        }
                        current = new StringBuilder(line).append("\n");
                        currentId = line.substring(4);
                    } else {
                        current.append(line).append("\n");
                    }
                }
                sc.close();
                // finish the last block
                if (currentId != null) {
                    if (currentId.equals(sessionId)) {
                        out.append(serializeChat());
                        replaced = true;
                    } else {
                        out.append(current);
                    }
                }
            }

            if (!replaced) {
                out.append(serializeChat());
            }
            java.io.PrintWriter w = new java.io.PrintWriter(f);
            w.print(out.toString());
            w.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not save negotiation chat: " + e.getMessage());
        }
    }

    // "### SES001" header followed by the message lines.
    private String serializeChat() {
        return "### " + sessionId + "\n" + chat + "\n";
    }

    private void log(String speaker, String message) {
        loadChat();   // make sure we have the saved history first
        if (chat.length() > 0) {
            chat.append("\n");
        }
        chat.append("[").append(speaker).append("] ").append(message);
        saveChat();   // persist immediately so the other side can read it
    }

    // Called when the student sends an offer.
    public void logStudentOffer(Student s, double offer, int hours) {
        log(s.name + " (Student)", "I would like " + hours + " hour(s) of tutoring at RM"
                + String.format("%.2f", offer) + "/hr.");
    }

    // Called when the tutor counters.
    public void logTutorCounter(Tutor t, double counter) {
        log(t.name + " (Tutor)", "How about RM" + String.format("%.2f", counter)
                + "/hr instead? That reflects my qualification and rating.");
    }

    // Called when the tutor accepts the student's offer.
    public void logTutorAccept(Tutor t) {
        log(t.name + " (Tutor)", "Deal! RM" + String.format("%.2f", agreedPrice)
                + "/hr works for me. See you in class!");
    }

    // Called when the student accepts the tutor's counter.
    public void logStudentAccept(Student s) {
        log(s.name + " (Student)", "RM" + String.format("%.2f", agreedPrice)
                + "/hr sounds fair. Accepted!");
    }

    // Called when the tutor declines.
    public void logTutorDecline(Tutor t) {
        log(t.name + (t != null ? " (Tutor)" : ""), "Sorry, I can't take this session at the moment.");
    }

    // The full conversation so far (shown in a chat box on both screens).
    // Loads from the shared file so BOTH users always see every message.
    public String getChatLog() {
        loadChat();
        if (chat.length() == 0) {
            return "(No messages yet - the negotiation just started.)";
        }
        return chat.toString();
    }

    // Restores the log after loading a session from file.
    public void restoreChat(String saved) {
        chat = new StringBuilder(saved == null ? "" : saved);
        chatLoaded = true;
    }

    // Builds the "what happens next" guide for the CURRENT side.
    public String getNextStepGuide(boolean forStudent) {
        if (status.equals("ACCEPTED")) {
            return "Deal confirmed at RM" + String.format("%.2f", agreedPrice) + "/hr! "
                    + (forStudent
                        ? "Next: attend your session, then take Test 2 in 'Test & Diagnostic'."
                        : "Next: prepare exercises with the AI briefing, then arrange the class with the student's contact.");
        }
        if (status.equals("COMPLETED")) {
            return "Session completed. Student rated it " + rating + "/5. Thanks both!";
        }
        if (status.equals("CANCELLED")) {
            return "This negotiation was declined/cancelled. You can start a new one with another tutor.";
        }
        if (isPendingTutor()) {
            return forStudent
                ? "Waiting for " + (tutor != null ? tutor.name : "the tutor")
                  + " to reply to your RM" + String.format("%.2f", agreedPrice) + "/hr offer. "
                  + "Check back later - you will see their answer here."
                : "The student is waiting for YOUR reply. Accept, counter, or decline above.";
        }
        if (isPendingStudent()) {
            return forStudent
                ? (tutor != null ? tutor.name : "The tutor") + " countered with RM"
                  + String.format("%.2f", agreedPrice) + "/hr. Accept it below, or make a new offer."
                : "You countered at RM" + String.format("%.2f", agreedPrice)
                  + "/hr. Waiting for the student to respond.";
        }
        return "Ready to start: the student can send the first offer.";
    }
}
