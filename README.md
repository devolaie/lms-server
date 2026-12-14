# lms-server

API server for [LMS](https://github.com/devolaie/lms-hub). It handles authentication with roles, courses, assignments and submissions, sends submissions to the validation services over gRPC, and streams live usage statistics to administrators.

> Part of LMS. See [lms-hub](https://github.com/devolaie/lms-hub) for an overview of the whole system.

> **Cleanup in progress.**
>
> This code was imported from my engineering thesis and is being cleaned up. Tests are being rebuilt (see [Known issues](#known-issues)), so some tests may currently fail.

## Requirements
- **JDK 24** and **Maven**
- **PostgreSQL**
- **A Firebase project** - with Authentication enabled and service account key for it
- At least one validator from [lms-validators](https://github.com/devolaie/lms-validators) is recommended, although the basic functionality should be accessible without it

## Setup
1. **Create a database** and run [`database_schema_script.sql`](src/main/resources/database_schema_script.sql) on it.
> **Important!**
> The script drops existing tables first.
2. **Download a service account key** in the Firebase console (Project settings -> Service accounts). Keep the service account key outside of the repo!
3. **Set the environment variables** listed in [`.env.example`](.env.example):

| Variable | Description |
| --- | --- |
| `DATABASE_URL` | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/lms` |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | Database credentials |
| `GOOGLE_APPLICATION_CREDENTIALS` | Path to the Firebase service account key |

4. **Run the server** - the REST API listens on port 8080 and the admin shell opens in the same terminal
5. **Create the first administrator** - there is no registration, so users are created by an admin. This requires that the first one is set up by hand.
  - create the admin user in the Firebase console (Authentication -> Users)
  - give the user custom claim `{"roles": ["ROLE_ADMIN"]}` through Firebase Admin SDK
  - insert a matching row into the database `INSERT INTO users (user_uid, first_name, last_name) VALUES ('<uid>', 'Admin', 'User');`

## Roles
Roles are stored as custom claims in the Firebase token. Every request carries the token in `Authorization: Bearer <token>` header. The server verifies it with Firebase and grants the roles from its `roles` claim.

| Role | Access |
| --- | --- |
| any signed-in user | Student endpoints [course / assignment interaction] |
| `ROLE_INSTRUCTOR` | Instructor endpoints [course management, assignments, submissions] |
| `ROLE_ADMIN` | Admin endpoints [user management, usage statistics] |

New users are assigned `ROLE_USER` when no other role is given.

## REST API
All endpoints are under `/api/v1` and require a valid token, except the tool list.
> Endpoints may change while the cleanup is in progress.

### Tools
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/tools` | [PUBLIC] Registered simulators and their module URLs |
| `GET` | `/tools/{name}` | Module URL of one simulator |

### Student (`/student`)
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/courses`, `courses/search` | Browse and search courses |
| `GET` | `/courses/enrolled` | Courses the student has joined |
| `GET` | `/courses/{id}` | Course details |
| `POST` | `/courses/enroll` | Join a course [may require passcode] |
| `DELETE` | `/courses/{id}/leave` | Leave a course |
| `GET` | `/courses/{courseId}/assignments/{assignmentId}`, <br />`/courses/{courseId}/assignments` | Assignments in a joined course |
| `POST` | `/submissions` | Submit a solution - it is validated immediately |
| `PUT` | `/submissions/{id}` | Resubmit a solution |
| `DELETE` | `/submissions/{id}` | Withdraw a solution |
| `GET` | `/submissions/assignment/{assignmentId}` | The student's submission and its validation result |


### Instructor (`/instructor/courses`)
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/` | Owned courses |
| `POST` | `/` | Create a course |
| `GET` <br /> `PUT` <br /> `DELETE` | `/{id}` | Course management |
| `GET` | `/{id}/users` | Enrolled students |
| `DELETE` | `/{id}/users/{userUid}` | Remove a student |
| `GET` | `/{courseId}/assignments` | Assignment list |
| `POST` | `/{courseId}/assignments` | Create an assignment |
| `GET` <br /> `PUT` <br /> `DELETE` | `/{courseId}/assignments/{assignmentId}` | Assignment management |
| `GET` | `/{courseId}/assignments/{assignmentId}/submissions` | All submissions for an assignment |
| `GET` | `/{courseId}/assignments/{assignmentId}/submissions/{submissionId}` | A single submission |
| `GET` | `/{courseId}/assignments/{assignmentId}/submissions/stats` | Submission statistics |
| `PUT` | `/{courseId}/assignments/{assignmentId}/submissions/{submissionId}/grade` | Grade submission |

### Admin (`/admin/users`)
| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/` | Create a user |
| `PUT` | `/` | Update a user |
| `GET` | `/?email=` | Find a user by email |
| `DELETE` | `/?uid=` | Delete a user |
| `POST` | `/bulk` | Import users from a CSV file |

> The CSV file for bulk import has no header row and one user per line:
> email,password,firstName,lastName,role

## Live statistics
Administrators can connect to a WebSocket at `/api/v1/admin/statistics?token=<token>`. The token goes in the query string, because headers can't be set on WebSocket connections with default tools. The server counts requests per endpoint and pushes a JSON update every few seconds with the current counts, recent snapshot and totals over the retention window.

| Property | Default | Description |
| --- | --- | --- |
| `statistics.snapshot.interval` | `10000` | How often counts are saved as a snapshot [ms] |
| `statistics.retention.seconds` | `60` | How long snapshots are kept [s] |
| `statistics.frontend.push.interval` | `5000` | How often updates are pushed to clients [ms] |

## Simulators and validators
Simulators and validators are registered at runtime through the admin shell, without restarting the server. The registry is saved to `grpc-registry.json` for persistence in the working directory.

| Command | Description |
| --- | --- |
| `grpc service add --service <name> [--tool <url>]` | Registers a simulator with optional module URL |
| `grpc service set-tool --service <name> --url <url>` | Sets or changes a simulator's module URL |
| `grpc service get-tool --service <name>` | Shows a simulator's module URL |
| `grpc service list` | Lists simulators |
| `grpc service remove --service <name>` | Removes a simulator and its connections |
| `grpc connection add --service <name> --address <address> --port <port> --key <token>` | Adds a validator instance |
| `grpc connection list --service <name>` | Lists a simulator's validator instances |
| `grpc connection remove --service <name> --address <address> --port <port>` | Removes a validator instance |

The gRPC contract is in [`service.proto`](src/main/resources/proto/service.proto). Classes are generated under `grpc/proto`. To regenerate the contract classes after changing it:
```shell
protoc --java_out=src/main/java src/main/resources/proto/service.proto
```

The version of `protobuf-java` in `pom.xml` should match `protoc --version` [`protoc` 36.2 -> `protobuf-java` 4.36.2].

## Database
```mermaid
erDiagram
  users ||--o{ course : teaches
  users ||--o{ enrollment : joins
  course ||--o{ enrollment : has
  course ||--o{ assignment : contains
  assignment ||--o{ submission : receives
  users ||--o{ submission : submit

  users{
    VARCHAR   user_uid      PK    "Firebase UID"
    VARCHAR   first_name
    VARCHAR   last_name
  }

  course{
    BIGSERIAL   course_id PK
    VARCHAR     instructor_uid    FK
    VARCHAR     name
    TEXT        description
    VARCHAR     passcode          "optional"
  }

  enrollment{
    BIGINT    course_id   "PK / FK"
    VARCHAR   user_uid    "PK / FK"
  }

  assignment{
    BIGSERIAL   assignment_id     PK
    BIGINT      course_id
    VARCHAR     name
    TEXT        description
    TEXT        input_data              "JSON array of test inputs"
    TEXT        output_data             "JSON array of expected outputs"
    VARCHAR     sim                     "simulator name, optional"
    INTEGER     order_num
  }

  submission{
    BIGSERIAL   submission_id
    BIGINT      assignment_id
    VARCHAR     user_uid
    TEXT        submitted_data
    INTEGER     marks
    TIMESTAMP   submitted_at
    TEXT        validation_response
  }
```

## Testing
> ! Currently being reworked !
```shell
mvn test
```
Tests user JUnit, Mockito and an in-memory H2 database in PostgreSQL mode.

## Known issues
- [x] The active request counter is not decremented when a validator call fails, causing load balancer to potentially break
- [x] With no vlaidator connected, the text `No connections available` is stored as student's validation result
- [x] A permit-all security config used in tests is part of main sources
- [x] Unused default credentials are in the configuration
- [ ] Tests rely on Spring profiles on production beans - this was added as a workaround when test contexts hung on startup. Tests are being rebuilt with standard methods.
- [ ] CORS allows any origin
- [ ] The first administrator can only be created by hand (see [Setup](#setup))
- [ ] `/tools` is public, but `/tools/{name}` requires signing in
- [ ] The registry file always goes to the working directory
- [ ] When validation fails, the error message is stored as the submission's feedback
- [ ] Validation requests use a `|`-separated string. This issue is shared with [lms-validators](https://github.com/devolaie/lms-validators#known-issues)

## Planned improvements
- **Testing rework** - remove profile workaround
- **First admin from shell level** - avoid manual [Setup](#setup)
- **Simulator registration from the admin panel** - easier and faster simulator management with possible statistics from load balancing
- **Submission history** - this should come with improved storage solution
- **Assignment deadline enforcing**
- **Docker Compose** - setup for easier development and deployment

## Built with
- [Spring Boot](https://docs.spring.io/spring-boot/index.html)
- [Spring Security](https://docs.spring.io/spring-security/reference/index.html)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/index.html)
- [Spring Shell](https://docs.spring.io/spring-shell/reference/index.html)
- [PostgreSQL](https://www.postgresql.org/)
- [Firebase Admin SDK](https://firebase.google.com/docs/admin/setup)
- [gRPC](https://grpc.io/)
- [Protocol Buffers](https://protobuf.dev/)
- [Lombok](https://projectlombok.org/)
