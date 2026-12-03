# Hotel Room Reservation: User Manual

Team: Exchange student

| Student number | Name         |
| -------------- | ------------ |
| 2601764        | Seungheon Sa |
| 2601783        | Marin Wasier |
| 2601760        | Patrick Hein |

- GitLab repository: https://gitlab.com/hotel-guys/Project-hotel-room
- Docker image: `marin971/hotel-app:1.0` (platforms linux/amd64 and linux/arm64)

## 1. Final Project Plan

### 1.1 Decisions

- Web pages with Thymeleaf, served by the same Spring Boot application (one container)
- Sign-in with Spring Security form login, passwords stored as BCrypt hash
- Three roles: `ADMIN`, `CUSTOMER`, `RECEPTIONIST`
- Sign-up always creates a `CUSTOMER`. The admin and the receptionist account are created at the first start from environment variables in `.env`, so nobody can make himself admin
- Data in MariaDB 11.4, started with Docker Compose
- Development on GitHub (branch rule, GitHub Actions, Jenkins), `main` mirrored to GitLab at fixed points (GitLab CI runs there)

### 1.2 Team Split

| Person    | Branch                   | Part                                                              | Reviewer  |
| --------- | ------------------------ | ----------------------------------------------------------------- | --------- |
| Patrick   | `feature-security`       | Sign-up, sign-in, roles, `app_user` table, start pages            | Marin     |
| Patrick   | `gitlab-ci`              | GitLab pipeline for `hotel-app`                                   | Marin     |
| Patrick   | `user-manual`            | This manual                                                       | Marin     |
| Marin     | `feature-reservation-db` | Reservations in the database, customer pages                      | Seungheon |
| Patrick   | `feature-admin-rooms`    | Admin pages for rooms                                             | Marin     |
| Patrick   | `feature-error-page`     | Own error page                                                    | Seungheon |
| Marin     | `feature-reception`      | Reception pages                                                   | Patrick   |
| Seungheon | `user-manual`            | Cross test with the Docker Hub image, manual sections 3.4 and 4.4 | Marin     |
| Marin     | none                     | Multi-arch image `marin971/hotel-app:1.0`                         | Patrick   |

Changed on 30.11.: Patrick built the admin pages because the reception depends on them and time was short.

Changed on 01.12.: Marin built the reception pages. Seungheon did the cross test with the Docker Hub image and wrote sections 3.4 and 4.4.

### 1.3 Timeline

| Date              | Milestone                                              | Status                                    |
| ----------------- | ------------------------------------------------------ | ----------------------------------------- |
| Thu 26.11.        | Plan, sign-in and roles merged, GitLab pipeline green  | done                                      |
| Sat 28.11.        | Admin rooms PR                                         | late, merged on 30.11.                    |
| Sun 29.11.        | Reservation DB and customer pages PR                   | done on 30.11.                            |
| Mon 30.11.        | Reception PR                                           | late, merged on 01.12.                    |
| Tue 01.12., 18:00 | Feature freeze, only bug fixes after this              | done                                      |
| Wed 02.12.        | Cross test with fresh database, image 1.0, manual done | cross test and image 1.0 done (section 6) |
| Thu 03.12.        | Submission on Moodle                                   | planned, submitted by Patrick             |

### 1.4 Rules

- Own branch from `main`, pull request with description, CI green, review before merge, no force push
- No passwords or tokens in the repo, only `.env.example`

## 2. Project Specification Report

### 2.1 General Idea

A web application for a hotel. Customers book rooms online, the receptionist manages the bookings and the administrator manages the rooms. Each role sees only its own pages.

### 2.2 Purpose

- Replace bookings by phone or on paper with one system
- No double booking of a room
- Every reservation and every room is stored in a database, so the data stays after a restart

### 2.3 Users and Roles

| Role           | How the account is created                    | Start page   |
| -------------- | --------------------------------------------- | ------------ |
| `CUSTOMER`     | Sign-up page `/signup`                        | `/customer`  |
| `RECEPTIONIST` | Start account from `.env` (`APP_RECEPTION_*`) | `/reception` |
| `ADMIN`        | Start account from `.env` (`APP_ADMIN_*`)     | `/admin`     |

After sign-in, `/` sends each user to the start page of his role. A user who opens a page of another role gets `403 Forbidden`.

### 2.4 Functional Requirements

| ID    | Requirement                                                                                                           | Role         | Status                        |
| ----- | --------------------------------------------------------------------------------------------------------------------- | ------------ | ----------------------------- |
| FR-01 | A visitor creates an account with username and password on `/signup`. The new account always has the role `CUSTOMER`  | Customer     | done (#66)                    |
| FR-02 | A user signs in on `/login` and signs out with `/logout`                                                              | All          | done (#66)                    |
| FR-03 | Pages under `/admin/**` only for `ADMIN`, `/reception/**` only for `RECEPTIONIST`, `/customer/**` only for `CUSTOMER` | All          | done (#66)                    |
| FR-04 | The admin adds a room with `roomNumber`, `capacity` and `pricePerNight`                                               | Admin        | done (#72)                    |
| FR-05 | The admin views the list of all rooms                                                                                 | Admin        | done (#72)                    |
| FR-06 | The admin updates `capacity` and `pricePerNight` of a room                                                            | Admin        | done (#72, capacity rule #79) |
| FR-07 | The admin deletes a room that has no reservations                                                                     | Admin        | done (#72)                    |
| FR-08 | The customer searches free rooms by check-in date, check-out date and number of guests                                | Customer     | done (#68)                    |
| FR-09 | The customer reserves a free room for a check-in and check-out date                                                   | Customer     | done (#68)                    |
| FR-10 | The customer sees a list of his own reservations                                                                      | Customer     | done (#68)                    |
| FR-11 | The customer cancels his own reservation or changes its dates                                                         | Customer     | done (#68)                    |
| FR-12 | The receptionist sees all reservations of all customers                                                               | Receptionist | done (#77)                    |
| FR-13 | The receptionist changes the dates and the status of a reservation                                                    | Receptionist | done (#77)                    |
| FR-14 | A reservation is blocked if check-out is not after check-in or if the room is already booked in this period           | System       | done (#68)                    |

### 2.5 Non-Functional Requirements

| ID     | Requirement                                                                                                             | Status     |
| ------ | ----------------------------------------------------------------------------------------------------------------------- | ---------- |
| NFR-01 | Passwords are stored only as BCrypt hash in `app_user.passwordHash`                                                     | done (#66) |
| NFR-02 | All data in MariaDB, the volume `hotel-db-data` keeps it after `docker compose down`                                    | done       |
| NFR-03 | The database has no open port, only `hotel-app` reaches it inside `hotel-net`                                           | done       |
| NFR-04 | Every push runs the tests in GitHub Actions and GitLab CI, every PR needs a review                                      | done       |
| NFR-05 | The application starts with one command: `docker compose up`                                                            | done       |
| NFR-06 | Errors in the browser show an own error page (403, 404, other) without internal details, the REST API answers with JSON | done (#73) |

### 2.6 Data Model

| Table         | Primary key                 | Fields                                                                                                     | Relation                                                         |
| ------------- | --------------------------- | ---------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------- |
| `room`        | `roomNumber`                | `capacity`, `pricePerNight`                                                                                |                                                                  |
| `app_user`    | `userId` (generated)        | `username` (unique), `passwordHash`, `role`                                                                |                                                                  |
| `reservation` | `reservationId` (generated) | `room_number` (to `room`), `customer_id` (to `app_user.userId`), `checkIn`, `checkOut`, `guests`, `status` | many reservations to one room, many reservations to one customer |

Reservation status: `PENDING`, `CONFIRMED`, `CANCELLED`. A new booking starts as `PENDING`.

A room cannot be deleted while it has reservations (also cancelled ones), so a reservation never points to a missing room.

![Table app_user in MariaDB: one account per role, password stored only as BCrypt hash ($2a$10$...)](Images/fp_patrick_07_db_users.png)

### 2.7 Architecture

- Browser sends HTTP requests to the Spring Boot application (port 8080)
- Spring Security checks the sign-in and the role before a controller runs
- Controllers render Thymeleaf pages, repositories (Spring Data JPA) read and write MariaDB
- Docker Compose starts two containers, `mariadb` and `hotel-app`, in the network `hotel-net`

```mermaid
flowchart LR
  B[Browser] -->|HTTP, port 8080| S
  subgraph net [Docker Compose network hotel-net]
    S[hotel-app: Spring Boot<br/>Spring Security, Controllers,<br/>Thymeleaf, Spring Data JPA] -->|JDBC, port 3306| D[(mariadb: MariaDB 11.4)]
  end
  D --- V[(volume hotel-db-data)]
```

## 3. Installation and Start

### 3.1 Requirements

- Docker Desktop (Windows or macOS) or Docker Engine with Compose v2
- Git
- Port 8080 free on the computer

### 3.2 Get the code

```
git clone https://gitlab.com/hotel-guys/Project-hotel-room.git
cd Project-hotel-room
```

### 3.3 Create the .env file

The passwords are not in the repository. Copy the template and replace every value:

```
cp .env.example .env
```

(Windows PowerShell: `Copy-Item .env.example .env`)

| Variable                                           | Meaning                                          |
| -------------------------------------------------- | ------------------------------------------------ |
| `MARIADB_ROOT_PASSWORD`                            | Password of the database root user               |
| `MARIADB_DATABASE`                                 | Name of the database                             |
| `MARIADB_USER`, `MARIADB_PASSWORD`                 | Database user of the application                 |
| `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`         | Admin account, created at the first start        |
| `APP_RECEPTION_USERNAME`, `APP_RECEPTION_PASSWORD` | Receptionist account, created at the first start |

- Passwords of the start accounts need at least 8 characters
- `.env` is in `.gitignore` and is never committed

### 3.4 Start

```
docker compose up --build -d
```

- Compose starts two containers in the project `hotel-compose`: `mariadb` (MariaDB 11.4) and `hotel-app` (Spring Boot)
- `hotel-app` waits until the healthcheck of the database is green
- Open http://localhost:8080 and sign in, or create a customer account on the sign-up page

Check that both containers run:

```
docker compose ps
```

#### Variant: start with the Docker Hub image

The submission image is on Docker Hub, so the app can also start without building it:

```
docker compose pull hotel-app
docker compose up -d --no-build
```

`--no-build` starts the downloaded image instead of building `hotel-app/`. The `.env` file from 3.3 is still needed.

Check that the image comes from Docker Hub (the answer shows its Docker Hub digest):

```
docker image inspect marin971/hotel-app:1.0 --format "{{index .RepoDigests 0}}"
```

![Started with the Docker Hub image](Images/fp_dockerhub_01_run.png)

### 3.5 Stop

| Command                  | Effect                                                                         |
| ------------------------ | ------------------------------------------------------------------------------ |
| `docker compose down`    | Stops and removes the containers, the data stays in the volume `hotel-db-data` |
| `docker compose down -v` | Also deletes the volume, all rooms, users and reservations are gone            |

### 3.6 Troubleshooting

- **App restarts with "Access denied for user":** the volume was created with other database passwords than the ones now in `.env`. Fix: `docker compose down -v`, then start again (deletes all data).
- **New password for a start account has no effect:** start accounts are only created if the username does not exist yet. Delete the account in `app_user` or reset the volume.
- **Port 8080 is already in use:** stop the other program, or change the left side of `"8080:8080"` in `docker-compose.yml`.

## 4. Usage per Role

### 4.1 Sign-up and Sign-in

![Sign-in page /login](Images/fp_patrick_01_login.png)

![Sign-up with a password shorter than 8 characters shows an error message](Images/fp_patrick_02_signup_error.png)

![After sign-in a customer lands on /customer](Images/fp_patrick_03_customer_start.png)

![A customer who opens /admin gets 403 Forbidden](Images/fp_patrick_04_forbidden.png)

![Start page of the admin /admin](Images/fp_patrick_05_admin_start.png)

![Start page of the receptionist /reception](Images/fp_patrick_06_reception_start.png)

### 4.2 Customer

A new account is always a customer. After sign-in the customer lands on `/customer` and has two pages: "Search rooms" and "My reservations". A customer only sees and changes his own reservations.

- Search rooms: enter check-in, check-out and the number of guests, then "Search". The list shows only rooms that are big enough and free in the whole period, cheapest first, with the price per night and the total price. Check-in in the past or check-out not after check-in is rejected with a message.
- Book: "Book" in the row of a room. The reservation is saved with the status `PENDING` until the reception confirms it. The room no longer appears in a search for the same nights, so a room cannot be booked twice.
- My reservations: all own reservations with room, dates, nights, total price and status.
- Change dates: new check-in and check-out in the row, then "Change dates". The same room must be free for the new dates, otherwise the old dates stay and a message is shown.
- Cancel: "Cancel" in the row. The status becomes `CANCELLED` and the room is free again for other customers. A cancelled reservation cannot be changed.

![Search for 2 guests: only free rooms that are big enough, with the total price](Images/fp_customer_01_search.png)

![After "Book": room 102 is booked with the status PENDING](Images/fp_customer_02_booked.png)

![Room 102 moved by one day, room 201 cancelled](Images/fp_customer_03_changed_cancelled.png)

### 4.3 Administrator

The admin signs in and lands on `/admin`. The page shows all rooms in a table and a form to add a room.

- Add a room: enter room number, capacity and price per night, then "Add room". A room number that already exists is rejected with a message.
- Change a room: change capacity or price in the row and click "Save". The room number cannot be changed. The capacity cannot be lower than the guests of an active reservation.
- Delete a room: "Delete" in the row. A room with reservations cannot be deleted, the page shows a message instead.

![Room 103 added](Images/fp_admin_01.png)

![Room number already exists](Images/fp_admin_02.png)

![Price of room 103 changed](Images/fp_admin_03.png)

![Room 101 has reservations and cannot be deleted](Images/fp_admin_04.png)

![Room 103 deleted](Images/fp_admin_05.png)

![Capacity lower than the guests of a reservation](Images/fp_admin_06_capacity.png)

### 4.4 Receptionist

The receptionist lands on `/reception`, which lists the reservations of all customers, earliest check-in first.

- Confirm or cancel: choose `CONFIRMED` or `CANCELLED` in the row and click "Save". A cancelled reservation can only be opened again if the room is still free.
- Change dates: enter the new dates in the row and click "Change dates". If the room is not free for the new dates, the old dates stay and a message is shown. A cancelled reservation cannot be changed.

![All reservations](Images/fp_reception_01_list.png)

![Reservation confirmed](Images/fp_reception_02_confirmed.png)

![Room not free for the new dates](Images/fp_reception_03_dates_error.png)

![Dates changed](Images/fp_reception_04_dates_changed.png)

### 4.5 Error Pages

The application shows its own error page. It shows only the status and a fixed text.

![404 for an unknown URL](Images/fp_error_01_404.png)

![403 when an admin opens /customer](Images/fp_error_02_403.png)

## 5. CI/CD and Docker

- GitHub Actions: `hotel-app CI` runs `mvn -B test` on every push and PR
- GitLab CI: stages build, test (JUnit report) and package (JAR)

![GitLab pipeline with the stages build, test and package](Images/fp_patrick_08_gitlab_pipeline.png)

![GitLab tab Tests with 48 passed tests](Images/fp_patrick_09_gitlab_tests.png)

- Jenkins: runs in a Docker container (port 9000) and runs the `Jenkinsfile` after every change on `main`: build, test, Docker image, integration test with Docker Compose, optional push to Docker Hub. Details in Assignment 5.
- Docker Hub: the submission image `marin971/hotel-app:1.0` was built from `main` after the last fix (#79) for linux/amd64 and linux/arm64, so it runs on Windows and Linux PCs and on Macs with Apple Silicon.

## 6. Limits

- Not built from the Assignment 1 requirements: online payment, housekeeping list, monitoring, confirmation email, password reset
- A room with only cancelled reservations cannot be deleted either
- The room number of an existing room cannot be changed
- Success and error messages look the same (no colors)
- Cross test on 02.12. with a fresh database and the Docker Hub image: all functions worked as described in section 4. The capacity problem found in the review of #72 was fixed afterwards (#79).
