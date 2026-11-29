package eduhelper.wix1002;
public class GoldTutor extends Tutor {
    
    public GoldTutor(String id, String userName, String pw, String course, String contact,
                     int score, double rate) throws InvalidInputException {
        
        super(id, userName, pw, course, score, rate);
        this.contactNumber = contact;
        
        if (score <80){
            throw new InvalidInputException(
            "GoldTutor needs a diagnostic score of 80 or more. Got " + score + ".");
        }
    }
    
    //gold tutor max limit of tution fees
    public double getMaxAllowedRate(){
        return 15.0;
    }
    
}
