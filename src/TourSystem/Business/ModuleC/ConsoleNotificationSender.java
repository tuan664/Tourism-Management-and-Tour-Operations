package TourSystem.Business.ModuleC;

public class ConsoleNotificationSender implements INotificationSender{
    @Override
    public void Send(String recipient, String subject, String message){
        System.out.println("=== DEMO NOTIFICATION ===");
        System.out.println("To: " + recipient);
        System.out.println("Subject: " + subject);
        System.out.println("Body: " + message);
        System.out.println("============================");
    }
}
