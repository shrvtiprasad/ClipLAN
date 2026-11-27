# ClipLAN – LAN Clipboard Sharing Application

ClipLAN is a lightweight, beginner-friendly Java desktop application designed to share clipboard text seamlessly across multiple computers connected to the same Local Area Network (LAN) or Wi-Fi.

---

## 1. Features
- **Host / Server Mode:** Any computer can start the server on port `5000` with one click.
- **Client Mode:** Other computers connect manually using the host's IPv4 address.
- **System Clipboard Integration:** Uses Java AWT Clipboard API to fetch text from the operating system clipboard and copy received text back with one click.
- **Multithreaded Networking:** Non-blocking socket communication allows multiple clients to connect and exchange messages in real-time.
- **Dark & Teal UI:** Clean theme matching the official ClipLAN branding palette (`#222831` background and `#76ABAE` teal accents).
- **Branding Assets Integration:**
  - `assets/logo.png`: Displayed proportionally in the application header.
  - `assets/icon.png`: Configured as the window titlebar and taskbar icon (`setIconImage()`).
  - `assets/icon.ico`: Configured for the native Windows executable and installer using `jpackage`.
- **Message History:** Automatically logs all sent and received snippets with timestamps in `history.txt`.
- **Status Notifications:** Real-time updates when peers join, leave, or broadcast clipboard snippets.

---

## 2. Project File Structure
```text
Clip/
│
├── Main.java              # Swing GUI, clipboard integration, file history, and branding
├── Server.java            # ServerSocket, client connection acceptance, and message broadcasting
├── Client.java            # Socket connection, background listener thread, and message sending
│
├── assets/
│   ├── logo.png           # Header logo image (scaled smoothly in the UI)
│   ├── icon.png           # Window & taskbar icon for Java Swing
│   └── icon.ico           # Windows application and installer icon for jpackage
│
├── package-windows.bat    # Automation script to compile, create JAR, and build .exe via jpackage
├── history.txt            # Automatically created log storing all shared clipboard entries
└── README.md              # Documentation and run instructions
```

---

## 3. Requirements
- **Java Development Kit (JDK):** Version 21 or higher
- **Operating System:** Windows, macOS, or Linux (tested on Windows 10/11)
- **Network:** Both computers must be connected to the same Wi-Fi or LAN router / hotspot.

---

## 4. How to Compile and Run

Open Command Prompt or PowerShell in the project directory (`F:\projs\Clip`):

### Step 1: Compile all Java files
```bash
javac Server.java Client.java Main.java
```

### Step 2: Run the Application
```bash
java Main
```

---

## 5. How to Package into a Standalone Windows Executable (.exe)

ClipLAN is configured to use `assets/icon.ico` with Java 21's `jpackage` tool to produce a standalone Windows application:

### Quick Method:
Run the included batch script:
```cmd
package-windows.bat
```

### Manual Method:
1. **Create the bundled JAR:**
   ```cmd
   jar --create --file ClipLAN.jar --main-class Main *.class assets
   ```
2. **Generate Windows executable with icon:**
   ```cmd
   jpackage --type app-image --name "ClipLAN" --input . --main-jar ClipLAN.jar --main-class Main --icon "assets/icon.ico" --dest dist
   ```
   The standalone executable with custom branding icon will be located at:
   `dist\ClipLAN\ClipLAN.exe`

3. **Generate Windows installer (.exe):**
   ```cmd
   jpackage --type exe --name "ClipLAN" --input . --main-jar ClipLAN.jar --main-class Main --icon "assets/icon.ico" --dest dist --win-shortcut --win-menu
   ```

---

## 6. How to Test on a Single Computer (Localhost)

You can easily test the entire workflow on a single computer by opening two instances of the app:

1. **Instance 1 (Host):**
   - Run `java Main`.
   - Keep `Your Name` (e.g. `User-Host`).
   - Click **Start Server**.
   - The status updates to: *"Server active on port 5000. Waiting for LAN connections..."* and automatically connects as a participant.

2. **Instance 2 (Client):**
   - Open a second terminal window and run `java Main`.
   - Change `Your Name` to `User-Client`.
   - Set Server IP to `127.0.0.1` and Port to `5000`.
   - Click **Connect**.

3. **Exchange Clipboard Content:**
   - On Instance 1, copy any text from your browser or notepad, click **Paste from Clipboard**, and click **Send Clipboard**.
   - On Instance 2, the message will appear instantly in the right panel.
   - On Instance 2, click **Copy Received Text** and press `Ctrl + V` in Notepad to verify!

---

## 7. How to Test Across Two Laptops on the Same Wi-Fi

### On Laptop 1 (Host / Server):
1. Connect Laptop 1 to your Wi-Fi network.
2. Open Windows Command Prompt (`cmd`) and type:
   ```cmd
   ipconfig
   ```
3. Look for the **Wireless LAN adapter Wi-Fi** section and note down the **IPv4 Address** (e.g. `192.168.1.15`).
4. Launch ClipLAN on Laptop 1:
   ```cmd
   java Main
   ```
5. Click **Start Server**.
6. *(Important)* If Windows Defender Firewall prompts you with an alert, click **Allow Access** for Private networks.

### On Laptop 2 (Client):
1. Connect Laptop 2 to the **exact same Wi-Fi network**.
2. Launch ClipLAN on Laptop 2:
   ```cmd
   java Main
   ```
3. In the **Server IP** input field, enter Laptop 1's IPv4 address (e.g. `192.168.1.15`).
4. Keep the port as `5000`.
5. Click **Connect**.
6. The status will update to *"Connected to 192.168.1.15:5000"*.
7. You can now copy text on either laptop, send it, and paste it on the other laptop!

---

## 8. Troubleshooting Common LAN Issues
- **Connection Timed Out / Refused:**
  - Check if both laptops are on the exact same Wi-Fi / hotspot. (Some college Wi-Fi networks enable "AP Client Isolation", which blocks communication between laptops. If so, connect both laptops to a mobile phone Wi-Fi hotspot).
  - Verify that Windows Firewall on the Server laptop is not blocking port `5000`. You can temporarily allow Java through Windows Firewall.
