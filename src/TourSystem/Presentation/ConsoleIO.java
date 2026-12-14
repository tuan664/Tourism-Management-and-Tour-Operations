package TourSystem.Presentation;

import java.util.Scanner;

public class ConsoleIO {
    private final Scanner sc = new Scanner(System.in);

    public String readLine(String prompt){
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    public int readInt(String prompt){
        while (true){
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Vui lòng nhập nhập một số nguyên");
            }
        }
    }

    public boolean confirm(String prompt){
        return readLine(prompt + " (y/n)").equalsIgnoreCase("y");
    }
}
