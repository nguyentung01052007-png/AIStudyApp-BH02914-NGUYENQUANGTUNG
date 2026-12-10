# AI Study Mentor 🚀

> **Unit 22: Application Development — BrightPath Learning**  
> An Android app providing instant, personalized AI tutoring and step-by-step problem explanations for students.

---

##  IMPORTANT WARNINGS & PREREQUISITES BEFORE RUNNING

> [!IMPORTANT]
> **1. Open the Correct Project Directory**  
> Always open the root folder (`AIStudyApp/`) directly in Android Studio. Opening nested folders will cause Gradle project directory mismatch errors.

> [!IMPORTANT]
> **2. First-Time Gradle Sync & JDK Requirement**  
> * **JDK Version**: Requires **JDK 17** or **JDK 21** configured in Android Studio (*Settings -> Build, Execution, Deployment -> Build Tools -> Gradle -> Gradle JDK*).
> * **Gradle Version**: Uses Gradle `9.6.0` via the included wrapper (`gradlew`). An active internet connection is required during the initial sync to download required Gradle distributions.

> [!NOTE]
> **3. Google Gemini Cloud AI Key (Optional for Cloud Vision)**  
> * **Offline Out of the Box**: The app includes an **Embedded Offline Engine** (`AIStudyEngine`) and on-device OCR (`ML Kit`), so it works 100% offline out of the box without needing an API key or internet.
> * **Cloud Vision AI**: To enable advanced **Gemini Cloud Vision AI** (for reading complex handwriting or visual diagrams directly):
>   1. Get a free API key at **[Google AI Studio](https://aistudio.google.com/app/apikey)** (Key starting with `AIzaSy...`).
>   2. Open the app, go to **Profile**, paste the key under **Google Gemini API Key**, and tap **Save Settings**.

---

## 🛠️ Tech Stack & Architecture

* **Language**: 100% **Kotlin**
* **Target Android Version**: Android 15 (SDK 35/36) | **Min SDK**: Android 8.0 (API 26)
* **Architecture**: Model-View-ViewModel (MVVM) + Repository Pattern
* **Local Persistence**: SQLite Database (`aistudy_mentor.db`) with salted PBKDF2 password security
* **Cloud Sync**: Firebase Realtime Database (Hybrid offline-first sync engine)
* **Computer Vision & OCR**: Google ML Kit Text Recognition + Custom Interactive Crop Tool
* **AI Services**: Hybrid Engine — Google Gemini 1.5/4-Hydrogen Cloud API + Local Math/Science Algorithm Solver Engine

---

## 🚀 How to Run the App in Android Studio

### Step 1: Clone the Repository
```bash
git clone https://github.com/nguyentung01052007-png/AIStudyApp-BH02914-NGUYENQUANGTUNG.git
```

### Step 2: Open in Android Studio
1. Launch **Android Studio** (Ladybug / Jellyfish / 2024.1+ recommended).
2. Select **Open** and choose the `AIStudyApp` root folder.
3. Wait for Android Studio to complete the **Gradle Sync** process.

### Step 3: Run on Emulator or Physical Device
1. Select an Virtual Device (Emulator with API 26+) or connect a physical Android device via USB debugging.
2. Click the **Run 'app'** button (`Shift + F10` or ▶️) in the toolbar.

---

## 📱 Features Overview

* **🔐 User Authentication**: Secure registration and login with live password strength validation.
* **🎯 Academic Profile Setup**: Personalize education level (*Middle School*, *High School*, *College*) and preferred explanation style (*Step-by-step*, *Concise*, *Detailed*).
* **📷 Photo Crop & Scan**: Snaps or picks homework photos, launches an interactive cropping editor (`CropImageView`), and runs ML Kit OCR.
* **💡 AI Tutor Solutions**: Generates step-by-step reasoning, final answers, confidence scores, and interactive learning chips (*Simpler Explanation*, *Alternative Method*, *Key Concepts*, *Common Mistakes*, *Follow-up Practice*).
* **📚 Personal Library**: Searchable history notebook with subject filters and bookmarking.
* **🏆 AI Practice Quizzes**: Multiple-choice quizzes with instant feedback and XP progress tracking.
* **⚙️ Profile & Settings**: Custom Gemini API key and Firebase Cloud configuration, unlockable achievement badges, and study leaderboard.

---

## 📂 Project Directory Structure

```
AIStudyApp/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/aistudyapp/
│   │   │   ├── MainActivity.kt               # Login & Auth Entry Point
│   │   │   ├── RegisterActivity.kt           # Account Registration
│   │   │   ├── OnboardingActivity.kt         # Study Profile Preferences
│   │   │   ├── DashboardActivity.kt          # Main Navigation Hub
│   │   │   ├── CropImageActivity.kt          # Interactive Photo Cropper
│   │   │   ├── QuizActivity.kt               # AI Practice Quiz Runner
│   │   │   ├── data/
│   │   │   │   ├── local/                    # SQLite Helper & Session Manager
│   │   │   │   ├── model/                    # Data Classes (User, Question, Quiz)
│   │   │   │   └── repository/               # StudyRepository Data Coordinator
│   │   │   ├── service/                      # Gemini AI, Local Engine, OCR, Image Utils
│   │   │   └── ui/
│   │   │       ├── crop/                     # Custom CropImageView Canvas
│   │   │       └── dashboard/                # Home, Ask, Library, Practice, Profile Fragments
│   │   └── res/                             # Layout XMLs, Color Tokens, Drawables, Menus
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 📝 License & Project Info
Developed for **Unit 22: Application Development** brief for *BrightPath Learning* (*AI Study Mentor Project*).
