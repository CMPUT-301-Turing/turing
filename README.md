# Turing — Campsite Reservation System

**CMPUT 301 | University of Alberta | Fall 2026**



## Project Structure

```text
turing/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/turing/campsite/
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── TuringCampsiteApp.kt
│   │   │   │   ├── navigation/
│   │   │   │   │   ├── Routes.kt
│   │   │   │   │   ├── AppScaffold.kt
│   │   │   │   │   ├── EntrantNavigation.kt
│   │   │   │   └── ui/
│   │   │   │       ├── components/
│   │   │   │       ├── screens/
│   │   │   │       │   ├── entrant/
│   │   │   │       │   │   ├── EntrantHomeScreen.kt
│   │   │   │       │   │   ├── EntrantProfileScreen.kt
│   │   │   │       │   │   └── ...
│   │   │   │       │   ├── owner/
│   │   │   │       │   ├── admin/
│   │   │   │       │   └── shared/
│   │   │   │       └── theme/
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml
│   │   ├── test/
│   │   └── androidTest/
│   └── build.gradle.kts
├── doc/
│   ├── core-classes-crc-draft.md
│   ├── part_2/
│   │   └── crc_cards.md
│   └── team.txt
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

*Simplified structure showing the main files and directories.*

### Application Organization

- **MainActivity.kt:** Android application entry point.
- **TuringCampsiteApp.kt:** Initializes the shared navigation controller and registers navigation graphs.
- **navigation/:** Defines routes, role-specific navigation, and shared application scaffolding.
- **ui/screens/:** Contains individual screens organized by entrant, owner, admin, and shared functionality.
- **ui/components/:** Contains reusable UI elements, including navigation bars and campsite, reservation, lottery, and notification cards.
- **ui/theme/:** Contains application styling and theme definitions.
- **doc/:** Contains project documentation and design materials.
```


Open the project in **Android Studio**, sync Gradle, and run

## Documentation

- [CRC Cards](doc/part_2/crc_cards.md)
- [CRC Draft](doc/core-classes-crc-draft.md)
- [Team Information](doc/team.txt)


## Resources

- [CRC Cards](doc/part_2/crc_cards.md)
- [CRC Draft](doc/core-classes-crc-draft.md)
- [Team Information](doc/team.txt)
---

**Team Turing** — CMPUT 301, University of Alberta



## AI Use Disclosure

Throughout the development of this project, team members used AI tools, including Claude (Anthropic) and ChatGPT (OpenAI), to assist with software development, testing, debugging, and documentation.

AI assistance was used for the following purposes:

- Generating and modifying portions of application code and automated tests.
- Reviewing code for bugs, inconsistencies, and potential improvements.
- Debugging application behaviour, Firebase interactions, build failures, and CI tests.
- Assisting with feature integration, refactoring, and merge conflict resolution.
- Explaining Android, Jetpack Compose, Kotlin, and Firebase concepts.
- Preparing and organizing project documentation.

### Extent of AI Usage

AI assistance was used extensively throughout the development process, although the extent and nature of its use varied between team members and features. In some cases, AI was used primarily for troubleshooting, while in others it contributed directly to implementation and test generation.

Because AI assistance was integrated iteratively into the development process, an accurate percentage of AI-generated code cannot be reliably determined.

Team members contributed to requirements analysis, architectural decisions, implementation, integration, code review, and testing. Individual AI assistance disclosures are included in most relevant source files to document the tools used, dates, and scope of assistance.

The team takes responsibility for the correctness, functionality, and quality of all submitted work, including code and documentation produced with AI assistance.
