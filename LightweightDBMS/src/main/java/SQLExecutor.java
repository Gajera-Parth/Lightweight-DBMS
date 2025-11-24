import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SQLExecutor {
    public static void executeSQLQuery(String userName, String query) {
        // Split the query into individual statements if necessary
        String[] statements = query.split(";");

        for (String statement : statements) {
            statement = statement.trim();

            if (statement.toLowerCase().startsWith("update")) {
                // Parse the UPDATE statement
                try {
                    if (parseUpdateStatement(userName, statement)) {
                        System.out.println("Data updated successfully.");
                    } else {
                        System.out.println("Failed to update data.");
                    }
                } catch (FileNotFoundException e) {
                    throw new RuntimeException(e);
                }
            } else if (statement.toLowerCase().startsWith("delete from")) {
                // Parse the DELETE statement
                if (parseDeleteStatement(userName, statement)) {
                    System.out.println("Data deleted successfully.");
                } else {
                    System.out.println("Failed to delete data.");
                }
            } else if (statement.toLowerCase().startsWith("insert into")) {
                // Parse the INSERT statement
                if (parseInsertStatement(userName, statement)) {
                    System.out.println("Data Inserted successfully.");
                } else {
                    System.out.println("Failed to insert data.");
                }

            } else if (statement.toLowerCase().startsWith("create table")) {
                if (parseCreateTableStatement(userName, statement)) {
                    System.out.println("Table created successfully.");
                } else {
                    System.out.println("Failed to create the table.");
                }
            } else if (statement.toLowerCase().startsWith("select * from")) {
                // Parse and execute the SELECT statement
                String tableName = extractTableName(statement);
                selectAll(userName, tableName);
            } else if (statement.toLowerCase().startsWith("select")) {
                // Parse and execute the SELECT statement with conditions
                parseSelectStatement(userName, statement);
            } else {
                System.out.println("Unsupported SQL statement: " + statement);
            }
        }
    }

    private static String extractTableName(String selectStatement) {
        // Extract the table name from the SELECT statement
        Pattern pattern = Pattern.compile("select \\* from (\\w+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(selectStatement);

        if (matcher.find()) {
            return matcher.group(1);
        }

        throw new IllegalArgumentException("Invalid SELECT statement format.");
    }

    private static boolean parseCreateTableStatement(String userName, String statement) {
        // Regular expression pattern to match the CREATE TABLE statement
        Pattern pattern = Pattern.compile("create table (\\w+) \\((.+)\\)");
        Matcher matcher = pattern.matcher(statement.toLowerCase());

        if (matcher.matches()) {
            String tableName = matcher.group(1);
            String columns = matcher.group(2);

            // Check if a file with a similar name exists in the user's folder
            File userFolder = new File(userName);
            File tableFile = new File(userFolder, tableName + ".parth");

            if (tableFile.exists()) {
                System.out.println("Table with the same name already exists.");
                return false;
            } else {
                try {
                    // Create the .parth file and write column names to it
                    FileWriter writer = new FileWriter(tableFile);
                    writer.write(columns);
                    writer.close();
                    return true;
                } catch (IOException e) {
                    e.printStackTrace();
                    return false;
                }
            }
        }

        return false;
    }

    private static boolean parseInsertStatement(String userName, String statement) {
        // Regular expression pattern to match the INSERT INTO statement
        Pattern pattern = Pattern.compile("insert into (\\w+) \\((.+)\\) values \\((.+)\\)");
        // Note the semicolon in the pattern
        Matcher matcher = pattern.matcher(statement.toLowerCase());

        if (matcher.matches()) {
            String tableName = matcher.group(1);
            String columns = matcher.group(2);
            String values = matcher.group(3);

            // Check if the .parth file for the table exists
            File userFolder = new File(userName);
            File tableFile = new File(userFolder, tableName + ".parth");

            if (!tableFile.exists()) {
                System.out.println("Table does not exist.");
                return false;
            }

            // Read the column names from the .parth file
            String columnNames = null;
            try (BufferedReader reader = new BufferedReader(new FileReader(tableFile))) {
                columnNames = reader.readLine();
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }

            String[] inputColumns = columns.split(",");
            String[] inputValues = values.split(",");

            // Check if the count of columns and values match
            if (inputColumns.length != inputValues.length) {
                System.out.println("Columns and values count do not match.");
                return false;
            }

            // Check if the input column names exist in the table
            for (String inputColumn : inputColumns) {
                if (!columnNames.contains(inputColumn.trim())) {
                    System.out.println("Column " + inputColumn.trim() + " does not exist in the table.");
                    return false;
                }
            }

            // Append the data to the .parth file
            try (FileWriter writer = new FileWriter(tableFile, true)) {
                writer.write("\n" + values);
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }

        return false;
    }

    private static boolean parseDeleteStatement(String userName, String statement) {
        // Check if the statement starts with "delete from" (case-insensitive)
        if (statement.trim().toLowerCase().startsWith("delete from")) {
            // Split the statement into parts to extract table name and condition
            String[] parts = statement.trim().split("where", 2);
            if (parts.length == 2) {
                String tableName = parts[0].trim().substring("delete from ".length()); // Use trim() to remove extra whitespace
                String condition = parts[1].trim();

                // Check if the .parth file for the table exists
                File userFolder = new File(userName);
                File tableFile = new File(userFolder, tableName + ".parth");

                if (!tableFile.exists()) {
                    System.err.println("Table does not exist.");
                    return false;
                }

                // Read all rows from the .parth file
                List<String> rows = new ArrayList<>();
                try (BufferedReader reader = new BufferedReader(new FileReader(tableFile))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        rows.add(line);
                    }
                } catch (IOException e) {
                    System.err.println("Failed to read data from the file.");
                    e.printStackTrace();
                    return false;
                }

                // Create a new list with rows that do not match the condition
                List<String> filteredRows = new ArrayList<>();
                for (String row : rows) {
                    if (!matchesCondition(row, condition)) {
                        filteredRows.add(row);
                    }
                }

                // Write the filtered rows back to the .parth file
                try (FileWriter writer = new FileWriter(tableFile, false)) {
                    for (String row : filteredRows) {
                        writer.write(row + "\n");
                    }
                    return true;
                } catch (IOException e) {
                    System.err.println("Failed to write data back to the file.");
                    e.printStackTrace();
                    return false;
                }
            }
        }

        System.err.println("Invalid DELETE statement.");
        return false;
    }

    private static boolean matchesCondition(String row, String condition) {
        // Split the condition into column name, operator, and value
        String[] parts = condition.split("=", 2);
        if (parts.length != 2) {
            System.err.println("Invalid condition format.");
            return false;
        }

        String columnName = parts[0].trim();
        String value = parts[1].trim().replaceAll("^'+|'+$", ""); // Remove leading and trailing single inverted commas

        // Split the row into individual column values
        String[] rowValues = row.split(",");

        if (rowValues.length != 2) {
            System.err.println("Invalid row format.");
            return false;
        }

        String rowColumnName = rowValues[0].trim();
        String rowColumnValue = rowValues[1].trim();

        // Compare the column name with the condition
        if (rowColumnName.equals(columnName) && rowColumnValue.equals(value)) {
            return false; // Match, delete this row
        }

        return true; // No match, keep this row
    }


    private static boolean parseUpdateStatement(String userName, String statement) throws FileNotFoundException {
        // Regular expression pattern to match the UPDATE statement
        Pattern pattern = Pattern.compile("update (\\w+) set (.+) where (.+)");
        Matcher matcher = pattern.matcher(statement.toLowerCase());

        if (matcher.matches()) {
            String tableName = matcher.group(1);
            String setValues = matcher.group(2);
            String condition = matcher.group(3);

            // Check if the .parth file for the table exists
            File userFolder = new File(userName);
            File tableFile = new File(userFolder, tableName + ".parth");

            if (!tableFile.exists()) {
                System.out.println("Table does not exist.");
                return false;
            }

            // Read all rows from the .parth file
            StringBuilder updatedData = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new FileReader(tableFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (matchesUpdateCondition(line, condition)) {
                        // Update the row with new set values
                        String updatedRow = updateRow(line, setValues);
                        updatedData.append(updatedRow).append("\n");
                    } else {
                        updatedData.append(line).append("\n");
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }

            // Write the updated data back to the .parth file
            try (FileWriter writer = new FileWriter(tableFile, false)) {
                writer.write(updatedData.toString());
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }

        return false;
    }


    private static boolean matchesUpdateCondition(String row, String condition) {
        // Split the condition into column name, operator, and value
        String[] parts = condition.split(" ");
        if (parts.length != 3) {
            // Invalid condition
            return false;
        }

        String columnName = parts[0];
        String operator = parts[1];
        String value = parts[2];

        // Split the row into individual column values (assuming columns are separated by commas)
        String[] rowValues = row.split(",");

        // Find the index of the column in the row
        int columnIndex = -1;
        for (int i = 0; i < rowValues.length; i++) {
            if (rowValues[i].trim().equals(columnName)) {
                columnIndex = i;
                break;
            }
        }

        if (columnIndex == -1) {
            // Column not found in the row
            return false;
        }

        // Get the value in the row for the specified column
        String rowValue = rowValues[columnIndex].trim();

        // Compare the row value with the condition value based on the operator
        switch (operator) {
            case "=":
                return rowValue.equals(value);
            case "!=":
                return !rowValue.equals(value);
            case ">":
                try {
                    int intValue = Integer.parseInt(rowValue);
                    int conditionValue = Integer.parseInt(value);
                    return intValue > conditionValue;
                } catch (NumberFormatException e) {
                    // Invalid comparison
                    return false;
                }

            default:
                // Unsupported operator
                return false;
        }
    }

    private static String updateRow(String row, String setValues) {
        // Split the setValues into individual column updates (assuming columns are separated by commas)
        String[] updates = setValues.split(",");

        // Split the row into individual column values (assuming columns are separated by commas)
        String[] rowValues = row.split(",");

        for (String update : updates) {
            // Split each update into column name and new value
            String[] parts = update.trim().split("=");

            if (parts.length == 2) {
                String columnName = parts[0].trim();
                String newValue = parts[1].trim();

                // Find the index of the column in the row
                int columnIndex = -1;
                for (int i = 0; i < rowValues.length; i++) {
                    if (rowValues[i].trim().startsWith(columnName)) {
                        columnIndex = i;
                        break;
                    }
                }

                if (columnIndex != -1) {
                    // Update the value of the column in the row
                    rowValues[columnIndex] = columnName + " = " + newValue;
                }
            }
        }

        // Join the updated row values back into a single string
        return String.join(",", rowValues);
    }

    private static void parseSelectStatement(String userName, String statement) {
        // Regular expression pattern to match the SELECT statement
        Pattern pattern = Pattern.compile("select (.+) from (\\w+)(?: where (.+))?", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(statement);

        if (matcher.matches()) {
            String selectedColumns = matcher.group(1).trim(); // Columns to select
            String tableName = matcher.group(2).trim(); // Table name
            String condition = matcher.group(3);

            // Check if the .parth file for the table exists
            File userFolder = new File(userName);
            File tableFile = new File(userFolder, tableName + ".parth");

            if (!tableFile.exists()) {
                System.out.println("Table does not exist.");
                return;
            }

            // Read the header row from the .parth file
            try (BufferedReader reader = new BufferedReader(new FileReader(tableFile))) {
                String headersLine = reader.readLine();
                String[] headers = headersLine.split(",");
                int[] selectedColumnIndices = getColumnIndices(selectedColumns, headers);

                if (selectedColumnIndices.length == 0) {
                    System.out.println("Invalid column name(s) in SELECT statement.");
                    return;
                }

                // Print the selected column names as headers
                for (int columnIndex : selectedColumnIndices) {
                    System.out.print(headers[columnIndex] + "\t");
                }
                System.out.println();

                String line;
                while ((line = reader.readLine()) != null) {
                    if (matchesSelectCondition(line, condition, headers)) {
                        // Row matches the condition, so select and display the specified columns
                        String[] rowValues = line.split(",");
                        for (int columnIndex : selectedColumnIndices) {
                            System.out.print(rowValues[columnIndex] + "\t");
                        }
                        System.out.println();
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            System.out.println("Invalid SELECT statement.");
        }
    }

    private static int[] getColumnIndices(String columnNames, String[] headers) {
        String[] columnNamesArray = columnNames.split(",");
        int[] columnIndices = new int[columnNamesArray.length];

        for (int i = 0; i < columnNamesArray.length; i++) {
            int columnIndex = getColumnIndex(columnNamesArray[i].trim(), headers);
            if (columnIndex == -1) {
                return new int[0]; // Invalid column name found
            }
            columnIndices[i] = columnIndex;
        }

        return columnIndices;
    }

    private static boolean matchesSelectCondition(String row, String condition, String[] headers) {
        if (condition == null || condition.isEmpty()) {
            return true; // No condition, so all rows match
        }

        String[] conditionParts = condition.split("=");
        if (conditionParts.length != 2) {
            System.out.println("Invalid condition format.");
            return false;
        }

        String conditionColumn = conditionParts[0].trim();
        String conditionValue = conditionParts[1].trim();

        int columnIndex = getColumnIndex(conditionColumn, headers);

        if (columnIndex == -1) {
            System.out.println("Invalid column name in condition.");
            return false;
        }

        String[] rowValues = row.split(",");
        return rowValues.length > columnIndex && rowValues[columnIndex].equals(conditionValue);
    }

    private static int getColumnIndex(String columnName, String[] headers) {
        for (int i = 0; i < headers.length; i++) {
            if (headers[i].trim().equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        return -1; // Column not found
    }

    private static void selectAll(String userName, String tableName) {
        // Check if the .parth file for the table exists
        File userFolder = new File(userName);
        File tableFile = new File(userFolder, tableName + ".parth");

        if (!tableFile.exists()) {
            System.out.println("Table does not exist.");
            return;
        }

        // Read all rows from the .parth file and print them
        try (BufferedReader reader = new BufferedReader(new FileReader(tableFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }



}
