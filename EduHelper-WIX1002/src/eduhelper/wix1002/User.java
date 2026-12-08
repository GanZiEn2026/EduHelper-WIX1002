package eduhelper.wix1002;

public abstract class User {

    String userId; // T001/S001
    String name;
    String password;
    String courseCode; // WIX1002
    String contact;
    String teachingMode; // "Online", "Physical", or "Either"

    // registration constructor (step 2)
    // user only give name, password and contact
    // courseCode empty (chosen later)
    public User(String id, String userName, String pw, String contactInfo) {
        userId = id;
        name = userName;
        password = pw;
        courseCode = ""; // not chosen yet
        contact = contactInfo;
        teachingMode = "Online"; // default until chosen
    }

    // called when user pick a course
    public void setCourseCode(String course) {
        courseCode = course;
    }

    // called when user picks Online, Physical, or Either
    public void setTeachingMode(String mode) {
        if (mode != null && !mode.trim().isEmpty()) {
            teachingMode = mode.trim();
        }
    }

    // every subclass writes its own method (polymorphism)
    public abstract String getRoleSummary();

    // check if password typed is correct
    public boolean checkPassword(String input) {
        return input.equals(password);
    }
}