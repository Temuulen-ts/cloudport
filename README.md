<p align="center">
  <img src="docs/assets/banner.svg" alt="Cloud Port: your files go straight to the cloud, the server just checks your ticket" width="100%">
</p>

<p align="center">
  <a href="https://cloudport-f.vercel.app"><b>Live demo</b></a> &nbsp;·&nbsp;
  <a href="#the-idea-in-one-picture">How it works</a> &nbsp;·&nbsp;
  <a href="#run-it-on-your-machine">Run it locally</a> &nbsp;·&nbsp;
  <a href="#api-at-a-glance">API</a>
</p>

<p align="center">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white">
  <img alt="Spring Boot 4" src="https://img.shields.io/badge/Spring_Boot-4-6DB33F?logo=springboot&logoColor=white">
  <img alt="React 19" src="https://img.shields.io/badge/React-19-149ECA?logo=react&logoColor=white">
  <img alt="Vite 7" src="https://img.shields.io/badge/Vite-7-646CFF?logo=vite&logoColor=white">
  <img alt="Tailwind 4" src="https://img.shields.io/badge/Tailwind-4-06B6D4?logo=tailwindcss&logoColor=white">
  <img alt="MySQL" src="https://img.shields.io/badge/MySQL-8+-4479A1?logo=mysql&logoColor=white">
  <img alt="Backblaze B2" src="https://img.shields.io/badge/Backblaze-B2-E21E29">
</p>

---

**Cloud Port is a Google-Drive-style file storage app: upload files, search them, share them with a person or a whole team, and download them from anywhere.**

The interesting part is what *doesn't* happen. When you upload a 2 GB video, those 2 GB never pass through the backend. The server's only job is to check who you are and hand your browser a short-lived, single-purpose link to the storage bucket. The browser then uploads straight there.

That one decision is why a tiny server can look after a lot of files, and it shaped almost everything else in the project.

<p align="center">
  <img src="docs/assets/dashboard.svg" alt="Illustration of the Cloud Port dashboard: sidebar navigation, storage meter, search, upload progress and a grid of file cards" width="92%">
</p>

## What you can do with it

- **Sign up with an email and password, or just use Google.** Both end up in the same place: a signed token that proves who you are.
- **Upload anything.** Small files go up in one request. Anything over 100 MB is automatically cut into 5 MB pieces and uploaded piece by piece, with a progress bar that tells you which part it's on.
- **Search your files** by name.
- **Download** with a one-hour link that goes straight to storage.
- **Delete** a file and it's actually gone: the database row, your storage quota *and* every stored version of the object in the bucket.
- **Share with a person.** They'll see the file under *Shared With Me*.
- **Share with a team.** Create a team, add people by email, share a file once and every member can see it under *Team Shares*.
- **Keep an eye on your space.** The sidebar shows how much of your quota you've used (1 GB per account by default).

## The idea in one picture

Most upload tutorials go: browser → your server → storage. Easy to write, painful to run, because your server ends up carrying every byte twice.

Cloud Port asks the storage service for a **presigned URL** instead. It's basically a ticket that says *"whoever holds this may upload exactly this one file, for the next 24 hours, and nothing else."* The browser takes the ticket to Backblaze B2 and uploads there.

<p align="center">
  <img src="docs/assets/how-it-works.svg" alt="Left: the usual way, a file goes browser to server to storage. Right: the Cloud Port way, the browser asks the API for a signed URL, then uploads directly to Backblaze B2." width="100%">
</p>

If you've ever used a coat check, it's the same thing. You hand over the coat and get a ticket. Nobody walks your coat through the manager's office.

## Architecture

<p align="center">
  <img src="docs/assets/architecture.svg" alt="Architecture: React SPA talks JSON and JWT to a Spring Boot API, which uses MySQL for metadata and signs URLs for Backblaze B2. File bytes go directly from the browser to B2." width="100%">
</p>

| Layer | What it's built with | Why it's there |
|---|---|---|
| **Frontend** | React 19, Vite 7, React Router 7, Tailwind 4 (React Compiler enabled) | A single-page app, deployed on Vercel with an SPA rewrite so deep links don't 404 |
| **API** | Spring Boot 4, Java 21, Spring Security, `JdbcTemplate` | Auth, permissions, bookkeeping and signing URLs. It never touches file contents |
| **Auth** | BCrypt, JWT (jjwt), Spring OAuth2 client | Email + password, and Google sign-in, both ending in a stateless 24-hour token |
| **Metadata** | MySQL | Users, files, shares, teams. Plain SQL, no ORM, on purpose |
| **File storage** | Backblaze B2 through its S3-compatible API (AWS SDK v2) | Cheap object storage. Because it speaks S3, swapping in AWS S3 or R2 would be a config change, not a rewrite |

## How the interesting bits work

### Signing in

Two doors, one token.

```mermaid
sequenceDiagram
    autonumber
    actor You
    participant App as React app
    participant API as Spring API
    participant Google
    participant DB as MySQL

    rect rgba(120,130,255,0.10)
    Note over You,DB: Door A: email and password
    You->>App: email + password
    App->>API: POST /auth/login
    API->>DB: look up user by email
    API->>API: BCrypt compare
    API-->>App: { token }  (JWT, valid 24h)
    end

    rect rgba(46,230,166,0.10)
    Note over You,DB: Door B: Continue with Google
    You->>App: click "Continue with Google"
    App->>API: redirect to /oauth2/authorization/google
    API->>Google: OAuth2 / OpenID Connect
    Google-->>API: verified email + name
    API->>DB: find user, or create one (1 GB quota)
    API-->>App: redirect to /oauth-success?token=...
    end

    App->>App: keep token, open dashboard
    Note over App,API: every later request carries<br/>an Authorization: Bearer header
```

The token carries your email, display name and quota numbers, so the dashboard can say hello and draw the storage bar without an extra request. A small `JwtFilter` checks the token on every call and tells Spring Security who you are.

### Uploading a file

The frontend picks the route based on file size.

```mermaid
flowchart TD
    A([Pick a file]) --> B{Bigger than<br/>100 MB?}
    B -- no --> S1[Ask API for a presigned PUT URL]
    S1 --> S2[PUT the file straight to B2]
    S2 --> D
    B -- yes --> L1[Ask API to start a multipart upload]
    L1 --> L2[For each 5 MB chunk:<br/>get a part URL, PUT it to B2,<br/>keep the ETag]
    L2 --> L3[Tell B2 to stitch the parts together]
    L3 --> D[Tell API 'done'<br/>it saves one row and updates your usage]
    L2 -. any chunk fails .-> X[Abort the upload so no orphan<br/>parts pile up in the bucket]
```

And here's the same thing as a conversation, for a small file:

```mermaid
sequenceDiagram
    autonumber
    participant App as Browser
    participant API as Spring API
    participant DB as MySQL
    participant B2 as Backblaze B2

    App->>API: GET /api/upload/url?fileName&contentType&fileSize
    API->>DB: does this name already exist for this user?
    API-->>App: { uploadUrl, key }   (key = userId/fileName)
    App->>B2: PUT file bytes to uploadUrl
    B2-->>App: 200 OK
    App->>API: POST /api/upload/complete
    API->>DB: INSERT file row, used_bytes += size
    API-->>App: 200 OK
```

Small details I'm quietly proud of:

- Each presigned URL is generated for one specific object key, using the content type and size the browser announced up front.
- Files live under `{userId}/{fileName}` in the bucket, so people's files can't collide.
- On startup the API configures the bucket's CORS rules for you (including exposing the `ETag` header that multipart uploads need). No clicking around in the Backblaze console.
- Deleting walks every object *version* and delete marker, because a versioned bucket otherwise keeps "deleted" files around forever.

### Sharing

You can share a file with a **person** or with a **team**. Either way, nothing is copied. Sharing just adds a row saying *"this person (or team) may see that file."*

```mermaid
flowchart LR
    F[(Your file<br/>in B2)]
    F -- share with a person --> FS[file_shares row]
    F -- share with a team --> TS[team_shares row]
    FS --> SWM["Their <b>Shared With Me</b> tab"]
    TS --> TM["Every member's <b>Team Shares</b> tab"]
    SWM --> DL[Download via a fresh<br/>one-hour presigned link]
    TM --> DL
```

### Data model

Six small tables. Deleting a user cascades through everything they own, so nothing is left dangling.

```mermaid
erDiagram
    USERS ||--o{ FILES : owns
    USERS ||--o{ TEAMS : administers
    USERS ||--o{ TEAM_MEMBERS : "belongs via"
    TEAMS ||--o{ TEAM_MEMBERS : has
    FILES ||--o{ FILE_SHARES : "shared as"
    USERS ||--o{ FILE_SHARES : "receives"
    FILES ||--o{ TEAM_SHARES : "shared as"
    TEAMS ||--o{ TEAM_SHARES : "receives"

    USERS {
        varchar id PK
        varchar username
        varchar email UK
        varchar password_hash "NULL for Google accounts"
        bigint storage_bytes "quota"
        bigint used_bytes
    }
    FILES {
        varchar id PK
        varchar owner_id FK
        varchar file_name
        varchar file_type
        bigint size_bytes
        varchar b2_path "key in the bucket"
    }
    FILE_SHARES {
        varchar id PK
        varchar file_id FK
        varchar owner_id FK
        varchar shared_with_id FK
    }
    TEAMS {
        varchar id PK
        varchar admin_id FK
        varchar name
    }
    TEAM_MEMBERS {
        varchar team_id FK
        varchar member_id FK
    }
    TEAM_SHARES {
        varchar id PK
        varchar file_id FK
        varchar team_id FK
    }
```

## API at a glance

Everything except `/auth/**` needs `Authorization: Bearer <token>`.

<details>
<summary><b>Show all endpoints</b></summary>

<br>

| Area | Method & path | What it does |
|---|---|---|
| **Auth** | `POST /auth/register` | Create an account (`email`, `password`) |
| | `POST /auth/login` | Returns `{ token }` |
| | `GET /oauth2/authorization/google` | Starts Google sign-in |
| **Upload** | `GET /api/upload/url` | Presigned PUT URL for a small file |
| | `POST /api/upload/multipart/start` | Begin a multipart upload, returns `uploadId` |
| | `GET /api/upload/multipart/part-url` | Presigned URL for one part |
| | `POST /api/upload/multipart/complete` | Stitch the parts together |
| | `DELETE /api/upload/multipart/abort` | Throw away a half-finished upload |
| | `POST /api/upload/complete` | Record the finished file and update usage |
| | `GET /api/upload/get` | List my files |
| | `DELETE /api/upload/delete` | Delete a file from the database and the bucket |
| **Download** | `GET /api/download/url` | One-hour presigned download link for my file |
| | `GET /api/download/sharedurl` | Same, for a file someone shared with me |
| **Search** | `GET /search?query=` | Search my files by name |
| **Sharing** | `POST /api/share` | Share a file with a person or a team |
| | `GET /api/share/get` | Files shared with me |
| **Teams** | `POST /api/teams/create` | Create a team |
| | `GET /api/teams/get` | Teams I'm in |
| | `POST /api/teams/{teamId}/addMember` | Add someone by email |
| | `GET /api/teams/{teamId}/members` | List members |
| | `POST /api/teams/{teamId}/leave` | Leave a team |
| | `GET /api/teams/teamFiles` | Files shared with my teams |

</details>

## Project layout

<details>
<summary><b>Show the folder tree</b></summary>

```text
Cloudport/
├── backend/                         Spring Boot API
│   └── src/main/java/com/dissertation/cloudport/
│       ├── api/controller/          REST endpoints (auth, upload, download, share, teams, search)
│       ├── Service/                 the actual logic
│       ├── Repository/              plain SQL via JdbcTemplate
│       ├── Config/                  Spring Security + B2 clients
│       ├── utils/                   JWT filter, JWT helper, password hashing, OAuth2 success handler
│       ├── dto/ model/              request/response shapes
│       └── B2CorsInitializer.java   sets bucket CORS on startup
├── frontend/                        React app
│   └── src/
│       ├── Pages/                   Login, Signup, Dashboard, OAuth landing
│       ├── components/              MyDrive, SharedWithMe, Team, MyTeamShares, forms
│       ├── services/                Upload.js (the chunking logic), AuthService.js
│       └── utils/                   route guard, config
└── database/
    └── schema.sql                   everything you need to create the tables
```

</details>

## Run it on your machine

You'll need **JDK 21**, **Node 20+**, **MySQL 8+**, a free **Backblaze B2** bucket and a **Google OAuth** client (the Google sign-in is wired into the security config, so the API expects it to exist).

### 1. Create the database

```bash
mysql -u root -p < database/schema.sql
```

### 2. Set up Backblaze B2

1. Create a **private** bucket.
2. Create an *application key* that can read and write that bucket. Keep the key ID and the key itself.
3. Note your bucket's S3 endpoint, which looks like `https://s3.<region>.backblazeb2.com`.

> **Heads up:** the signing region is currently hard-coded to `eu-central-003` in `backend/.../Config/B2Config.java`. If your bucket lives in a different region, change it there.

### 3. Set up Google sign-in

In the [Google Cloud console](https://console.cloud.google.com/apis/credentials), create an **OAuth client ID** (type *Web application*) and add this as an authorised redirect URI:

```
http://localhost:8080/login/oauth2/code/google
```

### 4. Configure the backend

Create `backend/src/main/resources/application.properties`. It's git-ignored, so your secrets stay yours:

```properties
spring.application.name=cloudport

# Backblaze B2
b2.access_key=<your key ID>
b2.secret_key=<your application key>
b2.endpoint=https://s3.<region>.backblazeb2.com
b2.bucket=<your bucket name>

# MySQL
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/cloudport
spring.datasource.username=<db user>
spring.datasource.password=<db password>
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# Google sign-in
spring.security.oauth2.client.registration.google.client-id=<client id>
spring.security.oauth2.client.registration.google.client-secret=<client secret>
spring.security.oauth2.client.registration.google.scope=email,profile
spring.security.oauth2.client.registration.google.redirect-uri=http://localhost:8080/login/oauth2/code/google

# App
jwt-util=<a long random string, e.g. from: openssl rand -base64 48>
allowed-origins=http://localhost:5173
```

### 5. Start everything

```bash
# terminal 1: API on :8080
cd backend
./mvnw spring-boot:run
```

```bash
# terminal 2: frontend on :5173
cd frontend
echo "VITE_API_BASE_URL=http://localhost:8080" > .env
npm install
npm run dev
```

Open <http://localhost:5173>, create an account, upload something, and watch it show up in your bucket.

### Deploying

The frontend is a static Vite build, so `npm run build` and host `dist/` anywhere. A `vercel.json` with an SPA rewrite is already included. For the API, build a jar with `./mvnw package` and run it anywhere with a JVM. Remember to point `allowed-origins` at your real frontend URL and `VITE_API_BASE_URL` at your real API.

## Why I made these choices

**Presigned URLs, not proxy uploads.** Covered above, but it's the heart of it: the API stays small, cheap and quick however big the files get.

**Plain SQL instead of an ORM.** The data model is six tables and the queries are short. `JdbcTemplate` keeps every query visible, which made it much easier to reason about permissions ("can this person see this file?") than hiding them behind JPA magic.

**Stateless JWTs.** No server-side sessions to store or sync, which fits an API that might be restarted or scaled whenever. The trade-off is that you can't revoke a token early. For a 24-hour token on a project this size, that was an acceptable deal.

**An S3-compatible store.** I picked Backblaze B2 for the price, but nothing in the code is B2-specific beyond one config class. If you'd rather use S3 or Cloudflare R2, it's mostly endpoint and credentials.

## What's next

I'd like to get to these, roughly in this order:

- [ ] Enforce the storage quota *before* an upload starts, not just track it afterwards
- [ ] Folders, plus moving and renaming files
- [ ] Drag-and-drop and multi-file uploads
- [ ] Share with any email address (right now the share box recognises Gmail addresses)
- [ ] Read the B2 region from config instead of hard-coding it
- [ ] Resume an interrupted multipart upload instead of starting again
- [ ] File previews for images and PDFs
- [ ] A proper automated test suite and CI

## About

Cloud Port started life as my dissertation project, and it's grown into something I genuinely use to poke at ideas about storage, auth and cloud architecture.

Built by **[Your Name]**. Questions, ideas and bug reports are welcome. Open an issue and say hi.

## License

[MIT](LICENSE) © [Your Name]
