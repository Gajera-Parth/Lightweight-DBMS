import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Scanner;

public class NewUser {
    private static final String USER_FILE = "user.txt";
    public static void registerNewUser() throws FileNotFoundException {
        createOrCheckUserFile();
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter your name: ");
        String userName = scanner.nextLine();

        if (isUserExists(userName)) {
            System.out.println("User already exists. Registration failed.");
        } else {
            String password = promptForPassword();
            String secretCode = promptForSecretCode();

            String hashedPassword = hash(password);
            String hashedSecretCode = hash(secretCode);

            if (saveUserData(userName, hashedPassword, hashedSecretCode)) {
                System.out.println("Registration successful. Welcome, " + userName + "!");

                // Create a folder for the new user
                createFolderForUser(userName);
                // After successful registration, allow the user to perform SQL operations
                performSQLQueries(userName);
            } else {
                System.out.println("Registration failed.");
            }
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

    private static boolean isUserExists(String userName) {
        try (Scanner scanner = new Scanner(new File(USER_FILE))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                String[] userData = line.split(",");
                if (userData.length >= 1) {
                    String storedUserName = userData[0];
                    if (storedUserName.equals(userName)) {
                        return true; // User already exists
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false; // User does not exist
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

    private static boolean saveUserData(String userName, String hashedPassword, String hashedTwoFactorCode) {
        try {
            File file = new File(USER_FILE);

            if (!file.exists()) {
                file.createNewFile();
            }

            try (PrintWriter writer = new PrintWriter(new FileWriter(file, true))) {
                writer.println(userName + "," + hashedPassword + "," + hashedTwoFactorCode);
            }

            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void createFolderForUser(String userName) {
        File userFolder = new File(userName);

        if (!userFolder.exists()) {
            userFolder.mkdirs();
        }
    }

    private static void createOrCheckUserFile() {
        File file = new File(USER_FILE);

        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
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
