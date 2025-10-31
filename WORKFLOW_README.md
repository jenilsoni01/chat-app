# Chat Application Workflow Guide

## 🔄 Client & Server Communication Flow

This guide explains how the chat application works from **BOTH CLIENT and SERVER perspectives**, including connection establishment, message routing, and encryption.

## 📋 Table of Contents

1. [Connection Workflow](#connection-workflow)
   - [Client-Side Connection](#client-side-connection)
   - [Server-Side Connection Handling](#server-side-connection-handling)
2. [Message Sending Workflow](#message-sending-workflow)
3. [Message Receiving Workflow](#message-receiving-workflow)
4. [Server Message Processing & Forwarding](#server-message-processing--forwarding)
5. [Encryption Workflow](#encryption-workflow)
6. [Protocol Specification](#protocol-specification)

---

## 🔌 Connection Workflow

### Client-Side Connection

#### Step 1: Initialize Socket Connection (CLIENT)

```java
// ChatClient.java - login() method
// Create socket with timeout configuration
socket = new Socket();
socket.connect(new InetSocketAddress(serverIp, port), 5000); // 5 second timeout
socket.setKeepAlive(true);  // Keep connection alive
socket.setTcpNoDelay(true); // Disable Nagle's algorithm for real-time chat

// Setup input/output streams
reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
```

**Key Points:**

- **5-second timeout** prevents indefinite waiting
- **KeepAlive** maintains connection during idle periods
- **TcpNoDelay** ensures immediate packet sending (critical for chat)
- **UTF-8 encoding** supports international characters

---

### Step 2: Send Login Request (CLIENT)

```java
// Format: LOGIN:username:password
writer.println("LOGIN:" + user + ":" + pass);
writer.flush(); // Force immediate send

// Wait for server response
String response = reader.readLine();

if (response.startsWith("SUCCESS")) {
    username = user;
    isConnected = true;
    startMessageListener();  // Start background thread
    showChatScene();         // Switch to chat UI
} else if (response.startsWith("ERROR")) {
    String error = response.split(":", 2)[1];
    showAlert("Login Failed", error);
    socket.close();
}
```

**Login Protocol:**

```
Client → Server: LOGIN:alice:pass123
Server → Client: SUCCESS
           OR
Server → Client: ERROR:Invalid credentials
```

---

### Step 3: Start Background Message Listener (CLIENT)

```java
// ChatClient.java
private void startMessageListener() {
    Thread listenerThread = new Thread(() -> {
        try {
            while (isConnected) {
                String message = reader.readLine();
                if (message == null) break; // Server closed connection

                // Process on JavaFX UI thread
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

    listenerThread.setDaemon(true); // Dies when main thread exits
    listenerThread.start();
}
```

**Why Background Thread?**

- Prevents UI from freezing while waiting for messages
- Daemon thread automatically terminates with application
- `Platform.runLater()` ensures UI updates on correct thread

---

### Server-Side Connection Handling

#### Step 1: Start Server Socket (SERVER)

```java
// ChatServer.java - startServer() method
private void startServer() {
    new Thread(() -> {
        try {
            serverSocket = new ServerSocket(PORT); // Listen on port 12345
            isRunning = true;

            log("✅ Server started on port " + PORT);
            Platform.runLater(() -> {
                statusLabel.setText("Status: Running");
                startButton.setDisable(true);
                stopButton.setDisable(false);
            });

            // Accept connections in a loop
            while (isRunning) {
                Socket clientSocket = serverSocket.accept(); // Blocking call

                // Handle each client in a separate thread
                ClientHandler handler = new ClientHandler(clientSocket);
                executor.submit(handler); // Thread pool manages threads

                log("📥 New connection from: " + clientSocket.getInetAddress());
            }

        } catch (IOException e) {
            if (isRunning) {
                log("❌ Server error: " + e.getMessage());
            }
        }
    }).start();
}
```

**Key Points:**

- **ServerSocket** listens on port 12345
- **accept()** blocks until client connects
- **ExecutorService** (thread pool) manages multiple clients efficiently
- Each client gets its own **ClientHandler** thread

---

### Step 2: ClientHandler Thread (SERVER)

```java
// ChatServer.java - ClientHandler inner class
private class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String username;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
            );
            writer = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8),
                true
            );
        } catch (IOException e) {
            log("❌ Error setting up client handler: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            String message;
            while ((message = reader.readLine()) != null) {
                processClientMessage(message); // Handle commands
            }
        } catch (IOException e) {
            log("❌ Client disconnected: " + username);
        } finally {
            cleanup(); // Remove from active users
        }
    }
}
```

**How it Works:**

1. Each **ClientHandler** runs in its own thread
2. Continuously **reads messages** from that client
3. **Processes commands** (LOGIN, SEND, HISTORY, etc.)
4. **Cleanup** on disconnect (remove from active users map)

---

### Step 3: Process Login (SERVER)

```java
// ChatServer.java - processClientMessage() method
private void processClientMessage(String message) {
    String[] parts = message.split(":", 3);
    String command = parts[0];

    switch (command) {
        case "LOGIN":
            if (parts.length >= 3) {
                String user = parts[1];
                String pass = parts[2];

                // Check database for credentials
                if (authenticateUser(user, pass)) {
                    username = user;
                    activeUsers.put(username, this); // Add to online users

                    writer.println("SUCCESS");
                    log("✅ " + username + " logged in");

                    // Send lists to this client
                    sendAllUsersList();

                    // Notify ALL clients of updated online users
                    broadcastOnlineUsers();

                } else {
                    writer.println("ERROR:Invalid username or password");
                }
            }
            break;
    }
}

// Verify credentials against SQLite database
private boolean authenticateUser(String username, String password) {
    try {
        String hashedPassword = hashPassword(password);
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        PreparedStatement stmt = dbConnection.prepareStatement(sql);
        stmt.setString(1, username);
        stmt.setString(2, hashedPassword);
        ResultSet rs = stmt.executeQuery();
        return rs.next(); // Returns true if user exists
    } catch (SQLException e) {
        return false;
    }
}
```

**Login Flow:**

```
1. Client sends: LOGIN:alice:pass123
2. Server checks database (SQLite)
3. If valid:
   - Add to activeUsers map
   - Send "SUCCESS" to client
   - Send all users list to client
   - Broadcast online users to ALL clients
4. If invalid:
   - Send "ERROR:Invalid username or password"
```

---

### Step 4: Broadcast Online Users (SERVER)

```java
// ChatServer.java
private void broadcastOnlineUsers() {
    String userList = String.join(",", activeUsers.keySet());
    String message = "USERS:" + userList;

    // Send to ALL connected clients
    for (ClientHandler handler : activeUsers.values()) {
        handler.sendMessage(message);
    }

    updateOnlineUsersList(); // Update server UI
}
```

**Result:**

```
Server → All Clients: USERS:alice,bob,charlie
```

This updates the green/white online status indicators in each client's user list.

---

## 📤 Message Sending Workflow

### Step 1: User Types Message

```java
// In showChatScene() - Message field setup
messageField.textProperty().addListener((obs, oldVal, newVal) -> {
    if (currentChatUser != null && !newVal.isEmpty()) {
        sendTypingIndicator(); // Notify recipient you're typing
    }
});
```

---

### Step 2: Send Message (CLIENT)

```java
// ChatClient.java - sendMessage() method
private void sendMessage() {
    if (currentChatUser == null) return; // No chat selected

    String message = messageField.getText().trim();
    if (message.isEmpty()) return; // Don't send empty messages

    try {
        // ⚠️ IMPORTANT: Client sends PLAINTEXT (not encrypted)
        // Format: SEND:recipient:plaintext_message
        writer.println("SEND:" + currentChatUser + ":" + message);
        writer.flush();

        // Display immediately in UI (optimistic update)
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        displayMessage(username, message, timestamp, true);

        // Store in local cache (plaintext)
        ChatMessage chatMsg = new ChatMessage(username, message, timestamp, true);
        userMessages.get(currentChatUser).add(chatMsg);

        messageField.clear(); // Clear input field

    } catch (Exception e) {
        showAlert("Error", "Failed to send message: " + e.getMessage());
    }
}
```

**Message Send Protocol:**

```
CLIENT → SERVER: SEND:bob:Hello, how are you?  [PLAINTEXT - Not Encrypted]
         ↓
SERVER encrypts: "Hello, how are you?" → "XYZ123encrypted=="
         ↓
SERVER → BOB: MESSAGE:alice:XYZ123encrypted==  [ENCRYPTED]
```

**⚠️ Security Note:** This is NOT true end-to-end encryption. The server can read messages in plaintext.

---

### Step 3: Display Sent Message

```java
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

    bubble.getChildren().addAll(messageLabel, timeLabel);

    if (isSelf) {
        // Sent messages (right-aligned, blue)
        bubble.setStyle("-fx-background-color: #1e88e5; -fx-background-radius: 15 15 5 15;");
        messageLabel.setTextFill(Color.WHITE);
        timeLabel.setStyle("-fx-text-fill: #bbdefb;");
        messageBox.setAlignment(Pos.CENTER_RIGHT);
    } else {
        // Received messages (left-aligned, white)
        bubble.setStyle("-fx-background-color: white; -fx-background-radius: 15 15 15 5; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 3, 0, 0, 1);");
        messageLabel.setTextFill(Color.web("#212121"));
        messageBox.setAlignment(Pos.CENTER_LEFT);
    }

    messageBox.getChildren().add(bubble);
    chatArea.getChildren().add(messageBox);

    // Auto-scroll to bottom
    Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
}
```

---

## 📥 Message Receiving Workflow (CLIENT)

### Step 1: Server Sends Encrypted Message

When Alice sends a message to Bob, the server forwards it **encrypted**:

```
Server → Bob: MESSAGE:alice:XYZ123encrypted==  [ENCRYPTED by server]
```

---

### Step 2: Client Decrypts and Displays Message

```java
// ChatClient.java - processServerMessage() method
private void processServerMessage(String message) {
    String[] parts = message.split(":", 3); // Split into max 3 parts

    switch (parts[0]) {
        case "MESSAGE":
            if (parts.length >= 3) {
                String sender = parts[1];           // Who sent it (e.g., "alice")
                String encryptedMsg = parts[2];     // Encrypted content from server

                // 🔓 CLIENT DECRYPTS the message using AES-128
                String decryptedMsg = decrypt(encryptedMsg);
                // "XYZ123encrypted==" → "Hello Bob!"

                String timestamp = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("HH:mm")
                );

                // Store DECRYPTED message in local cache
                if (!userMessages.containsKey(sender)) {
                    userMessages.put(sender, new ArrayList<>());
                }

                ChatMessage chatMsg = new ChatMessage(sender, decryptedMsg, timestamp, false);
                userMessages.get(sender).add(chatMsg);

                // Display DECRYPTED message if currently chatting with sender
                if (sender.equals(currentChatUser)) {
                    displayMessage(sender, decryptedMsg, timestamp, false);
                }
            }
            break;
    }
}
```

**Key Points (CLIENT):**

- Client **receives encrypted** messages from server
- Client **decrypts** using the same AES-128 key as server
- Messages are **cached in plaintext** locally for fast access
- Messages only **display** if chat window is open with that user
- **Timestamp** generated on receipt (could be improved with server timestamp)

---

## 🔀 Server Message Processing & Forwarding

### Step 1: Receive Message from Client (SERVER)

```java
// ChatServer.java - ClientHandler.processClientMessage()
case "SEND":
    if (parts.length >= 3) {
        String recipient = parts[1];        // e.g., "bob"
        String plainMessage = parts[2];     // ⚠️ Receives PLAINTEXT from client!
                                            // e.g., "Hello Bob!"

        // 🔒 SERVER ENCRYPTS the plaintext message using AES-128
        String encryptedMsg = encrypt(plainMessage);
        // "Hello Bob!" → "XYZ123encrypted=="

        // Store ENCRYPTED message in database
        saveMessage(username, recipient, encryptedMsg);

        // Forward ENCRYPTED message to recipient if online
        ClientHandler recipientHandler = activeUsers.get(recipient);
        if (recipientHandler != null) {
            recipientHandler.sendMessage("MESSAGE:" + username + ":" + encryptedMsg);
            log("📨 Message: " + username + " → " + recipient);
        }
    }
    break;
```

**Complete Message Flow:**

```
Alice (Client) → Server: SEND:bob:Hello Bob!  [PLAINTEXT]
                    ↓
       Server encrypts: "Hello Bob!" → "XYZ123encrypted=="
                    ↓
       Server → Database: INSERT INTO messages (message = "XYZ123encrypted==")
                    ↓
       Server → Bob (Client): MESSAGE:alice:XYZ123encrypted==  [ENCRYPTED]
                    ↓
       Bob decrypts: "XYZ123encrypted==" → "Hello Bob!"
```

**🔐 Encryption Points:**

1. ❌ Client → Server: **PLAINTEXT** (not encrypted)
2. ✅ Server encrypts before storing and forwarding
3. ✅ Database stores: **ENCRYPTED**
4. ✅ Server → Client: **ENCRYPTED**
5. ✅ Client decrypts for display

---

### Step 2: Save Encrypted Message to Database (SERVER)

```java
// ChatServer.java
private void saveMessage(String sender, String recipient, String encryptedMessage) {
    try {
        String timestamp = LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        );

        String sql = "INSERT INTO messages (sender, recipient, message, timestamp) VALUES (?, ?, ?, ?)";
        PreparedStatement stmt = dbConnection.prepareStatement(sql);
        stmt.setString(1, sender);
        stmt.setString(2, recipient);
        stmt.setString(3, encryptedMessage);
        stmt.setString(4, timestamp);
        stmt.executeUpdate();

        log("💾 Saved message to database");

    } catch (SQLException e) {
        log("❌ Database error: " + e.getMessage());
    }
}
```

**Database Schema:**

```sql
CREATE TABLE messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sender TEXT NOT NULL,
    recipient TEXT NOT NULL,
    message TEXT NOT NULL,
    timestamp TEXT NOT NULL
);
```

---

### Step 3: Handle Message History Request (SERVER)

```java
// ChatServer.java
case "HISTORY":
    if (parts.length >= 2) {
        String otherUser = parts[1];

        try {
            // Query database for messages between these two users
            String sql = "SELECT sender, message, timestamp FROM messages " +
                        "WHERE (sender = ? AND recipient = ?) OR (sender = ? AND recipient = ?) " +
                        "ORDER BY timestamp ASC";

            PreparedStatement stmt = dbConnection.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, otherUser);
            stmt.setString(3, otherUser);
            stmt.setString(4, username);

            ResultSet rs = stmt.executeQuery();

            // Build history string
            StringBuilder history = new StringBuilder();
            while (rs.next()) {
                String sender = rs.getString("sender");
                String message = rs.getString("message");
                String timestamp = rs.getString("timestamp");

                // Format: sender:|:encryptedMsg:|:timestamp
                history.append(sender).append(":|:")
                       .append(message).append(":|:")
                       .append(timestamp).append("||");
            }

            // Send history to client
            writer.println("HISTORY:" + otherUser + ":" + history.toString());
            log("📜 Sent chat history: " + username + " ↔ " + otherUser);

        } catch (SQLException e) {
            log("❌ Database error: " + e.getMessage());
        }
    }
    break;
```

**History Protocol:**

```
Client → Server: HISTORY:bob
Server queries database...
Server → Client: HISTORY:bob:alice:|:MSG1=:|:10:30||bob:|:MSG2=:|:10:32||alice:|:MSG3=:|:10:35
```

---

### Step 4: Handle Typing Indicator (SERVER)

```java
// ChatServer.java
case "TYPING":
    if (parts.length >= 2) {
        String recipient = parts[1];

        // Forward typing indicator to recipient
        ClientHandler recipientHandler = activeUsers.get(recipient);
        if (recipientHandler != null) {
            recipientHandler.sendMessage("TYPING:" + username);
        }
    }
    break;
```

**Typing Flow:**

```
Alice types...
Alice → Server: TYPING:bob
Server → Bob: TYPING:alice
Bob sees: "alice is typing..."
```

---

## 📊 Complete End-to-End Message Flow

```
┌─────────────┐                 ┌─────────────┐                 ┌─────────────┐
│   Alice     │                 │   Server    │                 │     Bob     │
│  (Client)   │                 │             │                 │  (Client)   │
└──────┬──────┘                 └──────┬──────┘                 └──────┬──────┘
       │                               │                               │
       │ SEND:bob:Hello Bob!           │                               │
       │ [PLAINTEXT - Not Encrypted]   │                               │
       ├──────────────────────────────>│                               │
       │                               │                               │
       │                               │ [SERVER Encrypts]             │
       │                               │ "Hello Bob!" → "XYZ123=="     │
       │                               │                               │
       │                               │ [Save Encrypted to DB]        │
       │                               │ INSERT INTO messages...       │
       │                               │ message = "XYZ123=="          │
       │                               │                               │
       │                               │ MESSAGE:alice:XYZ123encrypted==        │
       │                               │ [ENCRYPTED]                   │
       │                               ├──────────────────────────────>│
       │                               │                               │
       │                               │                [CLIENT Decrypts]
       │                               │                "XYZ123==" → "Hello Bob!"
       │                               │                               │
       │                               │                ✓ Display: "Hello Bob!"
```

---

## 🔐 Encryption Workflow

### AES-128 Encryption Setup

```java
// Both ChatClient.java AND ChatServer.java
private static final String SECRET_KEY = "ChatAppKey12345!"; // 16 bytes for AES-128
```

**CRITICAL:** Both client and server must use the **exact same key** for encryption/decryption to work.

---

### 🔒 Encrypt Message (SERVER-SIDE ONLY)

**Note:** In this implementation, **only the server encrypts** messages. Clients send plaintext.

```java
// ChatServer.java - encrypt() method
private String encrypt(String plainText) {
    try {
        // Create AES key from SECRET_KEY (16 bytes)
        SecretKeySpec keySpec = new SecretKeySpec(
            SECRET_KEY.getBytes(StandardCharsets.UTF_8),
            "AES"
        );

        // Initialize cipher in encryption mode
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);

        // Encrypt plaintext → bytes
        byte[] encrypted = cipher.doFinal(
            plainText.getBytes(StandardCharsets.UTF_8)
        );

        // Encode to Base64 for safe transmission over network
        return Base64.getEncoder().encodeToString(encrypted);

    } catch (Exception e) {
        return plainText; // Fallback on error
    }
}
```

**Encryption Process (SERVER):**

```
Plaintext: "Hello Bob!"
    ↓
AES-128 Encrypt with key
    ↓
Binary: [01101010...]
    ↓
Base64 Encode (for network safety)
    ↓
Encrypted: "XYZ123abc=="
```

---

### 🔓 Decrypt Message (CLIENT-SIDE)

**Note:** Clients decrypt messages received from the server.

```java
// ChatClient.java - decrypt() method
private String decrypt(String encryptedText) {
    try {
        // Create AES key from SECRET_KEY (must match server's key!)
        SecretKeySpec keySpec = new SecretKeySpec(
            SECRET_KEY.getBytes(StandardCharsets.UTF_8),
            "AES"
        );

        // Initialize cipher in decryption mode
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, keySpec);

        // Decode Base64 → bytes
        byte[] encryptedBytes = Base64.getDecoder().decode(encryptedText);

        // Decrypt bytes → plaintext
        byte[] decrypted = cipher.doFinal(encryptedBytes);
        return new String(decrypted, StandardCharsets.UTF_8);

    } catch (Exception e) {
        return encryptedText; // Fallback on error
    }
}
```

**Decryption Process (CLIENT):**

```
Encrypted: "XYZ123abc=="
    ↓
Base64 Decode
    ↓
Binary: [01101010...]
    ↓
AES-128 Decrypt with key
    ↓
Plaintext: "Hello Bob!"
```

---

### 📊 Complete Encryption/Decryption Flow

```
┌──────────────────────────────────────────────────────────────────┐
│                  ENCRYPTION/DECRYPTION FLOW                      │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Alice (Client)          Server               Bob (Client)      │
│       │                    │                      │             │
│  1. Types: "Hi Bob!"       │                      │             │
│       │                    │                      │             │
│  2. Sends PLAINTEXT        │                      │             │
│       │─────────────────>  │                      │             │
│       "SEND:bob:Hi Bob!"   │                      │             │
│       [NOT ENCRYPTED]      │                      │             │
│                            │                      │             │
│                       3. Encrypts                 │             │
│                       "Hi Bob!" → "ABC123=="      │             │
│                            │                      │             │
│                       4. Saves encrypted to DB    │             │
│                            │                      │             │
│                       5. Forwards ENCRYPTED       │             │
│                            │───────────────────>  │             │
│                            "MESSAGE:alice:ABC123==" │           │
│                            [ENCRYPTED]            │             │
│                                                   │             │
│                                              6. Decrypts         │
│                                              "ABC123==" → "Hi Bob!"│
│                                                   │             │
│                                              7. Displays         │
│                                              "Hi Bob!"           │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘

KEY SECURITY POINTS:
✅ Database stores encrypted messages
✅ Messages between server ↔ clients are encrypted
❌ Messages from client → server are PLAINTEXT (vulnerability!)
❌ Server can read all messages (not true E2E encryption)
```

---

## 📡 Protocol Specification

### Client → Server Commands

| Command      | Format                       | Description          |
| ------------ | ---------------------------- | -------------------- |
| **LOGIN**    | `LOGIN:username:password`    | Authenticate user    |
| **REGISTER** | `REGISTER:username:password` | Create new account   |
| **SEND**     | `SEND:recipient:message`     | Send message to user |
| **HISTORY**  | `HISTORY:username`           | Request chat history |
| **TYPING**   | `TYPING:recipient`           | Notify typing status |

---

### Server → Client Responses

| Response     | Format                              | Description          |
| ------------ | ----------------------------------- | -------------------- |
| **SUCCESS**  | `SUCCESS`                           | Operation succeeded  |
| **ERROR**    | `ERROR:message`                     | Operation failed     |
| **MESSAGE**  | `MESSAGE:sender:encrypted`          | Incoming message     |
| **USERS**    | `USERS:user1,user2,user3`           | Online users list    |
| **ALLUSERS** | `ALLUSERS:user1,user2,user3`        | All registered users |
| **HISTORY**  | `HISTORY:user:msg1\|\|msg2\|\|msg3` | Chat history         |
| **TYPING**   | `TYPING:username`                   | User is typing       |

---

### History Message Format

Each history message is separated by `||`:

```
HISTORY:bob:alice:|:encrypted1:|:10:30||bob:|:encrypted2:|:10:32||alice:|:encrypted3:|:10:35
```

Breaking it down:

```
alice:|:encrypted1:|:10:30    → Alice sent encrypted message at 10:30
bob:|:encrypted2:|:10:32      → Bob sent encrypted message at 10:32
alice:|:encrypted3:|:10:35    → Alice sent encrypted message at 10:35
```

---

## 🔄 Complete Message Flow Example (Already Updated Above)

See the "Complete End-to-End Message Flow" diagram in the "Server Message Processing & Forwarding" section above for the full client-server-client message flow.

---

## 🎯 Key Takeaways

### Connection Best Practices (CLIENT & SERVER)

✅ **Client**: Use **timeout** to prevent hanging  
✅ **Client**: Enable **KeepAlive** for long connections  
✅ **Client**: Use **TcpNoDelay** for real-time applications  
✅ **Both**: Always **flush** writer after sending  
✅ **Server**: Use **thread pool** (ExecutorService) for multiple clients  
✅ **Server**: Each client gets its own **ClientHandler** thread

### Message Handling Best Practices

#### Current Implementation:

✅ **Client**: Sends **plaintext** messages to server  
✅ **Server**: **Encrypts** messages using AES-128 before forwarding  
✅ **Server**: **Stores encrypted** messages in SQLite database  
✅ **Client**: **Decrypts** received messages from server  
✅ **Client**: **Caches** decrypted messages locally for fast access  
✅ **Both**: **Validate** input before sending  
✅ **Both**: Use **background threads** for network I/O  
✅ **Client**: Update UI on **JavaFX thread** (`Platform.runLater`)

#### ⚠️ Security Limitations:

❌ **Not true E2E encryption** - Server can read all messages  
❌ **Client → Server traffic is unencrypted** - Vulnerable to interception  
❌ **Hardcoded encryption key** - Should use key management system  
❌ **No TLS/SSL** - Network traffic vulnerable to man-in-the-middle attacks

#### 💡 Improvements for Production:

- Implement **client-side encryption** (true E2E)
- Use **TLS/SSL** for socket connections
- Implement **key exchange** protocol (Diffie-Hellman)
- Use **asymmetric encryption** (RSA + AES hybrid)
- Store keys in **secure key vault** (not hardcoded)

### Error Handling

✅ **Client**: Handle **connection timeouts**  
✅ **Client**: Detect **server disconnection**  
✅ **Both**: Graceful **fallback** on encryption errors  
✅ **Client**: User-friendly **error messages**  
✅ **Server**: Log all operations for debugging

---

## 🚀 Performance Optimizations

### Client-Side:

1. **Lazy Message Loading**: Only request history when opening chat
2. **Message Caching**: Store decrypted messages to avoid re-decryption
3. **Optimistic Updates**: Display sent messages immediately
4. **Daemon Threads**: Background threads don't block app exit
5. **Scroll Optimization**: Only scroll to bottom when new message added

### Server-Side:

1. **Thread Pool**: Reuse threads with `CachedThreadPool`
2. **Database Connection**: Keep single connection open
3. **Concurrent HashMap**: Thread-safe user management
4. **Efficient Broadcasting**: Only send to online users
5. **Prepared Statements**: Prevent SQL injection and improve performance

---

## 🔧 Troubleshooting

### Connection Issues (CLIENT)

```java
// Check if server is running
socket.connect(new InetSocketAddress(serverIp, port), 5000);

// If timeout: Server not responding
// If UnknownHost: Check server IP
// If ConnectionRefused: Wrong port or server not listening
```

### Connection Issues (SERVER)

```java
// Check if port is already in use
serverSocket = new ServerSocket(PORT);

// If BindException: Port 12345 already in use
// Solution: Close other instance or change PORT
```

### Encryption Issues (BOTH)

```java
// Ensure SECRET_KEY is exactly 16 bytes
private static final String SECRET_KEY = "ChatAppKey12345!"; // ✅ 16 chars
private static final String SECRET_KEY = "TooShort";         // ❌ 8 chars

// IMPORTANT: Client and server MUST use the SAME key!
```

### Message Not Displaying (CLIENT)

```java
// Check current chat user matches sender
if (sender.equals(currentChatUser)) {
    displayMessage(sender, decryptedMsg, timestamp, false);
}
```

### Message Not Delivered (SERVER)

```java
// Check if recipient is online
ClientHandler recipientHandler = activeUsers.get(recipient);
if (recipientHandler != null) {
    recipientHandler.sendMessage("MESSAGE:" + username + ":" + encryptedMsg);
} else {
    // Recipient offline - message saved to DB but not delivered in real-time
}
```

---

## 📚 Architecture Summary

```
┌─────────────────────────────────────────────────────────────────┐
│                        CHAT APPLICATION                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌──────────────┐           ┌──────────────┐           ┌──────────────┐
│  │   CLIENT     │           │    SERVER    │           │   CLIENT     │
│  │   (Alice)    │           │              │           │    (Bob)     │
│  └──────┬───────┘           └──────┬───────┘           └──────┬───────┘
│         │                          │                          │
│  ┌──────▼───────┐           ┌──────▼───────┐           ┌──────▼───────┐
│  │ JavaFX GUI   │           │ ServerSocket │           │ JavaFX GUI   │
│  │ - Login UI   │           │ Port: 12345  │           │ - Login UI   │
│  │ - Chat UI    │           │              │           │ - Chat UI    │
│  └──────┬───────┘           └──────┬───────┘           └──────┬───────┘
│         │                          │                          │
│  ┌──────▼───────┐           ┌──────▼───────┐           ┌──────▼───────┐
│  │ TCP Socket   │◄─────────►│ ClientHandler│◄─────────►│ TCP Socket   │
│  │ Connection   │           │ Thread Pool  │           │ Connection   │
│  └──────┬───────┘           └──────┬───────┘           └──────┬───────┘
│         │                          │                          │
│  ┌──────▼───────┐           ┌──────▼───────┐           ┌──────▼───────┐
│  │ ❌ No Client │           │ ✅ SERVER    │           │ ✅ CLIENT    │
│  │  Encryption  │           │ AES Encrypt  │           │ AES Decrypt  │
│  │              │           │              │           │              │
│  └──────────────┘           └──────┬───────┘           └──────────────┘
│                                    │
│                             ┌──────▼───────┐
│                             │ SQLite DB    │
│                             │ - users      │
│                             │ - messages   │
│                             │ (encrypted)  │
│                             └──────────────┘
│                                                                 │
└─────────────────────────────────────────────────────────────────┘

Protocol: TCP/IP over Socket Connections
Encryption: AES-128 with Base64 Encoding (SERVER-SIDE ONLY)
  ⚠️ Client → Server: PLAINTEXT (not encrypted)
  ✅ Server → Client: ENCRYPTED
  ✅ Database Storage: ENCRYPTED
Database: SQLite (chat_app.db)
Threading: Multi-threaded with ExecutorService
```

---

## 🔐 ENCRYPTION SUMMARY

### What Gets Encrypted:

1. ✅ **Messages in database** - Stored encrypted
2. ✅ **Server → Client messages** - Transmitted encrypted
3. ✅ **Client stores decrypted** - Local cache is plaintext

### What's NOT Encrypted:

1. ❌ **Client → Server messages** - Sent as plaintext
2. ❌ **Socket connection** - No TLS/SSL
3. ❌ **Passwords** - Sent plaintext during login (hashed in DB)

### Security Model:

```
This is SERVER-SIDE ENCRYPTION, not END-TO-END encryption.

Server-Side Encryption:
  - Server can read all messages
  - Protects data at rest (in database)
  - Protects server-to-client transmission

True E2E Encryption would be:
  - Client encrypts before sending
  - Server cannot decrypt (only routes)
  - Only recipient can decrypt
```

---

**Built with ❤️ for Computer Networks Course**  
_TCP Sockets • Multi-threading • AES-128 Server-Side Encryption • SQLite Database • JavaFX GUI_

**⚠️ Note:** This implements server-side encryption for educational purposes. Production applications should use client-side encryption (E2E) and TLS/SSL for network security.
