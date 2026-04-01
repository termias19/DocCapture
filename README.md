# DocCapture — Photo-to-Document Engine for Pixel 4a

**What it does:** Toggle a Quick Settings tile, take photos with your normal camera,
toggle off, and your photos get OCR'd and packaged into a single PDF/DOCX/PPTX —
all on-device, free, no API calls.

---

## STEP-BY-STEP SETUP GUIDE

### Prerequisites
- Android Studio installed (https://developer.android.com/studio)
- Pixel 4a with USB debugging enabled
- USB cable to connect phone to computer

### Step 1: Enable USB Debugging on your Pixel 4a
1. Go to Settings > About Phone
2. Tap Build Number 7 times (enables Developer Options)
3. Go back to Settings > System > Developer Options
4. Turn on USB Debugging

### Step 2: Create the project in Android Studio
1. Open Android Studio
2. Click File > New > New Project
3. Choose "Empty Views Activity"
4. Set:
   - Name: DocCapture
   - Package name: com.doccapture
   - Language: Kotlin
   - Minimum SDK: API 30 (Android 11)
5. Click Finish and let it sync
6. Now REPLACE/ADD these files from the zip into your project:
   - Replace app/build.gradle
   - Replace app/src/main/AndroidManifest.xml
   - Replace settings.gradle and gradle.properties at root
   - Copy ALL Kotlin files from app/src/main/java/com/doccapture/ (keep folder structure)
   - Copy ALL XML files from app/src/main/res/ (drawable, layout, values, xml folders)
   - Copy app/proguard-rules.pro
7. Click File > Sync Project with Gradle Files
8. If missing launcher icons: right-click res > New > Image Asset > generate defaults

### Step 3: Build and install
1. Connect Pixel 4a via USB
2. Select your phone in the device dropdown at top
3. Click the green Run button
4. First build takes 2-5 minutes
5. App installs and opens on your phone

### Step 4: Add the Quick Settings Tile
1. On your phone, swipe down twice to expand Quick Settings
2. Tap the pencil/edit icon at the bottom
3. Find "Doc Capture" and drag it into your active tiles
4. Done — it lives next to WiFi, Bluetooth, etc.

### Step 5: Grant permissions
1. Open DocCapture app
2. Grant all permissions (media access + notifications)
3. Choose your output format (PDF, DOCX, or PPTX)

---

## HOW TO USE

1. Swipe down from top of screen
2. Tap "Doc Capture" — notification says "Doc Capture is ON"
3. Take photos with your normal camera
4. Tap "Doc Capture" again to stop
5. Phone processes in background (screen can be off)
6. Notification: "Document saved — 15 pages > DocCapture_2026-03-31.pdf"
7. Tap notification to open the document

Auto-off after 30 minutes if you forget.

---

## PROJECT FILES (21 total)

  DocCaptureTileService.kt    — Quick Settings tile toggle
  CaptureSessionService.kt    — Foreground service + 30-min auto-off
  PhotoContentObserver.kt     — Watches camera folder, copies new photos
  CaptureSessionManager.kt    — Session folder management
  OcrProcessingWorker.kt      — Background OCR + document creation
  OcrEngine.kt                — Google ML Kit OCR (on-device, free)
  DocumentBuilder.kt          — Creates PDF/DOCX/PPTX with photo + text
  MainActivity.kt             — Settings screen (format picker)
  HistoryActivity.kt          — Document list (tap to open)

---

## TROUBLESHOOTING

  "Cannot resolve symbol R"
  > Build > Clean Project, then Build > Rebuild Project

  Gradle sync fails
  > Need internet for first sync. Update Android Studio if needed.

  App crashes on first photo
  > Check Settings > Apps > DocCapture > Permissions — grant all.

  Tile not in Quick Settings
  > Install app first, then edit Quick Settings panel.

  APK is large (~30MB)
  > Apache POI is heavy. Remove DOCX/PPTX from DocumentBuilder
  > and POI from build.gradle to shrink to ~10MB (PDF only).

---

## COST: $0 everything. On-device OCR, no API calls, no subscriptions.
