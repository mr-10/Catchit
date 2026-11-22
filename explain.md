# CatchIt — Architecture & Codebase Documentation

CatchIt is a high-speed, local-network (LAN/Hotspot) file-sharing application built for Android with an embedded, zero-dependency web sharing server. It enables seamless **two-way file transfers** between Android devices and any receiver equipped with a standard web browser (PC, Mac, iOS, Linux, or another Android phone), without requiring cloud services or an active internet connection.

---

## 1. High-Level Architecture Overview

CatchIt operates as a hybrid local application:
1. **Native Android Application**: Kotlin + Jetpack Compose UI with Navigation3 architecture.
2. **Embedded HTTP Web Server**: Built using NanoHTTPD running inside an Android Foreground Service (`TransferService`), serving web frontend assets (`assets/web/`) and REST API endpoints.
3. **P2P Discovery & Transfer Engine**: Socket and NSD/Multicast based peer-to-peer sharing between Android devices.

```mermaid
flowchart TB
    subgraph Android Device [Android Device - Sender/Host]
        UI[Jetpack Compose UI\n(HomeScreen, WebModeScreens, FileBrowserScreen)]
        VM[ViewModels\n(HomeViewModel, FileBrowserViewModel)]
        SVC[TransferService\n(Foreground Service)]
        SERVER[WebShareServer\n(NanoHTTPD Port 8080)]
        P2P[P2PTransferManager / Discovery]
        DB[(Room DB\nTransferHistoryDao)]
        STORE[StorageEngine / MediaStoreHelper]
    end

    subgraph Receiver [Receiver - Browser / PC / Phone]
        WEB[Web Dashboard\n(HTML5, CSS3, JS App)]
    end

    UI <--> VM
    VM <--> SVC
    SVC --> SERVER
    SVC --> P2P
    SERVER <--> DB
    SERVER <--> STORE
    SERVER <== HTTP / Wi-Fi / Hotspot ==> WEB
```

---

## 2. Main Codebase & Package Structure

```
com.mr10.catchit
├── CatchItApp.kt                # Application entry point
├── MainActivity.kt               # Single activity, sets up Jetpack Compose & Navigation3
├── data
│   ├── local
│   │   ├── AppDatabase.kt        # Room Database definition
│   │   ├── Converters.kt         # Type converters for Room
│   │   ├── dao
│   │   │   └── TransferHistoryDao.kt  # DB operations for transfer history
│   │   └── entity
│   │       └── TransferHistoryEntity.kt # Room Entity (Direction, Status, Peer info)
│   ├── model
│   │   ├── ActiveTransfer.kt     # In-memory data model for live transfer progress
│   │   ├── CatchItFile.kt        # Data class representing shared media/files
│   │   └── FileCategory.kt       # Enum (IMAGES, VIDEOS, MUSIC, DOCUMENTS, APPS, OTHERS)
│   └── util
│       ├── MediaStoreHelper.kt   # Queries Android MediaStore for local files
│       ├── StorageEngine.kt      # File copy, directory management & MediaScanner triggers
│       └── ThumbnailProvider.kt  # Generates bitmapped thumbnails for content URIs
├── network
│   ├── NetworkUtils.kt           # Local IP address detection
│   ├── QRGenerator.kt            # Generates ZXing QR codes for connection URLs
│   ├── discovery
│   │   └── P2PDiscoveryManager.kt# Multicast/NSD discovery for P2P transfers
│   ├── pairing
│   │   ├── HotspotManager.kt     # LocalOnlyHotspot configuration & credentials
│   │   └── WifiPairingManager.kt # Wi-Fi network connection helpers
│   ├── server
│   │   ├── CatchItServer.kt      # Native P2P server endpoint
│   │   └── WebShareServer.kt     # Embedded NanoHTTPD web share & upload server
│   └── transfer
│       └── P2PTransferManager.kt # Socket-based binary stream transfer manager
├── service
│   ├── CatchItTileService.kt     # Quick Settings Tile integration
│   └── TransferService.kt        # Foreground service managing server lifecycles
└── ui
    ├── component                 # Reusable Compose widgets (SpeedGraph, Dialogs)
    ├── navigation
    │   └── AppNavKey.kt          # Type-safe Navigation3 keys
    ├── screen
    │   ├── FileBrowserScreen.kt   # Media picker with categories, sorting & filters
    │   ├── FileBrowserViewModel.kt
    │   ├── HistoryScreen.kt       # DB history viewer
    │   ├── HistoryViewModel.kt
    │   ├── HomeScreen.kt          # Main dashboard (Send, Receive, Web Share, Tools)
    │   ├── HomeViewModel.kt       # Binds TransferService state to Compose UI
    │   ├── QRScannerScreen.kt     # CameraX barcode scanner
    │   ├── ReceiveModeScreen.kt   # QR Code & Server Status screen
    │   ├── TransferSessionScreen.kt# Real-time P2P progress monitor
    │   ├── TransferViewModel.kt
    │   └── WebModeScreens.kt      # Network setup & Web Sharing server interface
    └── theme                     # Material3 theme, typography & ShareMeOrange color scheme
```

---

## 3. Server Architecture (`WebShareServer.kt`)

`WebShareServer` extends NanoHTTPD to listen on local network ports (defaulting to port `8080` with automatic fallback to `8081`, `8082`, `8088`, `8089` if occupied).

### API Specification

| Method | Route | Description | Response / Payload |
|---|---|---|---|
| `GET` | `/` or `/index.html` | Serves `assets/web/index.html` | `text/html` |
| `GET` | `/style.css` | Serves `assets/web/style.css` | `text/css` |
| `GET` | `/app.js` | Serves `assets/web/app.js` | `application/javascript` |
| `GET` | `/download-app` | Serves CatchIt Android APK | `application/vnd.android.package-archive` |
| `GET` | `/api/session` | Sender metadata | `{ "ready": true, "deviceName": "Model", "ip": "IP", "port": 8080 }` |
| `GET` | `/api/files` | Shared file manifest | JSON array of `CatchItFile` items |
| `GET` | `/thumb/{id}` | Thumbnail stream | `image/jpeg` bitmap generated on demand |
| `GET` | `/api/download/{id}` | Download single file | File byte stream with `Content-Disposition` header |
| `GET` | `/api/download-batch` | Batch ZIP download | Dynamic `.zip` stream generated on the fly |
| `POST` | `/api/upload` | Upload file to Android | `multipart/form-data` saved to `Downloads/CatchIt` |
| `GET` | `/api/transfers` | Active & recent transfer status | JSON list of `ActiveTransfer` progress items |

### Stream Progress Tracking (`ProgressTrackingInputStream`)
When serving file downloads, `WebShareServer` wraps `ContentResolver.openInputStream(file.uri)` inside `ProgressTrackingInputStream`. As NanoHTTPD streams chunks out to the web browser socket, real-time byte counters update the `activeTransfers` StateFlow.

### Security Features
1. **Path Traversal Sanitization**: Uploaded filenames are sanitized via `File(name).name` and stripped of invalid characters to prevent writing outside designated target directories.
2. **Password Guard**: Optional HTTP Basic Authentication realm protection.

---

## 4. Web Sharing Dashboard (`assets/web/`)

The web UI is designed with a modern SHAREit-style dashboard that matches desktop and mobile browser viewports.

### Design Language
- **Primary Color**: Orange (`#FF6D00`)
- **Background**: Off-white (`#F8F9FA`)
- **Card Containers**: White (`#FFFFFF`) with subtle borders (`#E5E7EB`) and rounded corners (`16px`/`20px`)
- **Typography**: Plus Jakarta Sans / Inter

```
+-----------------------------------------------------------------------------------+
|  [C] CatchIt - High-Speed Local File Sharing    [Connected to Android] [App Apk]  |
+---------------------------------------------------------+-------------------------+
| 📦 Files Shared from Phone                              | 🚀 Send Files to Phone  |
| [All] [Images] [Videos] [Music] [Documents] [Others]    | +---------------------+ |
| [✓] 8 files selected • 1.2 GB        Sort: [Newest v]   | | Drag & Drop Files   | |
| +-----------------------------------------------------+ | | or [Select Files]   | |
| | [✓] 🖼️ IMG_20261023.jpg      4.5 MB  [ Download ] | | +---------------------+ |
| | [✓] 🎥 VID_20261016.mp4    112.4 MB  [ Download ] | | Staging:              | |
| | [ ] 📄 Document.pdf          2.8 MB  [ Download ] | | 📄 Notes.pdf  (2.1 MB)  | |
| +-----------------------------------------------------+ | [ Send to Phone ]     | |
| [ ⬇️ Download Selected (8) - 1.2 GB                   ] | ----------------------- |
|                                                         | 📡 Transfer Status      |
|                                                         | 🟢 IMG_20261023.jpg 100%|
+---------------------------------------------------------+-------------------------+
```

---

## 5. Two-Way Transfer Workflows

### Direction A: Android → Browser (Download)
1. User selects files on Android via `FileBrowserScreen`.
2. `FileBrowserViewModel` updates `TransferService.updateSharedFiles()`.
3. Server updates its shared file list in memory.
4. Receiver opens `http://<IP>:8080`.
5. Web dashboard polls `GET /api/files` and displays the list with previews.
6. User clicks **Download** on a single file or **Download Selected** for multiple files.
7. Server streams bytes via `openInputStream()` or generates a ZIP archive on the fly (`/api/download-batch`).

### Direction B: Browser → Android (Upload)
1. Receiver selects files via Drag & Drop or file picker in web dashboard.
2. Staged files are listed with size and remove controls.
3. User clicks **Send to Phone**.
4. Browser issues `POST /api/upload` via `XMLHttpRequest` with progress events.
5. `WebShareServer` parses multipart form body, sanitizes filename, and writes content to `Environment.DIRECTORY_DOWNLOADS/CatchIt` via `StorageEngine`.
6. Progress events update `activeTransfers` StateFlow in Android UI in real-time.
7. Transfer record is committed to Room DB (`TransferHistoryDao`).

---

## 6. How to Build & Run

### Requirements
- Android Studio Ladybug or newer
- JDK 17
- Android SDK 35 / 36

### Build Commands
```bash
# Clone the repository
git clone https://github.com/mr-10/Catchit.git
cd Catchit

# Build Debug APK
./gradlew assembleDebug

# Run Unit Tests
./gradlew test
```

### Binary Output Location
The compiled debug APK is output to:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 7. License & Developer Info

- **Developer**: mr-10
- **GitHub**: [https://github.com/mr-10](https://github.com/mr-10)
- **Repository**: [https://github.com/mr-10/Catchit](https://github.com/mr-10/Catchit)
- **Releases**: [https://github.com/mr-10/Catchit/releases](https://github.com/mr-10/Catchit/releases)
