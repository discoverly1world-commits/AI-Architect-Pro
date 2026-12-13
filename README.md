# AI ARCHITECT PRO — initial development snapshot
Not a complete implementation of the master specification. Android source is uncompiled and untested; no APK is included.

## Android
Install Android Studio, JDK 17, Android SDK 35 and Gradle 8.9. Open this directory as a Gradle project, sync, then run on an emulator or device. Alternatively use installed Gradle: `gradle :app:assembleDebug`. No Gradle wrapper is bundled.

Implemented source: Compose dashboard, local JSON project creation/open/save, bounded local image/PDF import, manually entered rectangular dimensions, area and user-priced floor estimate, 2D and axonometric wireframe drawing. Import does not analyze or preview the source. UI is English only. JSON storage is a temporary alternative to Room.

## Backend
`cd backend`, create a Python virtual environment, `pip install -r requirements.txt`, then `uvicorn main:app --host 127.0.0.1 --port 8000`. API docs at http://127.0.0.1:8000/docs. Run `python -m pytest -q`. Backend is standalone, not connected to Android yet. Geometry endpoint returns an envelope mesh in meters, not an architectural reconstruction.

## Roadmap / missing functionality
1. Compile and test Android; Room, source preview, secure opt-in AI provider integration, manual scale calibration, detection and confidence review.
2. Editable walls/openings/rooms and synchronized 2D/3D model.
3. Versioned design alternatives, furniture and interior editing.
4. Real 3D engine, PBR materials, walkthrough, lighting and rendering.
5. Landscape, engineering review workflows, verified Moroccan regulatory sources, BIM and export, cost schedules.
No engineering or regulatory approval is implied. No AI provider, cloud database, or release signing configured. Do not deploy the backend publicly without authentication and HTTPS.
