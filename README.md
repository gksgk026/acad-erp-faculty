# Academic ERP — Faculty Management

A full-stack faculty management application built with Spring Boot,
React, and MySQL.

Administrators can update faculty details, assign courses, and manage
faculty photographs. Faculty members can view their own profile and
assigned courses.

The application uses Google sign-in with role-based access. Access is
limited to accounts provisioned in the application; public registration
is not supported.

## Key Features

- **Google sign-in:** Secure authentication through Google, with access restricted to registered faculty and administrator accounts.
- **Role-based access:** Administrators manage faculty records; faculty members can view their own profile.
- **Faculty management:** Update employee IDs, names, email addresses,
  titles, and departments.
- **Course assignments:** Update the courses assigned to each faculty member.
- **Photograph uploads:** Upload JPG or PNG photographs up to 2 MB.
- **Input validation:** Check required fields and reject duplicate
  employee IDs and email addresses.
- **Concurrent edit protection:** Reject stale updates using version-based
  conflict detection, helping prevent accidental overwrites.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, JavaScript, Vite |
| Backend | Java 21, Spring Boot |
| Authentication and authorization | Spring Security, Google OpenID Connect |
| Data access | Spring Data JPA, Hibernate |
| Database | MySQL |
| Database migrations | Flyway |
| Frontend web server and API proxy | Nginx |
| Containerization | Docker, Docker Compose |


## Architecture

```mermaid
flowchart TD
    B["Browser"] -->|"localhost:5173"| N["Nginx · React frontend"]
    N -->|"/api/ requests"| S["Spring Boot · backend"]
    B -->|"Google sign-in · localhost:8080"| S
    S <-->|"Authentication"| G["Google OAuth / OIDC"]
    S -->|"Database queries"| D["MySQL"]
```

Nginx serves the frontend and forwards API requests to Spring Boot.
Google sign-in connects directly to the backend through port 8080.

## Engineering Decisions

### Optimistic locking: Preventing lost updates
Each faculty record has a version number. Update requests include the
version the administrator originally loaded. If the record has changed
since then, the backend rejects the update with HTTP 409 and asks the
administrator to reload.

This prevents lost updates during concurrent edits: if two administrators
load the same record, the first save succeeds, while a subsequent save
using the outdated version is rejected with HTTP 409 Conflict.

### Query optimization: Avoiding N+1 queries
Fetching course assignments separately for each faculty member would make
the number of queries grow with the faculty list. For example, 10 faculty
members would require 1 query for the list and 10 more for their assignments.

Instead, the application uses two queries:
1. Fetch all faculty members with their departments.
2. Fetch their course assignments together in one bulk query.

This two-query flow was verified using Hibernate SQL logs during manual testing.

### Managing database changes
Flyway applies versioned SQL migrations for the database schema and sample
data. Hibernate validates the resulting schema when the backend starts.

### Running with Docker Compose
Docker Compose runs the frontend, backend, and MySQL as separate services.
Nginx serves the React application and forwards API requests to the backend.

Named volumes store database records and uploaded photographs so they
survive container replacement, provided the volumes are retained.


## Running Locally with Docker

### Prerequisites

- Docker Desktop installed and running.
- Git installed.
- A Google OAuth client ID and client secret for Google sign-in
  (configuration steps below).

### 1. Clone the repository

```bash
git clone https://github.com/gksgk026/acad-erp-faculty.git
cd acad-erp-faculty
```
### 2. Configure environment variables

Copy the example configuration from the project root:

```bash
cp .env.example .env
```

Open `.env` and fill in these values:

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | Choose a password for the application's MySQL user |
| `MYSQL_ROOT_PASSWORD` | Choose a separate password for the MySQL root user |
| `GOOGLE_CLIENT_ID` | Client ID from your Google OAuth configuration |
| `GOOGLE_CLIENT_SECRET` | Client secret from your Google OAuth configuration |

Docker Compose reads these values when starting the services.
The .env file contains secrets and is therefore excluded from Git.
### 3. Configure Google sign-in

1. Open [Google Cloud Console](https://console.cloud.google.com/)
   and create or select a project.
2. Open **Google Auth Platform** and configure the app's branding
   and contact information.
3. For local testing, select an **External** audience and keep the
   app in **Testing** mode. Add your admin and faculty Google
   accounts under **Test users**.
4. Under **Clients**, create an OAuth client with application type
   **Web application**.
5. Add this exact **Authorized redirect URI**:

   ```text
   http://localhost:8080/login/oauth2/code/google
   ```

6. Copy the client ID and client secret into `GOOGLE_CLIENT_ID`
   and `GOOGLE_CLIENT_SECRET` in your `.env` file.

The same Google email addresses must also be added to the application's
database. That step will be done after starting the services.

### 4. Start the services

From the project root, run:

```bash
docker compose up -d --build
```

This builds the frontend and backend images and starts all three services:
frontend, backend, and MySQL.

On the first startup, Flyway creates the database tables and inserts
sample data.

Check the container status:

```bash
docker compose ps
```

Once the application is started, open:

http://localhost:5173

Before signing in, configure the application accounts as described
in the next section.

### 5. Configure application accounts

The sample data includes one administrator account and one faculty account.
Replace their placeholder emails with real Google email addresses.

Open MySQL inside the container:

```bash
docker compose exec mysql mysql -u root -p academic_erp_dev
```

When prompted, enter the `MYSQL_ROOT_PASSWORD` from `.env`.

Run these SQL statements, replacing the example values with your own
Google email addresses. Use a different account for each role:

```sql
UPDATE app_users
SET login_email = 'YOUR_ADMIN_GOOGLE_EMAIL'
WHERE login_email = 'admin@example.invalid';

UPDATE app_users
SET login_email = 'YOUR_FACULTY_GOOGLE_EMAIL'
WHERE login_email = 'faculty@example.invalid';
```

Open http://localhost:5173 and sign in with one of these accounts.

- **Administrator:** Browse faculty records and edit their details,
  course assignments, and photographs.
- **Faculty:** View their own profile and assigned courses.


## Useful Commands

Run these commands from the project root.

| Task | Command |
|---|---|
| Start the application | `docker compose up -d` |
| Rebuild after code changes | `docker compose up -d --build` |
| Check container status | `docker compose ps` |
| Follow backend logs | `docker compose logs -f backend` |
| Stop the application | `docker compose down` |

`docker compose down` preserves the named volumes containing database
records and photographs. Adding `-v` deletes those volumes and their data.

## Scope and Limitations

- This project covers faculty management, not a complete academic ERP.
- Administrators can edit existing faculty records; creating and deleting
  faculty records through the application is not supported.
- Users cannot register themselves. Access requires an account configured
  in the application's database.
- Google sign-in and redirects are configured for localhost. Deployment
  to another environment requires updating these settings.
- Faculty details and photographs are saved through separate requests.
  If a photograph upload fails, successfully saved details are retained.

## Screenshots

### Faculty directory
Administrators can browse faculty records, search faculty by name or employee ID and select a record to edit.

![Faculty directory](docs/images/faculty-directory.png)

### Edit faculty
Administrators can update faculty details, course assignments, and photographs.

![Edit faculty](docs/images/faculty-edit.png)

### Faculty profile
Faculty members can view their own details and assigned courses.

![Faculty profile](docs/images/faculty-profile.png)
