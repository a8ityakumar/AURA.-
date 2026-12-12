<div align="center">

# AURA.

### A personal AI assistant, designed around clarity.

AURA. is an Android-first AI assistant built to make everyday interactions with AI feel simple, focused, and intuitive.

[Overview](#overview) · [Features](#features) · [Technology](#technology) · [Setup](#getting-started) · [Roadmap](#roadmap)

</div>

---

## Overview

AURA. is an independent AI assistant project created by **Aks / Aditya**. It combines an assistant-style chat experience with a minimal interface, account support, and multimodal interaction.

The project is focused on three ideas:

- **Clarity:** readable, structured responses instead of unnecessary clutter.
- **Usability:** a straightforward mobile-first experience for everyday tasks.
- **Careful AI behaviour:** responses should be useful without presenting uncertain information as fact.

AURA. is an evolving project and is currently best described as a working prototype / portfolio project. Features and integrations may change as development continues.

## Features

### AI chat
- Ask questions and get explanations.
- Brainstorm, refine ideas, and plan tasks.
- Get help with writing and productivity.
- Receive structured assistant responses.

### Image input
- Select an image from the gallery or capture one with the camera.
- Preview an attachment before sending it.
- Remove a selected image before submitting a prompt.
- Send an image together with a text prompt.

Image understanding capabilities are part of the AURA Vision direction and may be experimental.

### Accounts and profile
- Firebase-backed sign-up and sign-in.
- Persistent login session.
- Logout.
- User profile area and profile-picture support.

### Interface
- Minimal black-and-white visual direction.
- Clean typography, spacing, and rounded components.
- Responsive chat and suggestion-card layouts.
- Onboarding for the first-launch experience.

## Technology

The repository currently uses or references the following technologies and services:

| Area | Technology |
|---|---|
| Android development | Kotlin |
| UI | Jetpack Compose |
| Build system | Gradle with Kotlin DSL |
| AI integration | Gemini API / Google AI Studio |
| Authentication | Firebase Authentication |
| Additional services | Firebase and Google Search API configuration |

The exact set of active integrations may evolve. Refer to the project configuration and source code for the implementation details of the current revision.

## Getting Started

### Requirements

- Android Studio with a compatible Android SDK.
- A JDK version supported by the Gradle wrapper.
- Access to the required Firebase and AI service configuration.
- An Android device or emulator for testing.

### Clone the repository

```bash
git clone https://github.com/a8ityakumar/AURA.-.git
cd AURA.-
```

Open the project in Android Studio and allow Gradle to sync.

### Configure credentials

The repository includes an `.env.example` file showing the configuration names used by the project.

Configure the required values through the supported local development or Google AI Studio Secrets workflow. Depending on the integrations enabled in your build, these may include:

- `GEMINI_API_KEY`
- `FIREBASE_API_KEY`
- `FIREBASE_APPLICATION_ID`
- `FIREBASE_PROJECT_ID`
- `GOOGLE_SEARCH_API_KEY`
- `GOOGLE_SEARCH_ENGINE_ID`

Do not commit real credentials, private service-account files, signing keys, or production secrets. Keep local secret files out of version control.

### Build and run

1. Open the repository in Android Studio.
2. Complete Gradle sync.
3. Configure the required Firebase and AI credentials.
4. Select an Android emulator or connected device.
5. Run the `app` configuration.

Build configuration and required SDK versions should be checked against the current Gradle files before building.

## AURA Vision

AURA Vision is the project's image-understanding direction. Potential use cases include:

- Explaining screenshots and error messages.
- Reviewing interface designs.
- Understanding documents and product photos.
- Discussing logos and other visual references.

These are intended use cases, not a guarantee that every scenario is fully implemented in the current release.

## Roadmap

Planned areas of improvement include:

- More capable image analysis and multi-image input.
- Chat history and a memory system.
- Improved source visibility and online search.
- Voice input and output.
- More reliable profile-picture handling.
- Performance, stability, and interface refinements.
- Controlled image-generation workflows.

The roadmap is directional; items may change as the project develops.

## Project Status

AURA. is under active development. Some features may be experimental, incomplete, or dependent on external services and API availability.

AI-generated output can be incorrect or incomplete. Verify important information independently, especially before acting on it.

## Privacy and Security

AURA. may communicate with third-party services such as Firebase, Gemini, Google Search, and other APIs. Their own privacy policies and terms may apply.

- Never publish API secrets or private Firebase credentials.
- Apply appropriate restrictions to API keys.
- Configure Firebase security rules for the data your application uses.
- Avoid sending sensitive personal information to AI services unless you understand how it is processed.

## Screenshots

Add current screenshots here when available. For example:

```text
docs/
└── screenshots/
    ├── home.png
    ├── chat.png
    └── profile.png
```

Then embed them using relative paths:

```markdown
![AURA. chat screen](docs/screenshots/chat.png)
```

## License

AURA. is **All Rights Reserved**. The repository is publicly viewable for portfolio, learning, and demonstration purposes, but public visibility does not grant permission to copy, modify, redistribute, or commercially use the project.

See [`LICENSE.md`](LICENSE.md) for the full terms. Third-party libraries, APIs, models, and services remain subject to their respective licenses and terms.

## Creator

**Aks / Aditya**

- GitHub: [@a8ityakumar](https://github.com/a8ityakumar)
- Instagram: [@a8ityakumar](https://instagram.com/a8ityakumar)

---

<div align="center">

**AURA. — less noise, more clarity.**

</div>
