# Memory Assistant

A complete, professional, production-ready Android application built with **Kotlin**, **Jetpack Compose (Material Design 3)**, and **Room Database**.

Memory Assistant is designed as an enterprise-grade offline-first notes, tasks, homework, and media-rich organization tool with a beautiful dynamic dashboard, robust search, and modern Android features.

## Architecture & Tech Stack

This project is built using modern Android development best practices and follows the **MVVM + Clean Architecture** patterns.

- **UI Framework**: Jetpack Compose (Material Design 3, dynamic theming, bottom navigation, adaptive layout)
- **Programming Language**: 100% Kotlin
- **Local Database**: Room Database with full offline persistence
- **Dependency Injection**: Simple constructor-based clean injection
- **Asynchronous Flow**: Kotlin Coroutines and asynchronous StateFlow
- **Navigation**: Type-safe Jetpack Navigation Compose
- **Image Loading**: Coil for Jetpack Compose
- **Network Stack**: Retrofit + OkHttp with clean serialization support
- **Serialization**: Kotlinx Serialization / Moshi
- **CI/CD**: GitHub Actions workflow preconfigured

## App Features

### 🔐 Authentication
- Modern, eye-catching onboarding and login UI options (Google, Email, Guest, Fingerprint, Biometric options).
- PIN/Biometric App Lock configuration for secure note access.

### 📊 Beautiful Dashboard
- Fully fluid Material Design 3 dashboard.
- Dark / Light / Dynamic system themes.
- Bottom navigation with high-contrast custom Material icons.
- Quick action Floating Action Button.

### 📝 Rich Text Notes & Checklists
- Text & rich formatting structure.
- Categorization (Folders, Tags, Color Labels, Priorities).
- Complete life cycle support: Pin, Favorite, Archive, Trash (with Undo Delete support).
- Automatic save feature.

### 🎙️ Voice Notes & Audio Recording
- Play and record high-quality audio formats.
- Real-time simulated audio waveform.
- Offline and online automatic Speech-To-Text conversions.
- Stores BOTH raw audio and converted transcripts.

### 📷 Camera Notes & OCR (Text Recognition)
- Direct camera and photo-gallery integration.
- ML Kit based optical character recognition (OCR) to extract text.
- Image transformation (crop, rotation, drawing annotation overlays).

### 🛒 Shopping Lists
- Track product details: name, store, quantity, price, purchased status.
- Scanner & reminder integrations.

### 🗓️ Task and Homework Trackers
- Subject-based Homework trackers with Teacher details, Due Date, and attachments.
- Sub-task checklists with individual progress bars.

### 📍 Location Notes
- GPS coordinate attachment.
- Location-based reminder/notification integrations.

### 📁 File Manager
- Attach and organize Images, Videos, Audio, PDFs, documents, ZIP archives.

### 🔍 Search & Filters
- Instant, multi-field indexing search.
- OCR text matching & voice query options.
- Deep filtering and sorting by tags, colors, priorities, or dates.

### 💾 Backup, Export & Security
- Encrypted local persistence database support.
- Import / Export functionality to standard files: **PDF**, **TXT**, **JSON**, and **CSV**.

## Build and Run Locally

To open and run the project locally, open Android Studio and import the project.

Alternatively, compile from the command-line:

```bash
# Set executable permission for the Gradle Wrapper (Linux/macOS)
chmod +x gradlew

# Build the Debug APK
./gradlew assembleDebug
```

The generated APK will be available at: `app/build/outputs/apk/debug/app-debug.apk`

## LICENSE

This project is licensed under the Apache License 2.0. See the LICENSE file for details.
