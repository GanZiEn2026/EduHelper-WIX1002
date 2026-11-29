package eduhelper.wix1002;

/**
 *
 * @author User
 */

//parent class for(Student and Tutor)
public abstract class User {
    
    String userId; //T001/S001
    String name;
    String password;
    String courseCode;//WIX1002
    String contact;
    
    //registration constructor (step 2)
    //user only give name,password and contact
    //courseCode empty (choosen later)
    
    public User(String id, String userName, String pw, String contactInfo){
        userId = id;
        name = userName;
        password = pw;
        courseCode = ""; //not chosen yet
        contact = contactInfo;
    }
    
    //called when user pick a course
    public void setCourseCode(String course){
        courseCode = course;
        contactNumber = contact;
    }
    
    //ever subclass writes its own method (polymorphism)
    public abstract String getRoleSummary();
    
    //check if password typedis correct
    public boolean checkPassword(String input) {
        return input.equals(password);
    }
}