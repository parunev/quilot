package com.quilot.db;

import com.quilot.exceptions.DatabaseCredentialsException;
import com.quilot.exceptions.EncryptionException;
import com.quilot.utils.EncryptionService;
import com.quilot.utils.Logger;
import lombok.NoArgsConstructor;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

/**
 * Manages the connection to the MySQL database and handles initial schema setup.
 * This class now dynamically handles credentials provided by the user.
 */
@NoArgsConstructor
public class DatabaseManager {

    // DATABASE CONNECTION DETAILS
    private static final String DB_HOST = "jdbc:mysql://localhost:3306/";
    private static final String DB_NAME = "quilot_interviews";
    private static final String DB_URL = DB_HOST + DB_NAME;

    // PREFERENCES FOR SAVING CREDENTIALS
    private static final String PREF_NODE_NAME = "com/quilot/db";
    private static final String PREF_DB_USER = "dbUser";
    private static final String PREF_DB_PASSWORD = "dbPassword";
    private static final String PREF_DB_ENABLED = "dbEnabled";

    private static Connection connection;
    private static String currentUser;
    private static String currentPassword;


    /**
     * Gets the active database connection using stored or provided credentials.
     *
     * @return The active {@link Connection} object.
     * @throws SQLException if a database access error occurs or credentials are not set.
     */
    public static Connection getConnection() throws SQLException {
        if (!isDatabaseEnabled()) {
            throw new SQLException("Database feature is not enabled by the user.");
        }
        if (currentUser == null || currentPassword == null) {
            loadCredentials();
        }

        if (currentUser == null || currentPassword == null) {
            throw new DatabaseCredentialsException("Database credentials are not set or failed to decrypt.");
        }

        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(DB_URL, currentUser, currentPassword);
                Logger.info("Successfully connected to the database.");
            } catch (ClassNotFoundException e) {
                Logger.error("MySQL JDBC Driver not found!", e);
                throw new SQLException("Database driver not found.", e);
            }
        }
        return connection;
    }

    /**
     * Closes the database connection if it is open.
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                Logger.error("Failed to close the database connection.", e);
            } finally {
                connection = null;
            }
        }
    }

    /**
     * Sets up the database and tables in a robust, two-stage process.
     * After setup, it establishes the main application connection.
     *
     * @param user The MySQL username.
     * @param password The MySQL password.
     * @throws SQLException if any stage of the schema setup fails.
     */
    public static void setupDatabaseSchema(String user, String password) throws SQLException {
        try (Connection serverConnection = DriverManager.getConnection(DB_HOST, user, password);
             Statement stmt = serverConnection.createStatement()) {
            Logger.info("Connecting to MySQL server to ensure database exists...");
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            Logger.info("Database '" + DB_NAME + "' is ready.");
        } catch (SQLException e) {
            Logger.error("Failed to connect to MySQL server or create database.", e);
            throw new SQLException("Could not create database. Please check server status and user permissions.", e);
        }

        try (Connection dbConnection = DriverManager.getConnection(DB_URL, user, password);
             Statement stmt = dbConnection.createStatement()) {

            Logger.info("Connecting to '" + DB_NAME + "' to create tables...");
            InputStream is = DatabaseManager.class.getResourceAsStream("/schema.sql");
            if (is == null) {
                throw new SQLException("Could not find schema.sql resource file.");
            }

            String sqlScript = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));

            for (String statement : sqlScript.split(";")) {
                if (!statement.trim().isEmpty()) {
                    if (statement.trim().toLowerCase().startsWith("create database") || statement.trim().toLowerCase().startsWith("use ")) {
                        continue;
                    }
                    stmt.execute(statement);
                }
            }
            Logger.info("Tables created successfully within '" + DB_NAME + "'.");

            stmt.execute("SET GLOBAL max_allowed_packet=268435456;");
            Logger.info("Set GLOBAL max_allowed_packet to 256MB.");

        } catch (SQLException e) {
            Logger.error("Failed to create tables within the database.", e);
            throw new SQLException("Could not create tables. Please check the schema.sql file and user permissions.", e);
        }
    }

    /**
     * Saves the user's database credentials. The password is encrypted before being saved.
     *
     * @param user The username to save.
     * @param password The password to save.
     */
    public static void saveCredentials(String user, String password) {
        Preferences prefs = Preferences.userRoot().node(PREF_NODE_NAME);
        prefs.put(PREF_DB_USER, user);

        try {
            String encryptedPassword = EncryptionService.encrypt(password);
            prefs.put(PREF_DB_PASSWORD, encryptedPassword);
            prefs.putBoolean(PREF_DB_ENABLED, true);
            currentUser = user;
            currentPassword = password;
            Logger.info("Database credentials saved securely.");
        } catch (EncryptionException e) {
            Logger.error("Could not save credentials due to encryption failure.", e);
            throw e;
        }
    }

    /**
     * Loads and decrypts database credentials from preferences.
     */
    public static void loadCredentials() {
        Preferences prefs = Preferences.userRoot().node(PREF_NODE_NAME);
        currentUser = prefs.get(PREF_DB_USER, null);
        String encryptedPassword = prefs.get(PREF_DB_PASSWORD, null);

        if (encryptedPassword != null) {
            try {
                currentPassword = EncryptionService.decrypt(encryptedPassword);
            } catch (EncryptionException e) {
                Logger.error("Failed to decrypt stored password. It might be corrupted.", e);
                currentPassword = null;
            }
        }
    }

    /**
     * Clears all stored database credentials and disables the feature flag.
     * This is used to force a re-setup when the configuration is corrupt.
     */
    public static void clearCredentials() {
        Preferences prefs = Preferences.userRoot().node(PREF_NODE_NAME);
        try {
            prefs.remove(PREF_DB_USER);
            prefs.remove(PREF_DB_PASSWORD);
            prefs.remove(PREF_DB_ENABLED);
            prefs.flush();
            currentUser = null;
            currentPassword = null;
            closeConnection();
            Logger.info("Database credentials and enabled status have been cleared.");
        } catch (Exception e) {
            Logger.error("Failed to clear database preferences.", e);
        }
    }

    /**
     * Checks if the user has previously enabled the database feature.
     * @return true if the database feature is enabled, false otherwise.
     */
    public static boolean isDatabaseEnabled() {
        Preferences prefs = Preferences.userRoot().node(PREF_NODE_NAME);
        return prefs.getBoolean(PREF_DB_ENABLED, false);
    }
}