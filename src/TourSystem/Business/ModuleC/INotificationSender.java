package TourSystem.Business.ModuleC;

public interface INotificationSender {
    void Send(String recipinent, String subject, String message);
}
