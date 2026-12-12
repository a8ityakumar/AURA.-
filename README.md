<div align="center">

# OpenCampus

### One campus. Many voices. One place to share.

A student-focused social sharing platform built with **Flutter** and **Supabase**.

[Features](#-features) · [Tech Stack](#-tech-stack) · [Getting Started](#-getting-started) · [Project Structure](#-project-structure) · [Contributing](#-contributing) · [License](#-license)

</div>

---

## 📖 About the Project

**OpenCampus** is a cross-platform application designed to make sharing and discovering campus content easier.

It brings posts, files, and student interaction into one place. Users can browse a feed, publish updates, share resources, interact with posts, and manage their profiles.

The application is built with Flutter and uses Supabase for authentication, database services, file storage, and realtime updates.

> OpenCampus is an independently developed project. Features and implementation details may evolve as development continues.

## ✨ Features

### 👤 Accounts & Profiles
- Email and password authentication.
- Google sign-in support when the provider and platform credentials are configured.
- Guest browsing.
- User profiles with editable details, usernames, campus information, bios, and avatars.

### 📝 Posts & Sharing
- Create text-based posts.
- Attach supported media and documents to posts.
- Share images, videos, PDFs, audio, and other files supported by the app.
- Browse posts in a central feed.

### 💬 Community Interaction
- Like posts.
- Comment on posts.
- Bookmark posts to revisit later.
- Manage your own posts and comments where permitted.

### 🔎 Feed & Experience
- Filter or explore content by available media types and authors.
- Realtime feed updates through Supabase Realtime.
- Light and dark themes that follow the system appearance.

## 🧰 Tech Stack

| Technology | Purpose |
| --- | --- |
| [Flutter](https://flutter.dev/) | Cross-platform application framework |
| [Dart](https://dart.dev/) | Application programming language |
| [Supabase](https://supabase.com/) | Backend platform |
| Supabase Auth | User authentication |
| PostgreSQL | Relational database |
| Supabase Storage | User-uploaded files and media |
| Supabase Realtime | Live data updates |
| GitHub Actions | Automated build workflow |

## 🖼️ Screenshots

Add current application screenshots here to help visitors understand the interface.

```text
assets/
└── screenshots/
    ├── home.png
    ├── feed.png
    └── profile.png
```

Once screenshots are available in the repository, you can display them like this:

```md
<p align="center">
  <img src="assets/screenshots/home.png" width="250" alt="OpenCampus home screen">
  <img src="assets/screenshots/feed.png" width="250" alt="OpenCampus feed">
  <img src="assets/screenshots/profile.png" width="250" alt="OpenCampus profile">
</p>
```

## 🚀 Getting Started

Follow these steps to set up the project locally.

### Prerequisites

Make sure you have the following installed:

- [Flutter SDK](https://docs.flutter.dev/get-started/install) — stable channel recommended.
- Dart SDK compatible with the version required by the project.
- Android Studio and Android SDK for Android development.
- Xcode for iOS development on macOS.
- A Supabase project with the required database schema, storage bucket, authentication providers, and security policies.

### 1. Clone the repository

```bash
git clone https://github.com/a8ityakumar/Bhang-Bhosada.git
cd Bhang-Bhosada
```

### 2. Install dependencies

```bash
flutter pub get
```

### 3. Configure Supabase

The application uses compile-time environment values for its Supabase configuration.

Run the app with your Supabase project URL and publishable key:

```bash
flutter run \
  --dart-define=SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co \
  --dart-define=SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
```

Replace the placeholders with the values from your Supabase project.

**Important:** Never place a Supabase `service_role` key, database password, or other privileged secret in the Flutter application or commit one to Git. A publishable key is designed for client-side use, but it must be protected by correctly configured Row Level Security (RLS) policies.

### 4. Run the application

```bash
flutter run
```

Select an available Android emulator, iOS simulator, or connected device when prompted.

## 🗄️ Backend Overview

OpenCampus uses Supabase for its backend infrastructure.

The documented database tables include:

- `public.profiles`
- `public.posts`
- `public.comments`
- `public.post_likes`

The configured Storage bucket is:

- `uploads`

The backend is intended to use Row Level Security and user-scoped storage access. Before deploying, review the actual Supabase migrations, RLS policies, Storage policies, and authentication settings to ensure they match the application's requirements.

### Google Sign-In

Google sign-in requires:

1. Enabling the Google provider in Supabase Authentication.
2. Configuring the appropriate OAuth credentials for each target platform.
3. Registering the application's redirect URI with the relevant provider configuration.

The callback URI documented by the application is:

```text
io.opencampus.app://login-callback/
```

Confirm that this URI matches the current native application configuration and Supabase dashboard settings.

## 🏗️ Project Structure

The codebase is organized into layers to keep application UI, domain concepts, and data access separate.

```text
lib/
├── core/          # Shared utilities and app-wide configuration
├── data/          # Data sources, repositories, and backend services
├── domain/        # Domain models and application logic
├── ui/            # Screens, widgets, and presentation
└── main.dart      # Application entry point

supabase/
└── migrations/    # Database schema migrations

.github/
└── workflows/     # GitHub Actions workflows

test/              # Automated tests
```

*The tree above is a high-level guide; consult the repository for the current files and exact implementation.*

## 🧪 Development & Testing

Run the static analyzer:

```bash
flutter analyze
```

Run the test suite:

```bash
flutter test
```

Before submitting changes, make sure the app builds successfully for the platform you modified and that no credentials or generated build files have been committed accidentally.

## ⚙️ Automated Builds

The repository includes a GitHub Actions workflow at:

```text
.github/workflows/build-apk.yml
```

The documented workflow produces:

- An Android release APK.
- An unsigned iOS IPA.

You can run the workflow from the **Actions** tab if manual dispatch is enabled, or trigger it using the configured Git/tag events.

For example, to create and push a version tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Check the workflow file for the exact trigger conditions and artifact names.

**iOS note:** An unsigned IPA is not ready for normal installation or App Store distribution. It must be signed with the appropriate Apple development/distribution credentials and provisioning configuration.

## 🔐 Security

Security is especially important for an application that stores user accounts and uploaded content.

- Keep Supabase Row Level Security enabled.
- Review table policies for read, insert, update, and delete operations.
- Restrict Storage access to the intended users and paths.
- Never commit service-role keys, private OAuth secrets, signing keys, or passwords.
- Rotate any privileged credential that may have been exposed.
- Do not assume that hiding a UI action provides backend authorization.

If you discover a security issue, avoid publishing exploit details publicly. Contact the maintainer privately.

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome.

1. Fork this repository.
2. Create a branch for your change.
3. Make your changes.
4. Run `flutter analyze` and `flutter test`.
5. Open a pull request with a clear summary and relevant screenshots, if applicable.

For larger changes, open an issue first so the proposed direction can be discussed.

## 🗺️ Roadmap

The roadmap will be updated as the project develops.

Potential areas for continued improvement include:

- Improving the user experience and accessibility.
- Expanding feed discovery and filtering.
- Strengthening backend security and validation.
- Increasing automated test coverage.
- Improving release and deployment workflows.

## 📄 License

OpenCampus is distributed under the **MIT License**. See the [`LICENSE`](LICENSE) file for the full license text.

## 👨‍💻 Maintainer

**Aditya Kumar**

- GitHub: [@a8ityakumar](https://github.com/a8ityakumar)

---

<div align="center">

**Built with Flutter · Powered by Supabase**

If you find the project interesting, consider giving the repository a ⭐.

</div>
