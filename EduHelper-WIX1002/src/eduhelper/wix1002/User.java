package eduhelper.wix1002;

public abstract class User {
    
    String userId;
    String name;
    String password;
    String courseCode;
    String contactNumber;
    
    // 5-parameter constructor (with contactNumber)
    public User(String id, String userName, String pw, String course, String contact) {
        userId = id;
        name = userName;
        password = pw;
        courseCode = course;
        contactNumber = contact;
    }

    // 4-parameter constructor (for existing code without contactNumber)
    public User(String id, String userName, String pw, String course) {
        this(id, userName, pw, course, "Not provided");
    }
    
    public abstract String getRoleSummary();
    
    public boolean checkPassword(String input) {
        return input.equals(password);
    }
}