package eduhelper.wix1002;
public class GoldTutor extends Tutor {
    
    public GoldTutor(String id, String userName, String pw, String contactInfo)
                     throws InvalidInputException {
        
        super(id, userName, pw, contactInfo);
        
    }
    
    //gold tutor max limit of tution fees
    @Override
    public double getMaxAllowedRate(){
        return 15.0;
    }
    
}
