package eduhelper.wix1002;
//parent class for (Student;Tutor)
public abstract class User {
    
    String userId; //T001/S001
    String name;
    String password;
    String courseCode; //WIX1002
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
    
    //ever subclass writes its own method (polymorphism)
    public abstract String getRoleSummary();
    
    //check if password typedis correct
    public boolean checkPassword(String input) {
        return input.equals(password);
    }
}