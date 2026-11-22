# Project Plan

Revamp CatchIt with a focus on automated Hotspot/Wi-Fi pairing via QR codes, a new 4-button home screen (Send, Receive, Web Sharing, Web Receiving), and a highly visual live transfer interface with speed monitoring and thumbnails. Establish a robust permission onboarding system at startup.

## Project Brief

# Project Brief: CatchIt

CatchIt is a high-speed, offline, LAN-only file-sharing application designed for seamless transfers between Android devices and cross-platform web clients. It focuses on a streamlined "Send and Receive" experience using QR-based automated network pairing to eliminate manual Wi-Fi setup.


## Features

- **QR-Powered Automated Pairing**: Instant connection establishment via QR codes that automatically configure and connect to a local hotspot for zero-config file sharing.
- **Unified Send/Receive Flows**: Dedicated interfaces for selecting multiple file types (Images, Videos, Music, Docs, Apps) and monitoring transfers with live speed graphs, progress bars, and thumbnails.

- **Bi-directional Web Sharing**: Specialized modules for "Web Sharing" and "Web Receiving," allowing non-Android devices to interact with the local server via a modern web interface.
- **Smart Storage & Permissions**: A centralized onboarding system that handles all required permissions at startup and automatically organizes received files into a dedicated 'CatchIt' storage folder.

## High-Level Technical Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3 (Dynamic Color & Edge-to-Edge)
- **Navigation**: Jetpack Navigation 3 (State-driven)
- **Adaptive Layout**: Compose Material Adaptive library (supporting various screen sizes and foldables)
- **Concurrency**: Kotlin Coroutines & Flow for non-blocking I/O and server management
- **Networking**: NanoHTTPD for the embedded server; CameraX for QR scanning and automated Hotspot/Wi-Fi management
- **Architecture**: Modern Android Architecture (MVVM/MVI) with a focus on state-driven UI logic

## Implementation Steps
**Total Duration:** 55m 56s

### Task_1_Core_Foundation_Data: Implement the core data layer including Room database for transfer history, file data models, and a MediaStore utility to scan and categorize local files (Images, Videos, Music, etc.).
- **Status:** COMPLETED
- **Updates:** Successfully implemented the core data layer.
- **Acceptance Criteria:**
  - Room database and entities defined
  - MediaStore utility returns categorized files
  - Project builds successfully

### Task_2_Server_Networking: Implement the NanoHTTPD server for file hosting, a Foreground Service for background server persistence, and the QR code generation logic based on the device's local IP address.
- **Status:** COMPLETED
- **Updates:** Implemented NanoHTTPD server, Foreground Service, and QR code logic.
- **Acceptance Criteria:**
  - Server starts and stops via Foreground Service
  - Device IP is correctly retrieved
  - QR code generated successfully
- **Duration:** 14m 23s

### Task_3_UI_And_Navigation: Build the main UI using Jetpack Compose and Navigation 3. Implement the Home screen with server status/QR, the File Browser screen with categories, and the Transfer History screen.
- **Status:** COMPLETED
- **Updates:** Built the main UI using Jetpack Compose and Navigation 3.
- **Acceptance Criteria:**
  - Navigation between Home, Browser, and History works
  - File categories display correct content
  - UI follows Material 3 guidelines
- **Duration:** 10m 3s

### Task_4_Web_Interface_Transfer: Integrate the web interface assets (HTML/JS) into the server and implement bidirectional file streaming (upload and download) between the Android app and the web client.
- **Status:** COMPLETED
- **Updates:** Integrated the web interface assets and implemented bidirectional file streaming.
- **Acceptance Criteria:**
  - Web UI accessible via browser on the same network
  - Files can be uploaded from browser to Android
  - Files can be downloaded from Android to browser
- **Duration:** 3m 44s

### Task_5_Onboarding_And_Home_Revamp: Implement a robust permission onboarding system at startup and revamp the home screen with a new 4-button layout (Send, Receive, Web Sharing, Web Receiving) utilizing Jetpack Navigation 3 state-driven architecture.
- **Status:** COMPLETED
- **Updates:** Successfully implemented the onboarding flow and revamped the home screen with 4 buttons.
- **Acceptance Criteria:**
  - Permission onboarding handles all required permissions at startup
  - New 4-button home screen is functional and follows Material 3
  - Full Edge-to-Edge display implemented
- **Duration:** 20m 25s

### Task_6_Automated_Pairing_And_Live_Dashboard: Implement CameraX-based QR scanning for automated network pairing (Hotspot/Wi-Fi) and develop the live transfer interface with speed monitoring, progress bars, and thumbnails.
- **Status:** COMPLETED
- **Updates:** Successfully implemented automated network pairing and the live dashboard.
- Integrated CameraX for QR code scanning.
- Implemented WifiPairingManager using WifiNetworkSpecifier for zero-config connection.
- Developed a Canvas-based real-time speed graph in TransferSessionScreen.
- Added file thumbnails using Coil.
- Verified non-blocking file transfers and UI responsiveness.
- Updated onboarding to handle Camera and Location permissions.
- **Acceptance Criteria:**
  - QR scanning automatically establishes Hotspot/Wi-Fi connection
  - Live transfer screen displays speed graphs and thumbnails
  - Transfers are reliable and non-blocking
- **Duration:** 7m 21s

### Task_7_Storage_Final_Verify: Configure automatic received file organization into a dedicated 'CatchIt' storage folder and perform a final Run and Verify to ensure app stability and UX alignment.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - Files automatically saved to 'CatchIt' folder
  - Adaptive app icon and Material 3 Dynamic Color implemented
  - App does not crash and all existing tests pass
  - Build pass and stability confirmed
- **StartTime:** 2026-06-03 02:46:32 BDT

