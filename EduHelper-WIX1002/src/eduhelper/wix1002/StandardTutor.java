package eduhelper.wix1002;
public class StandardTutor extends Tutor {
    
    public StandardTutor(String id, String userName, String pw, String contactInfo)
                         throws InvalidInputException {
        super(id, userName, pw, contactInfo);
        
    }
    
    //Standard tutor max limit fees
    @Override
    public double getMaxAllowedRate(){
        return 10.0;
    }
    
    
}
