import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Scanner;

public class ExistingUser {
    private static final String USER_FILE = "user.txt";

    public static void authenticateExistingUser() throws FileNotFoundException {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your name: ");
        String userName = scanner.nextLine();

        if (isUserExists(userName)) {
            String password = promptForPassword();
            String secretCode = promptForSecretCode();
            String hashedPassword = hash(password);
            String hashedSecretCode = hash(secretCode);

            if (authenticateUser(userName, hashedPassword, hashedSecretCode)) {
                System.out.println("Authentication successful. Welcome, " + userName + "!");

                // After successful registration, allow the user to perform SQL operations
                performSQLQueries(userName);
            } else {
                System.out.println("Authentication failed.");
            }
        } else {
            System.out.println("User does not exist. Authentication failed.");
        }
    }

    private static String promptForPassword() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your password: ");
        return scanner.nextLine();
    }

    private static String promptForSecretCode() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your secret code: ");
        return scanner.nextLine();
    }

    private static String hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(input.getBytes());

            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }

            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available.", e);
        }
    }

    private static boolean isUserExists(String userName) {
        try (Scanner scanner = new Scanner(new File(USER_FILE))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                String[] userData = line.split(",");
                if (userData.length >= 1) {
                    String storedUserId = userData[0];
                    if (storedUserId.equals(userName)) {
                        return true; // User exists
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false; // User does not exist
    }

    private static boolean authenticateUser(String userName, String password, String secretCode) {
        try (Scanner scanner = new Scanner(new File(USER_FILE))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                String[] userData = line.split(",");
                if (userData.length == 3) {
                    String storedUserId = userData[0];
                    String storedPassword = userData[1];
                    String storedSecretCode = userData[2];

                    if (storedUserId.equals(userName) && storedPassword.equals(password) && storedSecretCode.equals(secretCode)) {
                        return true; // User authenticated
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return false; // Authentication failed
    }

    private static void performSQLQueries(String userName) throws FileNotFoundException {
        Scanner scanner = new Scanner(System.in);
        String query;

        while (true) {
            System.out.print("Enter a SQL query (or 'exit' to quit): ");
            query = scanner.nextLine().trim();

            if (query.equalsIgnoreCase("exit")) {
                break;
            }

            SQLExecutor.executeSQLQuery(userName, query);
        }
    }
}
