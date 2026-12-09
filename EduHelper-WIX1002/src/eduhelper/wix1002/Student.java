/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;


//student sub class of User
//store extra data: subject, budget, two test score
//Course and topic chosen AFTER registraion
public class Student extends User {
    //protected= sutdent class and same file class all can use these string
    String subject;
    String topic;
    double budget;
    int test1score;
    int test2score;
    boolean test1Done;   // true once Test 1 has been TAKEN (even with 0/5)
    
    //Registration
    public Student(String id, String userName, String pw, String contactInfo){
        super(id, userName, pw, contactInfo);
        subject = ""; //chosen later
        topic = "";  //chosen later
        budget = 0; //chosen later
        test1score =0;
        test2score =0;
        test1Done = false;
           
    }
    
    //own version of getDoleSummary() from User
    @Override
    public String getRoleSummary(){
        return "Student: " + name + " (" + userId + ")"
             + " | Subject: " + subject
             + " | Budget: RM" + budget
             + " | Pre-Test: " + test1score + "/5"
             + " | Post-Test: " + test2score + "/5";
    }
    
    //student pick course
    public void setSubject(String subj){
        subject = subj;
    }
    
    //student pick topic
    public void setTopic(String chosenTopic){
        topic = chosenTopic;
    }
    
    //student enter thier budget
    public void setBudget(double money){
        budget = money;
    }
    
    //save the test score
    public void setTestScores(int t1, int t2){
        test1score = t1;
        test2score = t2;
    }
    
    // Marks that Test 1 has been TAKEN. This unlocks Match & Negotiate
    // even when the score is 0/5 (all answers wrong still counts as done).
    public void markTest1Done(){
        test1Done = true;
    }

    public boolean isTest1Done(){
        return test1Done || test1score > 0;
    }

    // Bug 1: called when a session COMPLETES. Clears the round so the
    // student can start a fresh one (new Test 1 -> new match -> new session).
    // The completed session keeps the old scores in its own record.
    public void resetRound(){
        test1Done = false;
    }
}
