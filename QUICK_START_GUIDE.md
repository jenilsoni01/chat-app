# 🚀 Quick Start Guide - Chat App

Get your encrypted chat application running in **5 minutes**!

---

## ✅ What You're Building

**Chat App** - A secure one-to-one messaging application with:
- 🌐 TCP Socket Programming
- 🔐 AES-128 Encryption
- 💬 Real-time Messaging
- 💾 SQLite Database
- 🎨 Modern JavaFX UI

---

## 📋 Prerequisites Checklist

- [ ] Java JDK 17+ installed → `java -version`
- [ ] JavaFX SDK downloaded from [gluonhq.com](https://gluonhq.com/products/javafx/)
- [ ] SQLite JDBC: [Download JAR](https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.43.0.0/sqlite-jdbc-3.43.0.0.jar)
- [ ] IntelliJ IDEA or Eclipse

---

## ⚡ 5-Minute Setup (IntelliJ IDEA)

### Step 1: Create Project (30 sec)
```
File → New → Project → Java
Select Java 17+ → Create
```

### Step 2: Add Libraries (1 min)
```
File → Project Structure → Libraries → +

1. Add JavaFX:
   C:\javafx-sdk-17\lib → Select all JARs

2. Add SQLite:
   Select sqlite-jdbc-3.43.0.0.jar
```

### Step 3: Add Files (30 sec)
```
Copy to src/:
- ChatServer.java
- ChatClient.java
```

### Step 4: Configure VM Options (1 min)

**Both ChatServer and ChatClient:**
```
Right-click → Modify Run Configuration → VM options:

--module-path "C:\javafx-sdk-17\lib" --add-modules javafx.controls

(Mac/Linux: /usr/local/javafx-sdk-17/lib)
```

### Step 5: Run! (2 min)
```
1. Run ChatServer → Click "▶ Start Server"
   ✅ Shows: "🟢 Running on TCP Port 12345"
   ✅ Shows: "🔐 AES-128 encryption enabled"

2. Run ChatClient → Login: alice / pass123
   ✅ Chat window opens

3. Run ChatClient again → Login: bob / pass123
   ✅ Bob appears in Alice's user list with 🟢

4. Alice clicks Bob → Types "Hi!" → Send
   ✅ Message encrypted and sent
   ✅ Bob receives and sees "Alice: Hi!"
   ✅ Alice's message NOT echoed back to her
```

---

## 🎯 First Test (2 Minutes)

### Test Encryption

```
1. ✅ Server shows "AES-128 encryption enabled"
2. ✅ Alice sends: "Test message"
3. ✅ Click "📊 Database" in server
4. ✅ Messages tab shows encrypted text (base64)
5. ✅ Example: "kJ8h3mP9qL2vX5..." instead of plain text
6. ✅ Bob receives and sees: "Test message" (decrypted)
```

### Test Message Routing

```
1. ✅ Alice sends to Bob: "Hello"
2. ✅ Alice's screen: Message on RIGHT (blue bubble)
3. ✅ Bob's screen: "Alice: Hello" on LEFT (white bubble)
4. ✅ Alice does NOT see message echoed back
5. ✅ Server logs: "💬 alice → bob (encrypted)"
```

### Test Online Status

```
1. ✅ Alice sees Bob with 🟢 (online)
2. ✅ Close Bob's window
3. ✅ Alice's list updates to: ⚪ bob (offline)
4. ✅ No manual refresh needed
```

**If all tests pass: SUCCESS! 🎉**

---

## 📊 Test Accounts

| Username | Password | Use For |
|----------|----------|---------|
| alice    | pass123  | User 1  |
| bob      | pass123  | User 2  |
| charlie  | pass123  | User 3  |

---

## 🐛 Quick Fixes

### ❌ "Module javafx.controls not found"
**Fix:** Check VM options path matches JavaFX location

### ❌ "Connection refused"
**Fix:** Start ChatServer FIRST, then click "Start Server"

### ❌ "Illegal key size" (rare)
**Fix:** Verify Java 17+ (includes unlimited strength crypto)

### ❌ Messages in plain text in database
**Fix:** Verify SECRET_KEY is identical in both files

### ❌ Can't connect over LAN
**Fix:** Allow port 12345 through firewall

---

## 💡 Pro Tips

1. **Multiple Clients**: Run ChatClient.java multiple times for different users
2. **Network Testing**: Use actual IP (192.168.x.x) for LAN testing
3. **View Encrypted Data**: Click "📊 Database" to see encrypted messages
4. **Search Users**: Use search box at top of user list
5. **Typing Indicator**: Start typing to show "user is typing..."

---

## 🎬 Demo Flow for Presentation

```
┌─────────────────────────────────────────────────────┐
│ STEP 1: Start Server                                │
│ Run ChatServer → Click "Start Server"               │
│ Show: TCP Port 12345, AES-128 encryption enabled    │
└─────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────┐
│ STEP 2: Connect Alice                               │
│ Run ChatClient → Login: alice/pass123               │
└─────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────┐
│ STEP 3: Connect Bob                                 │
│ Run ChatClient again → Login: bob/pass123           │
│ Show: Alice sees Bob go online (🟢)                 │
└─────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────┐
│ STEP 4: Send Encrypted Message                      │
│ Alice clicks Bob → Types "Secret!" → Send           │
│ Show: Encryption indicator "🔒 AES-128"             │
│ Show: Bob receives decrypted message                │
└─────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────┐
│ STEP 5: Verify Encryption                           │
│ Server: Click "📊 Database" → Messages tab          │
│ Show: Encrypted text in database (base64)           │
│ Show: NOT plain text                                │
└─────────────────────────────────────────────────────┘
```

---

## 📸 What You Should See

### Server Window
```
┌──────────────────────────────────────────────────┐
│ 🌐 Chat App Server                               │
│ Status: 🟢 Running on TCP Port 12345             │
│ Online Users: 2 | Total Messages: 5              │
│ [▶ Start] [⬛ Stop] [📊 Database]                │
├──────────────────────────────────────────────────┤
│ # 🚀 Quick Start Guide - WhatsApp-like Chat

Get your chat application running in **5 minutes**!

---

## ✅ Prerequisites Checklist

- [ ] Java JDK 17+ installed (check: `java -version`)
- [ ] JavaFX SDK downloaded from [gluonhq.com](https://gluonhq.com/products/javafx/)
- [ ] SQLite JDBC driver: [Download JAR](https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.43.0.0/sqlite-jdbc-3.43.0.0.jar)
- [ ] IntelliJ IDEA or Eclipse installed

---

## ⚡ 5-Minute Setup (IntelliJ IDEA)

### Step 1: Create Project (30 seconds)
```
File → New → Project → Java
Select Java 17+ SDK → Create
```

### Step 2: Add Libraries (1 minute)
```
File → Project Structure → Libraries → + → Java

1. Add JavaFX:
   Navigate to: C:\javafx-sdk-17\lib
   Select all JARs → OK

2. Add SQLite JDBC:
   Select: sqlite-jdbc-3.43.0.0.jar → OK
```

### Step 3: Add Source Files (1 minute)
```
1. Copy ChatServer.java to src/
2. Copy ChatClient.java to src/
```

### Step 4: Configure VM Options (1 minute)

**For ChatServer:**
```
Right-click ChatServer.java → Modify Run Configuration → VM options:

--module-path "C:\javafx-sdk-17\lib" --add-modules javafx.controls

(Mac/Linux: /usr/local/javafx-sdk-17/lib)
```

**For ChatClient:**
```
Same VM options as server
```

### Step 5: Run! (30 seconds)
```
1. Run ChatServer → Click "▶ Start Server"
2. Run ChatClient → Login as "alice" password "pass123"
3. Run ChatClient again → Login as "bob" password "pass123"
4. Start chatting!
```

---

## 🎯 First Test (1 Minute)

```
1. ✅ Server shows "Running on port 12345"
2. ✅ Alice logs in successfully
3. ✅ Bob logs in successfully
4. ✅ Alice sees Bob in user list with 🟢
5. ✅ Alice clicks on Bob's name
6. ✅ Alice types "Hi Bob!" and sends
7. ✅ Bob sees "Alice: Hi Bob!" appear
8. ✅ Alice's message appears on RIGHT (green)
9. ✅ Bob's received message on LEFT (white)
10. ✅ Bob replies "Hello!" → Alice receives it
```

**If all 10 steps work: SUCCESS! 🎉**

---

## 🐛 Quick Fixes

### ❌ "Module javafx.controls not found"
**Fix:** Check VM options path matches your JavaFX location

### ❌ "ClassNotFoundException: org.sqlite.JDBC"
**Fix:** Add sqlite-jdbc JAR to project libraries

### ❌ "Connection refused"
**Fix:** Start ChatServer FIRST, then click "Start Server"

### ❌ "User already logged in"
**Fix:** Each username can only login once. Use different names.

---

## 📊 Test Accounts

| Username | Password | Use Case |
|----------|----------|----------|
| alice    | pass123  | User 1   |
| bob      | pass123  | User 2   |
| charlie  | pass123  | User 3   |

---

## 💡 Pro Tips

1. **Multiple Clients**: Run `ChatClient` multiple times for different users
2. **Network Testing**: Change server IP to test over LAN
3. **Database Viewer**: Click "📊 View Database" in server to see all messages
4. **Search Users**: Use search box at top of user list
5. **Offline Messages**: Send to offline user → they'll receive when they login

---

## 🎬 Demo Flow

```
┌─────────────────────────────────────────────────────────┐
│ STEP 1: Start Server                                    │
│ Run ChatServer.java → Click "Start Server"              │
└─────────────────────────────────────────────────────────┘
↓
┌─────────────────────────────────────────────────────────┐
│ STEP 2: Connect Alice                                   │
│ Run ChatClient → Username: alice, Password: pass123     │
└─────────────────────────────────────────────────────────┘
↓
┌─────────────────────────────────────────────────────────┐
│ STEP 3: Connect Bob                                     │
│ Run ChatClient again → Username: bob, Password: pass123 │
└─────────────────────────────────────────────────────────┘
↓
┌─────────────────────────────────────────────────────────┐
│ STEP 4: Chat!                                           │
│ Alice clicks Bob → Types "Hi!" → Only Bob receives      │
│ Bob replies → Only Alice receives                       │
└─────────────────────────────────────────────────────────┘
```

---

## 📸 What You Should See

### Server Window
```
┌──────────────────────────────────────────┐
│ Server Status: 🟢 Running on port 12345  │
│ Online Users: 2                          │
│ [Start] [Stop] [View DB]                 │
├──────────────────────────────────────────┤
│ Server Logs:                             │
│ [12:30:45] ✅ Server started             │
│ [12:30:52] ✅ User logged in: alice      │
│ [12:31:03] ✅ User logged in: bob        │
│ [12:31:15] 💬 alice → bob: Hi Bob!      │
├──────────────────────────────────────────┤
│ 👥 Online Users                          │
│ • 🟢 alice                               │
│ • 🟢 bob                                 │
└──────────────────────────────────────────┘
```

### Client Window (Alice)
```
┌──────────────────────────────────────────┐
│ 💬 bob 🟢                                │
├──────────────────────────────────────────┤
│                                          │
│                                          │
│                      ┌──────────┐        │
│                      │ Hi Bob!  │  12:31 │
│                      └──────────┘        │
│  ┌──────────┐                            │
│  │ Hello!   │  12:32                     │
│  └──────────┘                            │
│                                          │
├──────────────────────────────────────────┤
│ [Type a message...        ] [📤 Send]   │
└──────────────────────────────────────────┘
```

---

## 🎓 Key Concepts Demonstrated

✅ **TCP Socket Programming** - Client connects to server  
✅ **One-to-One Messaging** - Private conversations only  
✅ **Message Routing** - Server routes to correct recipient  
✅ **No Echo** - Sender doesn't receive their own message  
✅ **Database Persistence** - Messages saved to SQLite  
✅ **Real-time Status** - Online/offline indicators  
✅ **Multi-threading** - Handle multiple clients concurrently  

---

## 🎯 Success Criteria

Your project works if:

1. ✅ Server starts without errors
2. ✅ Multiple clients can connect
3. ✅ Messages go ONLY to intended receiver
4. ✅ Own messages appear on right (green)
5. ✅ Received messages on left (white)
6. ✅ Online status shows correctly
7. ✅ Chat history loads from database
8. ✅ Offline messages are saved

---

## 📚 Next Steps

Once working:
1. ✅ Test with 3-4 users simultaneously
2. ✅ Try sending to offline user (check DB later)
3. ✅ Click "View Database" to see stored messages
4. ✅ Test on different computers (LAN)
5. ✅ Take screenshots for your report
6. ✅ Add optional features (encryption, groups, etc.)

---

## 🆘 Still Having Issues?

1. **Check full README.md** for detailed troubleshooting
2. **Verify Java version**: `java -version` (must be 17+)
3. **Confirm JavaFX path** in VM options is correct
4. **Ensure SQLite JAR** is in project libraries
5. **Start server BEFORE clients**
6. **Use localhost** for same-computer testing

---

## 🎉 You're Ready!

Follow these steps and you'll have a working WhatsApp-like chat app in **5 minutes**.

**Remember:**
- 🖥️ Start Server FIRST
- 👥 Run multiple Client instances
- 💬 Click on user to start chat
- ⌨️ Type and press Enter to send

**Happy Chatting! 💬🚀**