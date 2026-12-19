# SpendWise

**SpendWise** is a smart personal expense-tracking Android application designed to help users understand their spending, manage budgets, work toward savings goals, and get assistance from an AI-powered financial assistant.

> Repository: https://github.com/alansathya08/Spendwise

## Features

- **Expense tracking** — keep track of personal expenditure.
- **Budget management** — organise spending around budgets.
- **Savings goals** — set and monitor savings goals.
- **Spending analytics** — understand spending patterns through analytics.
- **AI financial assistant** — get AI-powered assistance for financial questions.
- **Firebase integration** — uses Firebase services, including Authentication, Cloud Firestore and Firebase AI.

*Feature descriptions are based on the project's repository metadata and dependencies. Exact screens and workflows may vary by implementation.*

## Tech Stack

| Area | Technology |
|---|---|
| Platform | Android |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Local preferences | DataStore |
| Backend services | Firebase |
| Authentication | Firebase Authentication |
| Database | Cloud Firestore |
| AI integration | Firebase AI Logic (Gemini) |
| Image loading | Coil |
| Asynchronous work | Kotlin Coroutines |
| Build system | Gradle (Kotlin DSL) |

## Project Structure

```text
Spendwise/
├── app/                    # Android application source
├── gradle/                 # Gradle wrapper and version catalog
├── .env.example            # Environment configuration example
├── build.gradle.kts        # Root Gradle build configuration
├── settings.gradle.kts     # Gradle project settings
├── firebase.json           # Firebase configuration
├── firestore.rules         # Cloud Firestore security rules
├── firestore.test.js       # Firestore rules tests
└── README.md
```

## Requirements

- Android Studio with a compatible Android SDK
- JDK 11 or a compatible JDK supported by your Android Gradle Plugin
- Git
- A Firebase project configured for the application

The app module currently declares `minSdk = 24`. Use the Gradle wrapper included in the repository to build the project.

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/alansathya08/Spendwise.git
cd Spendwise
```

### 2. Open in Android Studio

1. Launch Android Studio.
2. Select **Open** and choose the cloned `Spendwise` folder.
3. Allow Gradle to sync and download the required dependencies.

### 3. Configure Firebase

1. Create or select a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app using the application ID configured in `app/build.gradle.kts`:
   `com.aistudio.spendwise.qrxmkp`
3. Download the Firebase `google-services.json` file.
4. Place it in the `app/` directory.
5. Enable and configure the Firebase products used by the app, such as Authentication, Cloud Firestore and Firebase AI Logic.
6. Review `firestore.rules` and deploy appropriate rules to your Firebase project.

**Important:** Never commit private credentials, service-account keys, signing keys, or debug tokens. Keep local secrets out of version control.

### 4. Configure environment values

The repository includes `.env.example`. It documents the Firebase AI Logic setup and indicates that a client-side Gemini API key is not required for that integration.

If your local build requires additional environment values, configure them locally without committing secrets.

### 5. Run the application

1. Connect an Android device with USB debugging enabled, or start an Android emulator.
2. Select the app configuration in Android Studio.
3. Click **Run**.

You can also build a debug APK from the project root:

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The APK is normally generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Firebase Security

- Review the Firestore rules before deploying.
- Apply least-privilege access to user data.
- Do not use open/test-mode database rules in production.
- Configure Firebase App Check as appropriate for your release environment.
- Keep signing credentials and private configuration outside the repository.

## Testing

Run the available Gradle tests from the project root:

```bash
./gradlew test
```

The repository also includes `firestore.test.js`; follow the test setup required by that file when running Firestore rules tests.

## Contributing

Contributions and suggestions are welcome.

1. Fork the repository.
2. Create a feature branch:

   ```bash
   git checkout -b feature/your-feature
   ```

3. Commit your changes:

   ```bash
   git commit -m "Add: your feature"
   ```

4. Push the branch and open a Pull Request.

## Roadmap

Potential areas for future development:

- Exportable expense reports
- More detailed category-wise insights
- Recurring expense support
- Budget alerts and reminders
- Additional accessibility and usability improvements

## Disclaimer

SpendWise is a personal expense-management application. Its AI assistant is intended to provide general informational support and should not be treated as professional financial, tax, or investment advice.

## Author

**Alan Sathya A**

GitHub: [@alansathya08](https://github.com/alansathya08)

---

If you find this project useful, consider giving the repository a ⭐ on GitHub.

