import TourSystem.Presentation.MainConsole;
import TourSystem.Presentation.DesktopApp;
import java.awt.GraphicsEnvironment;

public class App {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless() || (args.length > 0 && "--console".equalsIgnoreCase(args[0]))) {
            new MainConsole().run();
            return;
        }
        DesktopApp.launch();
    }
}
