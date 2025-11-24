import java.io.FileNotFoundException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws FileNotFoundException {

        while (true) {
                System.out.println("Lightweight DBMS Prototype");
                System.out.println("1. Existing User");
                System.out.println("2. New User");
                System.out.println("3. Exit");
                System.out.print("Choose an option:");
                Scanner scanner = new Scanner(System.in);
                int choice = scanner.nextInt();

                switch (choice) {
                    case 1:
                        ExistingUser.authenticateExistingUser();
                        break;
                    case 2:
                        NewUser.registerNewUser();
                        break;
                    case 3:
                        System.out.println("Exiting...");
                        System.exit(0);
                    default:
                        System.out.println("Invalid choice. Please choose a valid option.");
                }
            }
    }
}
