/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

//Load and save all data using plain text files

//users.txt:
//STUDENT|id|name|password|courseCode|subject|budget|test1|test2
//TUTOR|id|name|password|courseCode|diagnosticScore|hourlyRate|ratingSum|ratingCount

//session.txt
//sessionId|studentId|tutorId|agrredPrice|hours|test1|test2|rating|status
public class FileManager {
    
    //=============USERS PART==============
    //read users.txt and fill the given User[]
    public int loadUsers(User[] users){
        int count=0;
        java.io.File file = new java.io.File("users.txt");
        
        if(!file.exists()){
            return 0;
        }
        
        try{
            java.util.Scanner reader = new java.util.Scanner(file);
            while(reader.hasNextLine()){
                String line = reader.nextLine().trim();
                if(line.equals("")){
                    continue; //skip empty line
                }
                
                //Split "|" into parts
                String[] parts = line.split("\\|");
                
                //parts[0] tells STUDENT or TUTOR
                //Student
                if(parts[0].equals("STUDENT")&& parts.length >= 11){
                    Student s = new Student(parts[1],parts[2],parts[3],parts[4]);
                    s.setCourseCode(parts[5]);
                    s.setSubject(parts[6]);
                    s.setTopic(parts[7]);
                    s.setBudget(Double.parseDouble(parts[8]));
                    s.setTestScores(Integer.parseInt(parts[9]), Integer.parseInt(parts[10]));
                    users[count]=s;
                    count ++;
                }
                //Tutor
                else if(parts[0].equals("TUTOR") && parts.length >=10){
                    int score = Integer.parseInt(parts[6]);
                    double rate = Double.parseDouble(parts[7]);
                
                    //Tutor is Gold or Standard
                    try{
                        Tutor t = Tutor.createTutor(parts[1], parts[2], parts[3], parts[4], score);
                        t.setCourseCode(parts[5]);
                        t.setCourseRate(rate);
                        //pulled saved rating back 
                        t.setRatingData(Double.parseDouble(parts[8]), Integer.parseInt(parts[9]));
                        users[count] =t;
                        count++;
                    }catch(InvalidInputException e){ //!!!!!!!!!! here have problem
                        System.out.println("Skipped bad tutor line in users.txt: "+e.getMessage());
                    }
                }
            }
            reader.close();
        }catch(java.io.IOException e){
            System.out.println("Could not read users.txt: "+e.getMessage());
        }
        return count;
    }
    
    //Write all user back into users.txt
     public void saveUsers(User[] users, int userCount) {
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter("users.txt");
            for (int i = 0; i < userCount; i++) {
                User u = users[i];
                if (u instanceof Student) {
                    // Down-cast so we can read the Student-only fields.
                    Student s = (Student) u;
                    writer.println("STUDENT|" + s.userId + "|" + s.name + "|" + s.password
                            + "|" + s.contact + "|" + s.courseCode + "|" + s.subject
                            + "|" + s.topic + "|" + s.budget
                            + "|" + s.test1score + "|" + s.test2score);
                } else if (u instanceof Tutor) {
                    Tutor t = (Tutor) u;
                    writer.println("TUTOR|" + t.userId + "|" + t.name + "|" + t.password
                            + "|" + t.contact + "|" + t.courseCode + "|" + t.diagnosticScore
                            + "|" + t.hourlyRate + "|" + t.ratingSum + "|" + t.ratingCount);
                }
            }
            writer.close();
        } catch (java.io.IOException e) {
            System.out.println("Could not save users.txt: " + e.getMessage());
        }
    }
     
     //==========SESSION PART============
     
     //read sessions.txt and fill Session[] array.
     //Need the users array to find the Student and Tutor objects
     public int loadSessions(Session[] sessions, User[] users, int userCount){
         int count = 0;
         java.io.File file = new java.io.File("sessions.txt");
         
         if(!file.exists()){
             return 0;
         }
         
         try{
             java.util.Scanner reader = new java.util.Scanner(file);
             while(reader.hasNextLine()){
                 String line = reader.nextLine().trim();
                 if(line.equals("")){
                     continue;
                 }
                 
                 String[] parts = line.split("\\|");
                 if(parts.length >=9){
                     Student s = findStudentById(users, userCount, parts[1]);
                     Tutor t = findTutorById(users, userCount, parts[2]);
                     
                     Session session = new Session(parts[0],s,t,
                            Double.parseDouble(parts[3]), Integer.parseInt(parts[4]),
                            Integer.parseInt(parts[5]), Integer.parseInt(parts[6]),
                            Integer.parseInt(parts[7]), parts[8]);
                        
                        sessions[count] = session;
                        count = count + 1;
                 }
             }
             reader.close();
         }catch(java.io.IOException e){
             System.out.println("Could not read sessions.txt: "+e.getMessage());
         }
         return count;
     }
     
    // Writes all sessions back into sessions.txt.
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
     
     //============= AUTO USER ID ===============
    // Counts how many students are in the array, then makes the next id.
    public String generateStudentId(User[] users, int userCount) {
        int studentTotal = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student) {
                studentTotal = studentTotal + 1;
            }
        }
        // %03d means "pad with zeros until 3 digits": 1 -> 001, 12 -> 012.
        String id = String.format("S%03d", studentTotal + 1);
        return id;
    }
    
    //tutor
    public String generateTutorId(User[] users, int userCount) {
        int tutorTotal = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor) {
                tutorTotal = tutorTotal + 1;
            }
        }
        String id = String.format("T%03d", tutorTotal + 1);
        return id;
    }
    
    //=============Find users by ID (HELPER)================
    // The login page calls this. It checks the name and password
    // against every user loaded from users.txt.
    // Returns the matching User object, or null if nothing matches.
    public User login(User[] users, int userCount, String inputName, String inputPass) {
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            if (u.name.equalsIgnoreCase(inputName) && u.checkPassword(inputPass)) {
                return u;   // found the user - login success
            }
        }
        return null;   // wrong name or password
    }

    // Looks through the users array for a Student with this id.
    public Student findStudentById(User[] users, int userCount, String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student && users[i].userId.equals(id)) {
                return (Student) users[i];
            }
        }
        return null;   // not found
    }

    // Looks through the users array for a Tutor with this id.
    public Tutor findTutorById(User[] users, int userCount, String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Tutor && users[i].userId.equals(id)) {
                return (Tutor) users[i];
            }
        }
        return null;   // not found
    } 
    
    // ---------- REPORT ----------

    // Writes a summary report into report.txt:
    // every student's score improvement and every tutor's average rating.
    public void exportReport(User[] users, int userCount, Session[] sessions, int sessionCount) {
        try {
            java.io.PrintWriter writer = new java.io.PrintWriter("report.txt");

            writer.println("===== EduHelper Summary Report =====");
            writer.println("");

            writer.println("--- Students ---");
            for (int i = 0; i < userCount; i++) {
                if (users[i] instanceof Student) {
                    Student s = (Student) users[i];
                    writer.println(s.name + " (" + s.userId + ") : "
                            + "Pre-Test " + s.test1score + "/5, Post-Test " + s.test2score
                            + "/5, Improvement " + (s.test2score - s.test1score));
                }
            }

            writer.println("");
            writer.println("--- Tutors ---");
            for (int i = 0; i < userCount; i++) {
                if (users[i] instanceof Tutor) {
                    Tutor t = (Tutor) users[i];
                    writer.println(t.name + " (" + t.userId + ") : "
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
     
    
}
