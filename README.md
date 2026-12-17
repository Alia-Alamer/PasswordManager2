# PasswordManager2

A2 – Android Password Manager

This project is an Android password manager built with Kotlin and Jetpack Compose. It was developed to explore platform-specific security concepts on Android, especially how credential protection differs from iOS Keychain-based approaches.

The app stores password entries with AES-256-GCM encryption using a key held in the Android Keystore. The Keystore key requires strong biometric authentication for every cryptographic operation, both for encrypting new entries and decrypting existing ones. Metadata such as title and username are stored in plain text so the list can be viewed without unlocking each entry.

Key development topics covered:

- Jetpack Compose UI with MVVM and `StateFlow`/`collectAsStateWithLifecycle`
- BiometricPrompt with `CryptoObject` for authenticated encryption and decryption
- Android Keystore with `KeyProperties.KEY_ALGORITHM_AES`, GCM mode, 256-bit key size, `setUserAuthenticationRequired(true)`, `AUTH_BIOMETRIC_STRONG`, and `setInvalidatedByBiometricEnrollment(true)`
- Per-entry IV storage alongside ciphertext in SharedPreferences
- Error handling for missing biometrics, cancellation, lockout, and `KeyPermanentlyInvalidatedException`
- Keystore calls off the main thread via `Dispatchers.Default`
- Release APK with R8 code shrinking and local signing configuration


