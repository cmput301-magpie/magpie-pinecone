# Magpie Pinecone

CMPUT 301 – Fall 2026 | University of Alberta

## Description

Magpie Pinecone is an Android campsite management application that uses a lottery system to allocate campsite reservations. Entrants can discover campsites, join lottery waitlists, manage reservations and receive notifications. Owners can manage campsites, lotteries and reservations, while administrators oversee users and application content.


## Team Members

- [destroyer8898](https://github.com/destroyer8898)
- [Hoddeas](https://github.com/Hoddeas)
- [JotsaroopSinghh](https://github.com/JotsaroopSinghh)
- [RaphaellHo](https://github.com/RaphaellHo)
- [dxia2p](https://github.com/dxia2p)
- [Rakshit-or-shadow](https://github.com/Rakshit-or-shadow)

## Map Setup

The app uses Google Maps. To run it with working maps on your system:

1. Get the Maps API key from Rakshit (shared privately, never posted on GitHub).
2. Open `local.properties` in the project root folder and add this line at the bottom (no quotes):
   ```properties
   MAPS_API_KEY=your_key_here
   ```
   `local.properties` is in `.gitignore`, so the key is never pushed.
3. Get your debug SHA-1 by running this in the Android Studio terminal:
   ```
   ./gradlew signingReport
   ```
   Copy the `SHA1` line under `Variant: debug` and send it to Rakshit so it can be added to the key.
4. Sync Gradle (File → Sync Project with Gradle Files), then run the app. Key changes can take up to 5 minutes to apply.

Do not paste the real key into `AndroidManifest.xml`. It must stay as `${MAPS_API_KEY}`.

## AI Acknowledgement

AI tools were used throughout the development of this project to assist with resolving errors, generating data, refactoring code, implementation, testing and documentation.

### Anysphere – Cursor

- Updating booked and available campsite dates.
- Implementing lottery invitations and acceptance/rejection functionality.
- Adding campsite selection and browsing functionality.
- Simplifying lottery registration and booking date selection.

### Anthropic – Claude

- Generating available campsite dates using Java Date and Calendar.

### Google – Antigravity

- Addressing lottery drawing race conditions using Firestore transactions.
- Implementing and refactoring administrative image management.
- Generating helper functions, data classes, UI components and previews.
- Generating unit tests for administrative image management.

### OpenAI – ChatGPT and Codex

- Assisting with notification functionality and campsite 
- Updating tests to match current screen implementations.
- Reviewing the UML diagram for consistency with the code 
- Assisting with the preparation of github README.

## Citations

Library used to create CSV files:
https://github.com/jsoizo/kotlin-csv

Google Maps for Jetpack Compose (map screens):
https://github.com/googlemaps/android-maps-compose

Google Play services Location (finding the device's location):
https://developers.google.com/android/reference/com/google/android/gms/location/FusedLocationProviderClient