# LiveFix – Smart City Civic Issue Reporting Platform

LiveFix is an Android-based smart city application designed to simplify civic issue reporting and resolution. It connects citizens, municipal workers, and administrators through a centralized platform with location-based reporting and real-time status updates.

## Key Features

- **Citizen Portal:** Report civic issues with descriptions, photographs, and location details.
- **Worker Portal:** View assigned complaints and update resolution progress.
- **Admin Portal:** Manage complaints, assign workers, and monitor issue resolution.
- **Geo-Tagged Reporting:** Capture issue locations using device location services.
- **Real-Time Updates:** Track complaint progress and receive status updates.
- **Authentication:** Role-based access for citizens, workers, and administrators.
- **Issue Management:** Maintain complaint records and resolution history.

## Technology Stack

| Component | Technology |
|---|---|
| Android Development | Kotlin |
| UI Framework | Jetpack Compose |
| Design | Material 3 |
| Networking | Retrofit, OkHttp |
| Backend | Python, FastAPI |
| Database | SQLite, SQLAlchemy |
| Authentication | JWT |
| Real-Time Communication | WebSockets |
| Location Services | Google Play Services Location |
| Maps | OpenStreetMap (OSMdroid) |
| Admin Dashboard | React, Vite (optional) |

## Application Architecture

```text
          LiveFix Android App
                   |
          Kotlin + Jetpack Compose
                   |
             Retrofit / OkHttp
                   |
             FastAPI Backend
                   |
       -------------------------
       |           |           |
    Database   Authentication  WebSockets
       |           |           |
       -------------------------
                   |
        Admin Management Portal
```

## User Roles

1. **Citizen:** Submit and track civic complaints.
2. **Worker:** Handle assigned complaints and update progress.
3. **Administrator:** Manage users, complaints, and worker assignments.

## Project Structure

```text
LiveFix/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   │   └── com/livefix/app/
│       │   │       ├── data/
│       │   │       ├── model/
│       │   │       ├── network/
│       │   │       └── ui/
│       │   └── AndroidManifest.xml
│       └── androidTest/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Getting Started

1. Clone the repository:

```bash
git clone https://github.com/AnkitKumarJha08/LiveFix-Android.git
```

2. Open the project in Android Studio.
3. Allow Gradle to synchronize dependencies.
4. Configure required API endpoints and location service credentials.
5. Run the application using an Android emulator or physical device.

## Project Objective

The primary objective of LiveFix is to improve communication between citizens and municipal authorities, increase transparency in civic complaint management, and support faster resolution of local infrastructure issues.

## Developer

**Ankit Kumar Jha**

- GitHub: https://github.com/AnkitKumarJha08
- LinkedIn: https://www.linkedin.com/in/ankit-kumar-jha-80916a245

---

*LiveFix – Building smarter cities through technology.*
