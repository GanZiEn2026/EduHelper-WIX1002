package eduhelper.wix1002;
public class StandardTutor extends Tutor {
    
    public StandardTutor(String id, String userName, String pw, String course, String contact, 
                         int score, double rate) throws InvalidInputException {
        super(id, userName, pw, course, score, rate);
        contactNumber = contact; 
        
        //rule: StandardTutor need a score from 50 to 79 ***rule can be changes
        if (score <50 || score > 79){
            throw new InvalidInputException(
            "StandardTutor needs a diagnostic score between 50 and 79. Got " + score + ".");
        }
    }
    
    //Standard tutor max limit fees
    public double getMaxAllowedRate(){
        return 10.0;
    }
    
    
}
