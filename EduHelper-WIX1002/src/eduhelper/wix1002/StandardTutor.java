/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eduhelper.wix1002;

/**
 *
 * @author User
 */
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
