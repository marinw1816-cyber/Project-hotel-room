# Hotel Room Reservation: DevOps Course

Team project of the DevOps course: a hotel room reservation application with different features for
**customers**, **receptionists** and **administrators**, built with CI/CD pipelines and delivered as a Docker image.

**Team: Exchange student**

|Name|Role in the project|
|-|-|
|Patrick Hein|Repository, CI/CD (GitHub Actions, GitLab CI, Jenkins step 1), sign-in and roles, admin pages, error page, user manual|
|Marin Wasier|Reservations in the database, customer pages, reception pages, Docker Hub image, branch rules|
|Seungheon Sa|Jenkins integration test, review and local test of the error page (#73)|

Details per person in the reports and in the User Manual.

## Project structure

|Path|Content|
|-|-|
|[`hotel-app/`](hotel-app)|The application (Java 21, Spring Boot, Maven, JUnit), its `Dockerfile` and `.dockerignore`|
|[`docker-compose.yml`](docker-compose.yml)|Runs the app together with a MariaDB database|
|[`.env.example`](.env.example)|Template for `.env` (database and start account settings)|
|[`.github/workflows/hotel-app-ci.yml`](.github/workflows/hotel-app-ci.yml)|GitHub Actions: runs all tests on every push and every pull request to `main`|
|[`.gitlab-ci.yml`](.gitlab-ci.yml)|GitLab CI: build, test and package on every push to GitLab|
|[`Jenkinsfile`](Jenkinsfile)|Jenkins pipeline: tests, Docker image, integration test, push to Docker Hub|
|[`jenkins/`](jenkins)|Dockerfile for the Jenkins server and the integration test script|
|[`Images/`](Images)|Diagrams and screenshots used in the reports|
|[`Example\_101/`](Example_101)|Example project of the course (not part of the hotel app)|

Packages in `hotel-app/src/main/java/hotel`:

|Package|What it does|
|-|-|
|`app`|`HotelApplication`: Spring Boot start class|
|`reservation`|Reservations in the database: find free rooms, book, cancel, change dates, change status, total price|
|`room`|Rooms in the database and the REST API `/api/rooms` for the admin (list, create, update, delete)|
|`security`|Login rules: form login and role checks for the pages, HTTP Basic for `/api/**` (only `ADMIN`), BCrypt passwords|
|`user`|User accounts in the database, sign-up (always `CUSTOMER`), start accounts for `ADMIN` and `RECEPTIONIST` from `.env`|
|`web`|Page controllers: login, sign-up, start page per role, admin room pages, customer search, booking and reservations, reception page (Thymeleaf templates)|

## Reports

* [Assignment 1: Requirements](Assignment%201.md)
* [Assignment 2: CI/CD](Assignment%202.md)
* [Assignment 3: Docker](Assignment%203.md)
* [Assignment 4: Docker Compose](Assignment%204.md)
* [Assignment 5: Jenkins](Assignment%205.md)
* [User Manual (Final Project)](User%20Manual.md)

## Run the tests

Requirements: Java 21 and Maven.

```bash
cd hotel-app
mvn -B test
```

Without Java or Maven installed, the tests can also run in Docker (PowerShell):

```powershell
docker run --rm -v "${PWD}\hotel-app:/app" -w /app maven:3.9.6-eclipse-temurin-21 mvn -B test
```

## Run the application

Requirements: Docker with Docker Compose.

1. Copy `.env.example` to `.env` and replace the `change-me` passwords.
2. Start the app and the database:

   ```bash
   docker compose up --build -d
   ```

3. Open http://localhost:8080 and sign in.
4. Stop everything:

   ```bash
   docker compose down
   ```

Full guide with all roles: User Manual, section 3.

## Docker Hub

Submission image: `marin971/hotel-app:1.0` (linux/amd64 and linux/arm64)

## How we work

* `main` is protected: every change goes through a branch and a pull request.
* A pull request needs **1 approval** from another team member and a green **`Test hotel-app`** check before it can be merged.
* Force pushes and deleting `main` are blocked, also for admins.
* The author does not merge their own pull request: the reviewer merges.
* Docker images are always built from the merged `main`, so the image and `main` contain the same code.
