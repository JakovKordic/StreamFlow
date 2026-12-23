# StreamFlow

**Distributed Multimedia Processing and Streaming Platform**

## Project Overview

StreamFlow is a planned web-based platform for uploading, processing, managing, and streaming multimedia content.

The project focuses on distributed multimedia processing using Apache Kafka for asynchronous communication and job distribution between application components. Media files themselves will be stored separately and delivered through HTTP-based streaming.

The application is being developed as an individual academic project for the Advanced Databases course.

## Planned Capabilities

The planned functionality includes:

- Audio and video file uploads
- Distributed media processing coordinated through Apache Kafka
- Audio and video transcoding using FFmpeg
- Automatic thumbnail generation
- Media metadata management and library
- Processing status tracking
- Audio and video playback
- HTTP-based media delivery, with HLS support
- Playback event tracking and basic analytics
- Dashboard for monitoring processing activity

These capabilities describe the project scope and are not yet implemented.

## Planned Technology Stack

| Component | Planned Technology |
|---|---|
| Backend | Java 25, Spring Boot 4.2 |
| Frontend | Next.js 16, TypeScript |
| Database | PostgreSQL 18 |
| Event Streaming | Apache Kafka 4.4 |
| Media Processing | FFmpeg |
| Backend Build Tool | Maven |
| Frontend Package Manager | npm |
| Containerization | Docker, Docker Compose |
| Version Control | Git, GitHub |

The listed versions are initial targets. Compatibility and stable releases will be verified when the individual components are initialized.

## Proposed System Architecture

The planned architecture consists of the following components:

- **Frontend:** Next.js application providing the user interface.
- **Backend:** Spring Boot application responsible for REST API endpoints, business logic, metadata management, and communication with Kafka.
- **Database:** PostgreSQL database for user information, media metadata, processing statuses, and playback history.
- **Message Broker:** Apache Kafka for distributing processing jobs and application events.
- **Processing Workers:** Independent consumers responsible for tasks such as transcoding and thumbnail generation.
- **Media Storage:** Storage for original media files and processed outputs.

Kafka will be used for event streaming and job distribution, not for transferring media file contents. Media files will be delivered separately through HTTP-based streaming.

### Proposed Media Processing Workflow

1. A user uploads an audio or video file through the frontend.
2. The backend validates the upload and stores the original file.
3. Media metadata and the initial processing status are stored in PostgreSQL.
4. The backend publishes an event to Apache Kafka.
5. Processing jobs are distributed to the appropriate workers.
6. Workers process media using FFmpeg.
7. Workers publish processing result events to Kafka.
8. The backend updates processing information in PostgreSQL.
9. The frontend displays the processing status and makes processed media available for playback.

This workflow describes the intended design and will be implemented incrementally.

### Planned Kafka Topics

| Topic | Intended Purpose |
|---|---|
| `media.uploaded` | New media upload events |
| `media.transcoding.jobs` | Audio and video transcoding jobs |
| `media.thumbnail.jobs` | Thumbnail generation jobs |
| `media.processing.events` | Processing results and status updates |
| `playback.events` | Playback activity events |
| `media.processing.dlq` | Failed processing jobs |

Multiple instances of the same worker type will be able to operate within a Kafka consumer group to distribute processing workloads.

## Project Structure

```text
streamflow/
├── backend/
├── frontend/
├── workers/
├── infrastructure/
├── docs/
├── .gitignore
├── LICENSE
└── README.md
```

The application directories will be populated as development progresses. The `docs/` directory is reserved for project documentation.

## Development Setup

The development environment is planned to use Docker Compose for infrastructure services, including PostgreSQL and Apache Kafka.

Setup and installation instructions will be added as the corresponding components are implemented.

## Development Workflow

The project follows a feature-branch workflow:

- `main` contains the stable project version.
- New features and fixes are developed in separate branches.
- Changes are integrated into `main` through Pull Requests.
- Commits follow the Conventional Commits convention.

### Branch Naming

| Branch Prefix | Purpose |
|---|---|
| `feature/` | New functionality |
| `fix/` | Bug fixes |
| `docs/` | Documentation changes |
| `refactor/` | Code restructuring |
| `test/` | Test-related changes |
| `chore/` | Maintenance and configuration |

### Commit Convention

Commit messages follow this format:

```text
<type>: <description>
```

Examples:

- `feat: add media upload endpoint`
- `fix: handle failed transcoding jobs`
- `docs: update project README`
- `test: add media processing tests`
- `chore: configure Docker environment`

Changes are submitted through Pull Requests before being merged into `main`.

## License

This project is licensed under the **MIT License**. See the [LICENSE](LICENSE) file for details.