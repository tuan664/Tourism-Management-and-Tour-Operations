package TourSystem.Business.ModuleC;

import java.security.SecureRandom;

public class OTPGenerator {
    private final int length;
    private final SecureRandom random = new SecureRandom();
    
    public OTPGenerator(int length){
        this.length = length;
    }

    public String generate(){
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++){
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
