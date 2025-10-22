import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

/**
 * Chat App Server - Computer Networks Project
 * Demonstrates: TCP Socket Programming, Multi-threading, AES Encryption, Database Integration
 */
public class ChatServer extends Application {

    private static final int PORT = 12345;
    private static final String DB_URL = "jdbc:sqlite:chat_app.db";
    private static final String SECRET_KEY = "ChatAppKey12345!"; // 16 chars for AES-128

    private ServerSocket serverSocket;
    private ExecutorService executor = Executors.newCachedThreadPool();

    // Active users: username -> ClientHandler (Thread-safe)
    private final Map<String, ClientHandler> activeUsers = new ConcurrentHashMap<>();

    // UI Components
    private TextArea logArea;
    private ListView<String> onlineUsersListView;
    private Label statusLabel;
    private Label statsLabel;
    private Button startButton, stopButton, viewDbButton;
    private volatile boolean isRunning = false;

    private Connection dbConnection;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Chat App Server - Computer Networks");

        initializeDatabase();

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));
        root.setStyle("-fx-background-color: #f5f5f5;");

        // Top: Header
        VBox topBox = new VBox(10);
        topBox.setStyle("-fx-background-color: #1e88e5; -fx-padding: 15;");

        Label titleLabel = new Label("🌐 Chat App Server");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        statusLabel = new Label("Status: Stopped");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: white;");

        statsLabel = new Label("Online Users: 0 | Total Messages: 0");
        statsLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #bbdefb;");

        HBox controlBox = new HBox(10);
        startButton = new Button("▶ Start Server");
        stopButton = new Button("⬛ Stop Server");
        viewDbButton = new Button("📊 Database");
        stopButton.setDisable(true);

        startButton.setStyle("-fx-background-color: #4caf50; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 8 16;");
        stopButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 8 16;");
        viewDbButton.setStyle("-fx-background-color: #ff9800; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 8 16;");

        startButton.setOnAction(e -> startServer());
        stopButton.setOnAction(e -> stopServer());
        viewDbButton.setOnAction(e -> showDatabaseWindow());

        controlBox.getChildren().addAll(startButton, stopButton, viewDbButton);
        topBox.getChildren().addAll(titleLabel, statusLabel, statsLabel, controlBox);
        root.setTop(topBox);

        // Center: Logs
        VBox centerBox = new VBox(5);
        centerBox.setPadding(new Insets(10));

        Label logLabel = new Label("📋 Server Logs (TCP Port: " + PORT + ")");
        logLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setStyle("-fx-control-inner-background: #263238; -fx-text-fill: #00ff00; -fx-font-family: 'Courier New'; -fx-font-size: 12px;");
        VBox.setVgrow(logArea, Priority.ALWAYS);

        centerBox.getChildren().addAll(logLabel, logArea);
        root.setCenter(centerBox);

        // Right: Online Users
        VBox rightBox = new VBox(10);
        rightBox.setPrefWidth(200);
        rightBox.setPadding(new Insets(10));
        rightBox.setStyle("-fx-background-color: white; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 0 2;");

        Label onlineLabel = new Label("👥 Online Users");
        onlineLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        onlineUsersListView = new ListView<>();
        VBox.setVgrow(onlineUsersListView, Priority.ALWAYS);

        rightBox.getChildren().addAll(onlineLabel, onlineUsersListView);
        root.setRight(rightBox);

        Scene scene = new Scene(root, 950, 600);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> {
            stopServer();
            closeDatabase();
            executor.shutdownNow();
            Platform.exit();
        });
        primaryStage.show();

        log("✅ Server initialized. Encryption: AES-128. Click 'Start Server'.");
    }

    private void initializeDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            dbConnection = DriverManager.getConnection(DB_URL);

            Statement stmt = dbConnection.createStatement();

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT UNIQUE NOT NULL, " +
                    "password TEXT NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("CREATE TABLE IF NOT EXISTS messages (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "sender TEXT NOT NULL, " +
                    "receiver TEXT NOT NULL, " +
                    "message TEXT NOT NULL, " +
                    "encrypted BOOLEAN DEFAULT 1, " +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Create default users
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM users");
            if (rs.next() && rs.getInt("count") == 0) {
                stmt.execute("INSERT INTO users (username, password) VALUES ('alice', 'pass123')");
                stmt.execute("INSERT INTO users (username, password) VALUES ('bob', 'pass123')");
                stmt.execute("INSERT INTO users (username, password) VALUES ('charlie', 'pass123')");
                log("📝 Created test users: alice, bob, charlie (password: pass123)");
            }

            rs.close();
            stmt.close();
            log("✅ SQLite database initialized.");

        } catch (Exception e) {
            log("❌ Database error: " + e.getMessage());
        }
    }

    private boolean validateUser(String username, String password) {
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "SELECT * FROM users WHERE username = ? AND password = ?");
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();
            boolean valid = rs.next();
            rs.close();
            pstmt.close();
            return valid;
        } catch (SQLException e) {
            log("❌ Validation error: " + e.getMessage());
            return false;
        }
    }

    private boolean registerUser(String username, String password) {
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "INSERT INTO users (username, password) VALUES (?, ?)");
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.executeUpdate();
            pstmt.close();
            log("✅ New user registered: " + username);
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private void saveMessage(String sender, String receiver, String message) {
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "INSERT INTO messages (sender, receiver, message, encrypted) VALUES (?, ?, ?, 1)");
            pstmt.setString(1, sender);
            pstmt.setString(2, receiver);
            pstmt.setString(3, message);
            pstmt.executeUpdate();
            pstmt.close();
            updateStats();
        } catch (SQLException e) {
            log("❌ Save error: " + e.getMessage());
        }
    }

    private List<String> getChatHistory(String user1, String user2) {
        List<String> history = new ArrayList<>();
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "SELECT sender, message, timestamp FROM messages " +
                            "WHERE (sender = ? AND receiver = ?) OR (sender = ? AND receiver = ?) " +
                            "ORDER BY timestamp ASC LIMIT 50");
            pstmt.setString(1, user1);
            pstmt.setString(2, user2);
            pstmt.setString(3, user2);
            pstmt.setString(4, user1);

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                history.add(rs.getString("sender") + ":|:" +
                        rs.getString("message") + ":|:" +
                        rs.getString("timestamp"));
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            log("❌ History error: " + e.getMessage());
        }
        return history;
    }

    private List<String> getAllUsers() {
        List<String> users = new ArrayList<>();
        try {
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT username FROM users ORDER BY username");
            while (rs.next()) {
                users.add(rs.getString("username"));
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            log("❌ Error: " + e.getMessage());
        }
        return users;
    }

    private void updateStats() {
        try {
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM messages");
            int msgCount = rs.next() ? rs.getInt("count") : 0;
            rs.close();
            stmt.close();

            Platform.runLater(() ->
                    statsLabel.setText("Online Users: " + activeUsers.size() + " | Total Messages: " + msgCount)
            );
        } catch (SQLException e) {
            // Ignore
        }
    }

    private void startServer() {
        if (isRunning) return;

        executor.submit(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                serverSocket.setSoTimeout(1000); // 1 second timeout for graceful shutdown
                isRunning = true;

                Platform.runLater(() -> {
                    statusLabel.setText("Status: 🟢 Running on TCP Port " + PORT);
                    startButton.setDisable(true);
                    stopButton.setDisable(false);
                });

                log("🚀 TCP Server started on port " + PORT);
                log("🔐 AES-128 encryption enabled");
                log("⏳ Listening for client connections...");

                while (isRunning) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        clientSocket.setKeepAlive(true);
                        clientSocket.setTcpNoDelay(true); // Disable Nagle's algorithm for low latency

                        ClientHandler handler = new ClientHandler(clientSocket);
                        executor.submit(handler);

                        String addr = clientSocket.getInetAddress().getHostAddress();
                        log("🔌 New TCP connection from: " + addr);

                    } catch (SocketTimeoutException e) {
                        // Normal timeout, continue loop
                    } catch (SocketException e) {
                        if (isRunning) {
                            log("⚠️ Socket error: " + e.getMessage());
                        }
                    }
                }
            } catch (IOException e) {
                log("❌ Server error: " + e.getMessage());
                Platform.runLater(this::stopServer);
            }
        });
    }

    private void stopServer() {
        if (!isRunning) return;

        isRunning = false;

        try {
            for (ClientHandler client : activeUsers.values()) {
                client.close();
            }
            activeUsers.clear();

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            Platform.runLater(() -> {
                statusLabel.setText("Status: 🔴 Stopped");
                startButton.setDisable(false);
                stopButton.setDisable(true);
                onlineUsersListView.getItems().clear();
                updateStats();
            });

            log("⏹️ Server stopped.");

        } catch (IOException e) {
            log("❌ Stop error: " + e.getMessage());
        }
    }

    private void broadcastOnlineUsers() {
        String userList = "USERS:" + String.join(",", activeUsers.keySet());
        for (ClientHandler client : activeUsers.values()) {
            client.sendMessage(userList);
        }
        updateOnlineUsersList();
        updateStats();
    }

    private void updateOnlineUsersList() {
        Platform.runLater(() -> {
            onlineUsersListView.getItems().clear();
            List<String> sorted = new ArrayList<>(activeUsers.keySet());
            Collections.sort(sorted);
            for (String username : sorted) {
                onlineUsersListView.getItems().add("🟢 " + username);
            }
        });
    }

    private void log(String message) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String logMessage = "[" + timestamp + "] " + message;
        Platform.runLater(() -> {
            logArea.appendText(logMessage + "\n");
            logArea.setScrollTop(Double.MAX_VALUE);
        });
    }

    private void showDatabaseWindow() {
        Stage dbStage = new Stage();
        dbStage.setTitle("📊 Database Viewer - Chat App");

        TabPane tabPane = new TabPane();

        // Users tab
        Tab usersTab = new Tab("👥 Users");
        usersTab.setClosable(false);
        TableView<String[]> userTable = new TableView<>();

        TableColumn<String[], String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[0]));
        idCol.setPrefWidth(50);

        TableColumn<String[], String> usernameCol = new TableColumn<>("Username");
        usernameCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[1]));
        usernameCol.setPrefWidth(150);

        TableColumn<String[], String> createdCol = new TableColumn<>("Created At");
        createdCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[2]));
        createdCol.setPrefWidth(200);

        userTable.getColumns().addAll(idCol, usernameCol, createdCol);

        try {
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT id, username, created_at FROM users ORDER BY created_at DESC");
            while (rs.next()) {
                userTable.getItems().add(new String[]{
                        rs.getString("id"),
                        rs.getString("username"),
                        rs.getString("created_at")
                });
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            log("❌ Error: " + e.getMessage());
        }

        usersTab.setContent(userTable);

        // Messages tab
        Tab messagesTab = new Tab("💬 Messages");
        messagesTab.setClosable(false);
        TableView<String[]> msgTable = new TableView<>();

        TableColumn<String[], String> senderCol = new TableColumn<>("Sender");
        senderCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[0]));
        senderCol.setPrefWidth(100);

        TableColumn<String[], String> receiverCol = new TableColumn<>("Receiver");
        receiverCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[1]));
        receiverCol.setPrefWidth(100);

        TableColumn<String[], String> messageCol = new TableColumn<>("Message (Encrypted)");
        messageCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[2]));
        messageCol.setPrefWidth(300);

        TableColumn<String[], String> timeCol = new TableColumn<>("Timestamp");
        timeCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[3]));
        timeCol.setPrefWidth(150);

        msgTable.getColumns().addAll(senderCol, receiverCol, messageCol, timeCol);

        try {
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT sender, receiver, message, timestamp FROM messages ORDER BY timestamp DESC LIMIT 100");
            while (rs.next()) {
                msgTable.getItems().add(new String[]{
                        rs.getString("sender"),
                        rs.getString("receiver"),
                        rs.getString("message").substring(0, Math.min(50, rs.getString("message").length())) + "...",
                        rs.getString("timestamp")
                });
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            log("❌ Error: " + e.getMessage());
        }

        messagesTab.setContent(msgTable);
        tabPane.getTabs().addAll(usersTab, messagesTab);

        Scene scene = new Scene(tabPane, 750, 500);
        dbStage.setScene(scene);
        dbStage.show();
    }

    private void closeDatabase() {
        try {
            if (dbConnection != null && !dbConnection.isClosed()) {
                dbConnection.close();
                log("✅ Database closed.");
            }
        } catch (SQLException e) {
            log("❌ Error: " + e.getMessage());
        }
    }

    /**
     * AES Encryption/Decryption
     */
    private String encrypt(String plainText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            log("❌ Encryption error: " + e.getMessage());
            return plainText;
        }
    }

    private String decrypt(String encryptedText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedText));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log("❌ Decryption error: " + e.getMessage());
            return encryptedText;
        }
    }

    /**
     * ClientHandler - TCP Connection Handler with AES Encryption
     */
    class ClientHandler implements Runnable {
        private Socket socket;
        private BufferedReader reader;
        private PrintWriter writer;
        private String username;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                // Authentication loop
                boolean authenticated = false;
                while (!authenticated && isRunning) {
                    String authMessage = reader.readLine();
                    if (authMessage == null) break;

                    String[] parts = authMessage.split(":", 3);

                    if (parts[0].equals("LOGIN")) {
                        String user = parts[1];
                        String pass = parts[2];

                        if (validateUser(user, pass)) {
                            if (activeUsers.containsKey(user)) {
                                sendMessage("ERROR:User already logged in");
                                continue;
                            }

                            username = user;
                            activeUsers.put(username, this);
                            sendMessage("SUCCESS:Login successful");

                            List<String> allUsers = getAllUsers();
                            sendMessage("ALLUSERS:" + String.join(",", allUsers));

                            log("✅ User logged in: " + username);
                            broadcastOnlineUsers();
                            authenticated = true;
                        } else {
                            sendMessage("ERROR:Invalid credentials");
                        }
                    } else if (parts[0].equals("REGISTER")) {
                        String user = parts[1];
                        String pass = parts[2];

                        if (registerUser(user, pass)) {
                            sendMessage("SUCCESS:Registration successful");
                        } else {
                            sendMessage("ERROR:Username already exists");
                        }
                    }
                }

                // Main message loop
                while (isRunning && authenticated) {
                    String message = reader.readLine();
                    if (message == null) break;

                    String[] parts = message.split(":", 3);

                    if (parts[0].equals("SEND") && parts.length == 3) {
                        String receiver = parts[1];
                        String msg = parts[2];

                        // Encrypt message
                        String encryptedMsg = encrypt(msg);

                        // Save to database (encrypted)
                        saveMessage(username, receiver, encryptedMsg);

                        // Send to receiver (they will decrypt)
                        ClientHandler receiverHandler = activeUsers.get(receiver);
                        if (receiverHandler != null) {
                            receiverHandler.sendMessage("MESSAGE:" + username + ":" + encryptedMsg);
                            log("💬 " + username + " → " + receiver + " (encrypted)");
                        } else {
                            log("📪 " + username + " → " + receiver + " (offline, saved to DB)");
                        }

                    } else if (parts[0].equals("HISTORY") && parts.length >= 2) {
                        String otherUser = parts[1];
                        List<String> history = getChatHistory(username, otherUser);
                        sendMessage("HISTORY:" + otherUser + ":" + String.join("||", history));

                    } else if (parts[0].equals("TYPING") && parts.length >= 2) {
                        String receiver = parts[1];
                        ClientHandler receiverHandler = activeUsers.get(receiver);
                        if (receiverHandler != null) {
                            receiverHandler.sendMessage("TYPING:" + username);
                        }
                    }
                }

            } catch (IOException e) {
                if (isRunning && username != null) {
                    log("⚠️ Connection lost: " + username);
                }
            } finally {
                cleanup();
            }
        }

        private void cleanup() {
            if (username != null) {
                activeUsers.remove(username);
                log("👋 User logged out: " + username);
                broadcastOnlineUsers();
            }
            close();
        }

        public void sendMessage(String message) {
            try {
                if (writer != null) {
                    writer.println(message);
                    writer.flush();
                }
            } catch (Exception e) {
                log("❌ Send error to " + username);
            }
        }

        public void close() {
            try {
                if (reader != null) reader.close();
                if (writer != null) writer.close();
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}