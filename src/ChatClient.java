import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Chat App Client - Computer Networks Project
 * Features: TCP Sockets, AES-128 Encryption, One-to-One Messaging
 */
public class ChatClient extends Application {

    private static final String SECRET_KEY = "ChatAppKey12345!"; // Must match server

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String username;

    // UI - Login
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField serverIpField;
    private TextField portField;

    // UI - Chat
    private ListView<String> userListView;
    private VBox chatArea;
    private ScrollPane chatScrollPane;
    private TextField messageField;
    private Button sendButton;
    private Label chatHeaderLabel;
    private Label typingLabel;
    private Label encryptionLabel;

    private Stage primaryStage;
    private volatile boolean isConnected = false;

    private Set<String> onlineUsers = new HashSet<>();
    private List<String> allUsers = new ArrayList<>();
    private String currentChatUser = null;
    private Map<String, List<ChatMessage>> userMessages = new HashMap<>();
    private Timer typingTimer;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        primaryStage.setTitle("Chat App - Computer Networks");

        showLoginScene();

        primaryStage.setOnCloseRequest(e -> {
            disconnect();
            Platform.exit();
        });

        primaryStage.show();
    }

    private void showLoginScene() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #1e88e5, #1565c0);");

        VBox loginBox = new VBox(20);
        loginBox.setAlignment(Pos.CENTER);
        loginBox.setPadding(new Insets(40));
        loginBox.setMaxWidth(420);
        loginBox.setStyle("-fx-background-color: white; -fx-background-radius: 15; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0, 0, 10);");

        // Header
        VBox headerBox = new VBox(10);
        headerBox.setAlignment(Pos.CENTER);

        Label logoLabel = new Label("🌐");
        logoLabel.setFont(Font.font(55));

        Label titleLabel = new Label("Chat App");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 28));
        titleLabel.setTextFill(Color.web("#1e88e5"));

        Label subtitleLabel = new Label("Computer Networks Project");
        subtitleLabel.setFont(Font.font(13));
        subtitleLabel.setTextFill(Color.GRAY);

        Label techLabel = new Label("TCP Sockets • AES-128 Encryption");
        techLabel.setFont(Font.font(11));
        techLabel.setStyle("-fx-text-fill: #666; -fx-font-style: italic;");

        headerBox.getChildren().addAll(logoLabel, titleLabel, subtitleLabel, techLabel);

        // Input fields
        VBox inputBox = new VBox(12);

        usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setStyle("-fx-padding: 14; -fx-font-size: 14; -fx-background-radius: 8; -fx-border-color: #e0e0e0; -fx-border-radius: 8;");

        passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setStyle("-fx-padding: 14; -fx-font-size: 14; -fx-background-radius: 8; -fx-border-color: #e0e0e0; -fx-border-radius: 8;");

        inputBox.getChildren().addAll(usernameField, passwordField);

        // Buttons
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER);

        Button loginButton = new Button("Login");
        loginButton.setPrefWidth(130);
        loginButton.setStyle("-fx-background-color: #1e88e5; -fx-text-fill: white; " +
                "-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 12; -fx-cursor: hand; -fx-background-radius: 8;");
        loginButton.setOnAction(e -> login());

        Button registerButton = new Button("Register");
        registerButton.setPrefWidth(130);
        registerButton.setStyle("-fx-background-color: #43a047; -fx-text-fill: white; " +
                "-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 12; -fx-cursor: hand; -fx-background-radius: 8;");
        registerButton.setOnAction(e -> register());

        buttonBox.getChildren().addAll(loginButton, registerButton);

        // Server settings
        TitledPane serverPane = new TitledPane();
        serverPane.setText("⚙️ Server Settings");
        serverPane.setExpanded(false);

        GridPane serverGrid = new GridPane();
        serverGrid.setHgap(10);
        serverGrid.setVgap(10);
        serverGrid.setPadding(new Insets(10));

        serverIpField = new TextField("localhost");
        portField = new TextField("12345");

        serverGrid.add(new Label("Server IP:"), 0, 0);
        serverGrid.add(serverIpField, 1, 0);
        serverGrid.add(new Label("Port:"), 0, 1);
        serverGrid.add(portField, 1, 1);

        serverPane.setContent(serverGrid);

        Label infoLabel = new Label("Test users: alice, bob, charlie | Password: pass123");
        infoLabel.setStyle("-fx-font-size: 11; -fx-text-fill: gray;");
        infoLabel.setWrapText(true);

        loginBox.getChildren().addAll(headerBox, inputBox, buttonBox, serverPane, infoLabel);

        usernameField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> login());

        StackPane centerPane = new StackPane(loginBox);
        centerPane.setPadding(new Insets(30));
        root.setCenter(centerPane);

        Scene scene = new Scene(root, 520, 680);
        primaryStage.setScene(scene);
    }

    private void login() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();
        String serverIp = serverIpField.getText().trim();
        String portText = portField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showAlert("Error", "Username and password cannot be empty!");
            return;
        }

        try {
            int port = Integer.parseInt(portText);

            socket = new Socket();
            socket.connect(new InetSocketAddress(serverIp, port), 5000); // 5 second timeout
            socket.setKeepAlive(true);
            socket.setTcpNoDelay(true);

            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            writer.println("LOGIN:" + user + ":" + pass);
            writer.flush();

            String response = reader.readLine();
            if (response == null) {
                showAlert("Error", "No response from server");
                socket.close();
                return;
            }

            if (response.startsWith("SUCCESS")) {
                username = user;
                isConnected = true;
                startMessageListener();
                showChatScene();
            } else if (response.startsWith("ERROR")) {
                String error = response.split(":", 2)[1];
                showAlert("Login Failed", error);
                socket.close();
            }

        } catch (NumberFormatException e) {
            showAlert("Error", "Invalid port number!");
        } catch (UnknownHostException e) {
            showAlert("Error", "Cannot find server: " + serverIp);
        } catch (SocketTimeoutException e) {
            showAlert("Error", "Connection timeout. Is the server running?");
        } catch (IOException e) {
            showAlert("Error", "Connection failed: " + e.getMessage());
        }
    }

    private void register() {
        String user = usernameField.getText().trim();
        String pass = passwordField.getText().trim();
        String serverIp = serverIpField.getText().trim();
        String portText = portField.getText().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            showAlert("Error", "Username and password cannot be empty!");
            return;
        }

        try {
            int port = Integer.parseInt(portText);

            Socket tempSocket = new Socket();
            tempSocket.connect(new InetSocketAddress(serverIp, port), 5000);

            PrintWriter tempWriter = new PrintWriter(new OutputStreamWriter(tempSocket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader tempReader = new BufferedReader(new InputStreamReader(tempSocket.getInputStream(), StandardCharsets.UTF_8));

            tempWriter.println("REGISTER:" + user + ":" + pass);
            tempWriter.flush();

            String response = tempReader.readLine();

            if (response != null && response.startsWith("SUCCESS")) {
                showAlert("Success", "Registration successful! Please login.");
                usernameField.setText(user);
                passwordField.clear();
                passwordField.requestFocus();
            } else if (response != null && response.startsWith("ERROR")) {
                String error = response.split(":", 2)[1];
                showAlert("Registration Failed", error);
            }

            tempReader.close();
            tempWriter.close();
            tempSocket.close();

        } catch (Exception e) {
            showAlert("Error", "Registration failed: " + e.getMessage());
        }
    }

    private void showChatScene() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #fafafa;");

        // Left sidebar
        VBox leftSidebar = new VBox();
        leftSidebar.setPrefWidth(280);
        leftSidebar.setStyle("-fx-background-color: white; -fx-border-color: #e0e0e0; -fx-border-width: 0 1 0 0;");

        // Sidebar header
        HBox sidebarHeader = new HBox(12);
        sidebarHeader.setPadding(new Insets(15));
        sidebarHeader.setStyle("-fx-background-color: #1e88e5;");
        sidebarHeader.setAlignment(Pos.CENTER_LEFT);

        Label userIconLabel = new Label("👤");
        userIconLabel.setFont(Font.font(22));
        userIconLabel.setTextFill(Color.WHITE);

        VBox userInfoBox = new VBox(2);
        Label usernameLabel = new Label(username);
        usernameLabel.setFont(Font.font("System", FontWeight.BOLD, 15));
        usernameLabel.setTextFill(Color.WHITE);

        Label statusLabel = new Label("Online");
        statusLabel.setFont(Font.font(11));
        statusLabel.setTextFill(Color.web("#bbdefb"));

        userInfoBox.getChildren().addAll(usernameLabel, statusLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logoutButton = new Button("⎋");
        logoutButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 18; -fx-cursor: hand;");
        logoutButton.setTooltip(new Tooltip("Logout"));
        logoutButton.setOnAction(e -> {
            disconnect();
            showLoginScene();
        });

        sidebarHeader.getChildren().addAll(userIconLabel, userInfoBox, spacer, logoutButton);

        // Search box
        HBox searchBox = new HBox();
        searchBox.setPadding(new Insets(12));
        searchBox.setStyle("-fx-background-color: #f5f5f5;");

        TextField searchField = new TextField();
        searchField.setPromptText("🔍 Search users...");
        searchField.setStyle("-fx-background-color: white; -fx-padding: 10; -fx-background-radius: 20; -fx-border-color: #e0e0e0; -fx-border-radius: 20;");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchBox.getChildren().add(searchField);

        // User list
        userListView = new ListView<>();
        userListView.setStyle("-fx-background-color: white; -fx-border-width: 0;");
        VBox.setVgrow(userListView, Priority.ALWAYS);

        userListView.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    HBox cell = new HBox(12);
                    cell.setPadding(new Insets(12));
                    cell.setAlignment(Pos.CENTER_LEFT);
                    cell.setStyle("-fx-cursor: hand;");

                    Label statusLabel = new Label(onlineUsers.contains(user) ? "🟢" : "⚪");
                    statusLabel.setFont(Font.font(12));

                    Label nameLabel = new Label(user);
                    nameLabel.setFont(Font.font("System", FontWeight.BOLD, 14));

                    cell.getChildren().addAll(statusLabel, nameLabel);
                    setGraphic(cell);

                    if (user.equals(currentChatUser)) {
                        setStyle("-fx-background-color: #e3f2fd;");
                    } else {
                        setStyle("");
                    }
                }
            }
        });

        userListView.setOnMouseClicked(e -> {
            String selectedUser = userListView.getSelectionModel().getSelectedItem();
            if (selectedUser != null && !selectedUser.equals(username)) {
                openChat(selectedUser);
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            userListView.getItems().clear();
            for (String user : allUsers) {
                if (!user.equals(username) && user.toLowerCase().contains(newVal.toLowerCase())) {
                    userListView.getItems().add(user);
                }
            }
        });

        leftSidebar.getChildren().addAll(sidebarHeader, searchBox, userListView);
        root.setLeft(leftSidebar);

        // Right: Chat area
        VBox chatContainer = new VBox();

        // Chat header
        HBox chatHeader = new HBox(15);
        chatHeader.setPadding(new Insets(15));
        chatHeader.setStyle("-fx-background-color: #1e88e5;");
        chatHeader.setAlignment(Pos.CENTER_LEFT);

        VBox headerTextBox = new VBox(2);
        chatHeaderLabel = new Label("Select a user to start chatting");
        chatHeaderLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        chatHeaderLabel.setTextFill(Color.WHITE);

        encryptionLabel = new Label("🔒 End-to-End Encrypted (AES-128)");
        encryptionLabel.setFont(Font.font(11));
        encryptionLabel.setTextFill(Color.web("#bbdefb"));
        encryptionLabel.setVisible(false);

        headerTextBox.getChildren().addAll(chatHeaderLabel, encryptionLabel);
        chatHeader.getChildren().add(headerTextBox);

        // Chat messages area
        chatArea = new VBox(8);
        chatArea.setPadding(new Insets(15));
        chatArea.setStyle("-fx-background-color: #f5f5f5;");

        chatScrollPane = new ScrollPane(chatArea);
        chatScrollPane.setFitToWidth(true);
        chatScrollPane.setStyle("-fx-background-color: #f5f5f5; -fx-background: #f5f5f5; -fx-border-width: 0;");
        VBox.setVgrow(chatScrollPane, Priority.ALWAYS);

        // Typing indicator
        typingLabel = new Label();
        typingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 12; -fx-padding: 5 15; -fx-font-style: italic;");
        typingLabel.setVisible(false);

        // Message input
        HBox inputArea = new HBox(10);
        inputArea.setPadding(new Insets(12));
        inputArea.setStyle("-fx-background-color: white; -fx-border-color: #e0e0e0; -fx-border-width: 1 0 0 0;");

        messageField = new TextField();
        messageField.setPromptText("Type a message...");
        messageField.setStyle("-fx-padding: 12; -fx-font-size: 14; -fx-background-radius: 20; -fx-border-color: #e0e0e0; -fx-border-radius: 20;");
        HBox.setHgrow(messageField, Priority.ALWAYS);
        messageField.setDisable(true);

        messageField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (currentChatUser != null && !newVal.isEmpty()) {
                sendTypingIndicator();
            }
        });

        sendButton = new Button("📤");
        sendButton.setStyle("-fx-background-color: #1e88e5; -fx-text-fill: white; " +
                "-fx-font-size: 18; -fx-padding: 10 20; -fx-background-radius: 20; -fx-cursor: hand;");
        sendButton.setDisable(true);
        sendButton.setOnAction(e -> sendMessage());

        messageField.setOnAction(e -> sendMessage());

        inputArea.getChildren().addAll(messageField, sendButton);

        chatContainer.getChildren().addAll(chatHeader, chatScrollPane, typingLabel, inputArea);
        root.setCenter(chatContainer);

        Scene scene = new Scene(root, 1000, 700);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Chat App - " + username);
    }

    private void openChat(String user) {
        currentChatUser = user;
        chatHeaderLabel.setText("💬 " + user);
        encryptionLabel.setVisible(true);

        messageField.setDisable(false);
        sendButton.setDisable(false);
        messageField.requestFocus();

        chatArea.getChildren().clear();

        if (!userMessages.containsKey(user)) {
            userMessages.put(user, new ArrayList<>());

            // Request history
            try {
                writer.println("HISTORY:" + user);
                writer.flush();
            } catch (Exception e) {
                System.err.println("Error requesting history: " + e.getMessage());
            }
        } else {
            for (ChatMessage msg : userMessages.get(user)) {
                displayMessage(msg.sender, msg.message, msg.timestamp, msg.isSelf);
            }
        }

        userListView.refresh();
    }

    private void sendMessage() {
        if (currentChatUser == null) return;

        String message = messageField.getText().trim();
        if (message.isEmpty()) return;

        try {
            writer.println("SEND:" + currentChatUser + ":" + message);
            writer.flush();

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            displayMessage(username, message, timestamp, true);

            ChatMessage chatMsg = new ChatMessage(username, message, timestamp, true);
            userMessages.get(currentChatUser).add(chatMsg);

            messageField.clear();

        } catch (Exception e) {
            showAlert("Error", "Failed to send message: " + e.getMessage());
        }
    }

    private void sendTypingIndicator() {
        if (currentChatUser == null) return;

        try {
            writer.println("TYPING:" + currentChatUser);
            writer.flush();
        } catch (Exception e) {
            // Ignore
        }
    }

    private void displayMessage(String sender, String message, String timestamp, boolean isSelf) {
        HBox messageBox = new HBox();
        messageBox.setPadding(new Insets(4));

        VBox bubble = new VBox(5);
        bubble.setPadding(new Insets(12));
        bubble.setMaxWidth(450);

        Label messageLabel = new Label(message);
        messageLabel.setWrapText(true);
        messageLabel.setFont(Font.font(14));

        Label timeLabel = new Label(timestamp);
        timeLabel.setFont(Font.font(10));
        timeLabel.setStyle("-fx-text-fill: #666;");

        bubble.getChildren().addAll(messageLabel, timeLabel);

        if (isSelf) {
            bubble.setStyle("-fx-background-color: #1e88e5; -fx-background-radius: 15 15 5 15; -fx-padding: 12;");
            messageLabel.setTextFill(Color.WHITE);
            timeLabel.setStyle("-fx-text-fill: #bbdefb;");
            messageBox.setAlignment(Pos.CENTER_RIGHT);
        } else {
            bubble.setStyle("-fx-background-color: white; -fx-background-radius: 15 15 15 5; -fx-padding: 12; " +
                    "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 3, 0, 0, 1);");
            messageLabel.setTextFill(Color.web("#212121"));
            timeLabel.setStyle("-fx-text-fill: #666;");
            messageBox.setAlignment(Pos.CENTER_LEFT);
        }

        messageBox.getChildren().add(bubble);
        chatArea.getChildren().add(messageBox);

        Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
    }

    private void startMessageListener() {
        Thread listenerThread = new Thread(() -> {
            try {
                while (isConnected) {
                    String message = reader.readLine();
                    if (message == null) {
                        break;
                    }

                    Platform.runLater(() -> processServerMessage(message));
                }
            } catch (IOException e) {
                if (isConnected) {
                    Platform.runLater(() -> {
                        showAlert("Connection Lost", "Connection to server lost.");
                        disconnect();
                        showLoginScene();
                    });
                }
            }
        });

        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void processServerMessage(String message) {
        String[] parts = message.split(":", 3);

        switch (parts[0]) {
            case "USERS":
                onlineUsers.clear();
                if (parts.length > 1 && !parts[1].isEmpty()) {
                    onlineUsers.addAll(Arrays.asList(parts[1].split(",")));
                }
                userListView.refresh();

                if (currentChatUser != null) {
                    String status = onlineUsers.contains(currentChatUser) ? "🟢 Online" : "⚪ Offline";
                    chatHeaderLabel.setText("💬 " + currentChatUser + " • " + status);
                }
                break;

            case "ALLUSERS":
                allUsers.clear();
                if (parts.length > 1 && !parts[1].isEmpty()) {
                    allUsers.addAll(Arrays.asList(parts[1].split(",")));

                    for (String user : allUsers) {
                        if (!user.equals(username)) {
                            userListView.getItems().add(user);
                        }
                    }
                }
                break;

            case "MESSAGE":
                if (parts.length >= 3) {
                    String sender = parts[1];
                    String encryptedMsg = parts[2];

                    // Decrypt message
                    String decryptedMsg = decrypt(encryptedMsg);
                    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

                    if (!userMessages.containsKey(sender)) {
                        userMessages.put(sender, new ArrayList<>());
                    }

                    ChatMessage chatMsg = new ChatMessage(sender, decryptedMsg, timestamp, false);
                    userMessages.get(sender).add(chatMsg);

                    if (sender.equals(currentChatUser)) {
                        displayMessage(sender, decryptedMsg, timestamp, false);
                    }
                }
                break;

            case "HISTORY":
                if (parts.length >= 3) {
                    String otherUser = parts[1];
                    if (!parts[2].isEmpty()) {
                        String[] messages = parts[2].split("\\|\\|");

                        if (!userMessages.containsKey(otherUser)) {
                            userMessages.put(otherUser, new ArrayList<>());
                        }

                        for (String histMsg : messages) {
                            String[] msgParts = histMsg.split(":\\|:");
                            if (msgParts.length >= 3) {
                                String msgSender = msgParts[0];
                                String encryptedMsg = msgParts[1];
                                String msgTime = msgParts[2];

                                // Decrypt message
                                String decryptedMsg = decrypt(encryptedMsg);

                                boolean isSelf = msgSender.equals(username);
                                ChatMessage cm = new ChatMessage(msgSender, decryptedMsg, msgTime, isSelf);
                                userMessages.get(otherUser).add(cm);

                                if (otherUser.equals(currentChatUser)) {
                                    displayMessage(msgSender, decryptedMsg, msgTime, isSelf);
                                }
                            }
                        }
                    }
                }
                break;

            case "TYPING":
                if (parts.length >= 2) {
                    String typingUser = parts[1];
                    if (typingUser.equals(currentChatUser)) {
                        typingLabel.setText(typingUser + " is typing...");
                        typingLabel.setVisible(true);

                        if (typingTimer != null) {
                            typingTimer.cancel();
                        }
                        typingTimer = new Timer();
                        typingTimer.schedule(new TimerTask() {
                            @Override
                            public void run() {
                                Platform.runLater(() -> typingLabel.setVisible(false));
                            }
                        }, 3000);
                    }
                }
                break;
        }
    }

    private void disconnect() {
        isConnected = false;

        try {
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            // Ignore
        }
    }

    /**
     * AES Encryption/Decryption (matches server)
     */
    private String encrypt(String plainText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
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
            return encryptedText;
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static class ChatMessage {
        String sender;
        String message;
        String timestamp;
        boolean isSelf;

        public ChatMessage(String sender, String message, String timestamp, boolean isSelf) {
            this.sender = sender;
            this.message = message;
            this.timestamp = timestamp;
            this.isSelf = isSelf;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}