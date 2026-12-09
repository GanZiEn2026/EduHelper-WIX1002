/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

/**
 *
 * @author User
 */
//tutor is parent class for goldtuto and standardtuto
//tutor also sub class of User
public abstract class Tutor extends User {
    
    int diagnosticScore; //score from diagnostic quiz(0-20)
    double hourlyRate;   //money/hr for tutor charge
    double ratingSum;    //total for all star ratings given
    int ratingCount;     //how many ratings were given
    
    //passMark: at least score 16 questions to become tutor
    //16-17 = StandardTutor, 18-20 = GoldTutor
    static int passMark = 16;
    
    //registration for tutor
    public Tutor(String id, String userName, String pw, String contactInfo)
                 throws InvalidInputException {
        
        super(id, userName, pw ,contactInfo);
        diagnosticScore = 0;
        hourlyRate = 0;
        ratingSum = 0;
        ratingCount = 0;
    }
            
    //Goldtutor retrun 15.0 per hr and StandardTutor return 10.0 per hr
    public abstract double getMaxAllowedRate();
    
    //own version of getRoleSummary() from User
    @Override
    public String getRoleSummary(){
        return "Tutor: " + name + " (" + userId + ")"
             + " | Rate: RM" + hourlyRate + "/hr"
             + " | Average rating: " + getAverageRating() + "/5";
    }
    
    public void setDiagnosticResult(int score)throws InvalidInputException{
        if(score <passMark){
            throw new InvalidInputException(
            "Diagnostic score "+score+"/20 is below the pass mark 16. Tutor is not qualified.");
        }
        if (score > 20) {
            throw new InvalidInputException("Diagnostic score cannot be more than 20.");
        }
        
        diagnosticScore = score;
    }
    
    //tutor set rate used in standardTutor & Goldtutor part
    public void setCourseRate(double rate)throws InvalidInputException{
        if(rate > getMaxAllowedRate()){
            throw new InvalidInputException(
            "Rate RM" + rate + " is too high. Maximum allowed is RM" + getMaxAllowedRate() + ".");
        }
        hourlyRate = rate;
    }
    
    //Add star rating (1 to 5) to the totals
    //!!!need to be change!!!
    public void updateRating(int stars){
        if (stars >= 1 && stars <= 5) {
            ratingSum = ratingSum + stars;
            ratingCount = ratingCount + 1;
        }
    }
    
    //Average stars
    public double getAverageRating(){
        if(ratingCount==0){
            return 0;
        }
        return ratingSum/ratingCount;
    }
    
    //check new hourly rate against the tutor fees limit
    /*public void setHourlyRate(double newRate) throws InvalidInputException{
        if(newRate>getMaxAllowedRate()){
            throw new InvalidInputException(
            "Rate RM" + newRate + " is too high. Maximum allowed is RM" + getMaxAllowedRate() + ".");
        }
        hourlyRate = newRate;
    }*/
    
    //User by FileManager put saved rating back when the program starts
    public void setRatingData(double sum, int count){
        ratingSum = sum;
        ratingCount = count;
    }
    
    //AFTER tutor finish 20 question test
    public static Tutor createTutor(String id, String userName, String pw,
            String contactInfo, int score) throws InvalidInputException{
                Tutor t;
                if(score >=18){
                    t = new GoldTutor(id,userName,pw,contactInfo);
                }else if (score >= passMark){
                    t = new StandardTutor(id, userName,pw,contactInfo);
                }else{
                    throw new InvalidInputException(
                    "Diagnostic score "+score+"/20 is below the pass mark 16. Tutor is not qualified.");
                }
                t.setDiagnosticResult(score);
                return t;
            }
    
    // Creates a tutor account RIGHT AFTER registration, before the test.
    // The score starts at 0 = "pending verification": the tutor can login
    // and browse, but Match & Negotiate and Reviews stay locked until they
    // pass the diagnostic test (Tutor.createTutor with 16+).
    // A StandardTutor object is a placeholder - the real tier is decided
    // by createTutor(...) after the test.
    public static Tutor createPendingTutor(String id, String userName, String pw,
            String contactInfo) throws InvalidInputException{
                Tutor t = new StandardTutor(id, userName, pw, contactInfo);
                t.diagnosticScore = 0;
                return t;
            }
}
