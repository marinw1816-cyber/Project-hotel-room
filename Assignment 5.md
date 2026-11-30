Team: Exchange student
2601764 Seungheon, Sa
2601783 Wasier, Marin
2601760 Hein, Patrick

# Assignment 5 (Jenkins): Report

Status: done (30.11.2026). Steps 1, 2 and 3 are merged on `main` and tested on Mac and Windows. Part 1 to 4 is what we built, part 5 and the own parts show what we actually did and tested.

## 1. Application, Jenkins and Jenkinsfile
- Application: the same `hotel-app` as in Assignment 4 (Spring Boot, Java 21, Maven, MariaDB, room API under `/api/rooms`, tests with H2: 51 during step 1 and 2; after the login and reservation features of the final project 41 on 30.11.).
- Jenkins runs as a Docker container on each of our laptops (Patrick: Mac with Apple chip, Marin and Seungheon: Windows).
- The Jenkins image is built from `jenkins/Dockerfile`: the official `jenkins/jenkins:lts` plus Docker CLI and Docker Compose, like option 2 in the course ("Adding Docker inside Jenkins").
- The pipeline is in `Jenkinsfile` in the root of the repo. Jenkins reads it from GitHub ("Pipeline script from SCM"), so the pipeline is versioned in Git like the code.
- Jenkins job: `hotel-app-pipeline`, repository `https://github.com/marinw1816-cyber/Project-hotel-room.git`, branch `*/main` (during a review the branch of the PR), Script Path `Jenkinsfile`. The repo is public, so no Git credentials are needed.

## 2. Who does what
| Step | Person | Task | Branch | Reviewer (merges) |
|---|---|---|---|---|
| 1 | Patrick | Jenkins image with Docker CLI, Jenkins container, Jenkinsfile with Checkout, Build, Test | `feature-jenkins` | Marin |
| 2 | Marin | CD part: stages Docker Build and optional Docker Push with Jenkins credentials | `jenkins-docker-image` | Patrick |
| 3 | Seungheon | Integration test with Docker Compose, proof "red and green" | `jenkins-compose-test` | Patrick |
| 4 | Patrick | Report | `report-jenkins` | Marin |

Plan vs. reality:
- First plan: Seungheon reviews step 1, Marin reviews step 3. To save time we changed it on 23.11.: Marin reviewed step 1, because he needed his own Jenkins for step 2 anyway.
- Step 1: PR #63, Marin tested it on his own Jenkins (Windows), approved and merged it on 24.11.
- Step 2: PR #64, Patrick tested it on his own Jenkins (Mac), approved and merged it on 24.11.
- Step 3: PR #71, opened on 29.11. after my red and green builds on my own Jenkins (Windows). Patrick updated the branch with `main` and merged it on 30.11. He tested it afterwards on his own Jenkins (Mac): build #14 on `main` green, Integration Test included. So this time the reviewer's test came after the merge, not before (see part 7).

## 3. Our Jenkinsfile
Declarative pipeline (`pipeline`, `agent`, `options`, `parameters`, `environment`, `triggers`, `stages`, `post`), like in the course.

- `agent any`: the pipeline runs on our Jenkins.
- `options`: `skipDefaultCheckout(true)`, because we do the checkout in our own stage, so it is visible in the stage view. `buildDiscarder` keeps the last 10 builds.
- `parameters`: `PUSH_IMAGE` (default false) and `DOCKERHUB_REPO` (default `marin971/hotel-app`). You see them under "Build with Parameters".
- `environment`: `IMAGE_NAME = hotel-app`, `IMAGE_TAG` = Jenkins build number, so every build has its own image.
- `triggers`: `pollSCM('H/5 * * * *')`. Jenkins checks GitHub about every 5 minutes and starts a build when there is a new commit.
- Stages:
  - **Checkout**: `checkout scm` gets the code from the repo and branch of the job.
  - **Build**: `mvn -B clean compile` in the folder `hotel-app`.
  - **Test**: `mvn -B test`, then `junit` in `post { always }` saves the test results in Jenkins (also when a test fails).
  - Build and Test run in a Docker agent `maven:3.9.6-eclipse-temurin-21` with `reuseNode true` (same workspace). The Maven repository is in the workspace (`-Dmaven.repo.local=$WORKSPACE/.m2/repository`), because the user `jenkins` can't write to `/root`.
  - **Docker Build**: `docker.build("hotel-app:<build number>", 'hotel-app')` from the Docker Pipeline plugin, uses `hotel-app/Dockerfile`. Then the same image also gets the tag `latest`.
  - **Docker Push**: only when `PUSH_IMAGE` is ticked (`when`). User and access token come from the Jenkins credentials `dockerhub` with `withCredentials`, login with `--password-stdin`, push of the build number tag and `latest`, `docker logout` in `post`.
  - **Integration Test**: starts the image of this build (`hotel-app:<build number>`) together with MariaDB and tests the room API. The stage is before Docker Push, so only a tested image can be pushed.
    - The stage sets `COMPOSE_PROJECT_NAME = hotel-ci` and `COMPOSE_FILE = docker-compose.yml:docker-compose.ci.yml`. The override file uses the image of this build and removes the ports, so our local stack `hotel-compose` and port 8080 stay untouched.
    - The passwords for the test database and the two start accounts are new random values in every build. Jenkins writes them into `ci.env` in the workspace after `set +x`, so they are not in Git and not in the log.
    - `docker compose up -d --no-build` starts MariaDB first, the app starts after the healthcheck.
    - The test script `jenkins/integration-test.sh` runs in a `curlimages/curl` container in the network `hotel-ci_hotel-net` and calls the app as `hotel-app:8080`. It waits until `/actuator/health` is UP.
    - 11 calls: 401 without login, 403 for the receptionist, then the 9 calls of `test-compose.ps1` from Assignment 4 as admin with HTTP Basic. One wrong status code ends the script with exit code 1, and the stage is red.
    - `post`: on failure the last 50 lines of the app log. In `cleanup` always `down -v` for containers, network and test database, and `rm -f ci.env`.
- `post`: message for success or failure.

## 4. How to start Jenkins
In the root of the repo (Docker Desktop running):
```
docker build -t myjenkins-docker:latest jenkins
docker run -d -p 9000:8080 -p 50000:50000 --name jenkins --group-add 0 --restart unless-stopped -v jenkins_home:/var/jenkins_home -v /var/run/docker.sock:/var/run/docker.sock myjenkins-docker:latest
docker exec jenkins docker ps
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```
- Port 9000 for Jenkins, because 8080 is our app.
- `jenkins_home` volume: jobs, plugins, users and build history stay when the container is removed.
- `/var/run/docker.sock`: Jenkins uses the Docker engine of the laptop, so it can start the Maven container and build our app image.
- `--group-add 0` and `--restart unless-stopped`: not in the course, see part 6.
- Then in the browser `http://localhost:9000`: unlock with the password (not shown here), "Install suggested plugins", own admin user, plugin "Docker Pipeline", new item `hotel-app-pipeline` as Pipeline with "Pipeline script from SCM".

## 5. Testing (screenshots)
Times in Jenkins are UTC (Finland is UTC+2), because the container has no time zone set.

### Step 1 (Patrick, Mac, 23.11.)
![Building the Jenkins image with Docker CLI and Docker Compose](Images/a5_patrick_01_build.png)
![First try: permission denied on the Docker socket for the user jenkins, socket belongs to group 0](Images/a5_patrick_02_permission_denied.png)
![Container started again with --group-add 0: jenkins is in group 0, docker ps works inside Jenkins](Images/a5_patrick_03_group_add.png)
![Setup wizard: installing the suggested plugins](Images/a5_patrick_05_plugins.png)
![Docker Pipeline plugin installed](Images/a5_patrick_06_docker_pipeline.png)
![Job hotel-app-pipeline: Pipeline script from SCM, GitHub repo, branch feature-jenkins, Script Path Jenkinsfile](Images/a5_patrick_07_job_config.png)
![Build #1: Checkout, Build, Test and Post Actions green](Images/a5_patrick_08_stage_view.png)
![Console of build #1: Tests run 51, BUILD SUCCESS, Maven container stopped and removed, Finished: SUCCESS](Images/a5_patrick_09_console.png)
![Test result: 51 tests in 7 packages, all passing](Images/a5_patrick_10_test_result.png)
![Trigger "Poll SCM" with H/5 * * * * comes from the Jenkinsfile, not set by hand](Images/a5_patrick_11_poll_scm.png)
![PR #63 with my description, merged by Marin after his approve and his test on Windows](Images/a5_patrick_12_pr63.png)

Marin's test of step 1 on Windows (review of PR #63):
![docker ps inside Jenkins works on Windows too](Images/a5_marin_docker_ps_in_jenkins.png)
![Build #1 on Marin's Jenkins: all stages green](Images/a5_marin_pipeline_green.png)
![51 tests passing](Images/a5_marin_test_result_51.png)

### Step 2 (Marin, Windows)
![Build #2: Docker Build green, Docker Push skipped (PUSH_IMAGE false)](Images/a5_marin_pipeline_docker_build.png)
![hotel-app:2 and hotel-app:latest with the same image ID](Images/a5_marin_image_ls.png)
![Build #3 with PUSH_IMAGE ticked: Docker Push green](Images/a5_marin_pipeline_docker_push.png)
![Docker Hub: marin971/hotel-app with tags 3 and latest, same digest](Images/a5_marin_dockerhub_tags.png)

My review of step 2 (Patrick, Mac, 24.11.):
![Build #2 on branch jenkins-docker-image: Docker Build green, Docker Push skipped](Images/a5_patrick_13_stage_view_docker.png)
![docker image ls in the console: hotel-app:2 and latest have the same ID, push skipped](Images/a5_patrick_14_docker_images.png)
![My approve on PR #64 and the merge](Images/a5_patrick_15_pr64_review.png)

After both merges, build #3 on main (Patrick, Mac, 24.11.):
![Console: Jenkinsfile obtained from Git, checkout of main 24a3a72, Maven container starts](Images/a5_patrick_16_build_main_checkout.png)
![Console: image hotel-app:3, push skipped, Finished: SUCCESS](Images/a5_patrick_17_build_main_result.png)

### Step 3 (Seungheon, Windows, 29.11.)
![Build #1 on main before my change: all stages green](Images/a5_seungheon_01_main_green.png)
![Build #2 with the first version of the test: Integration Test red, Docker Push skipped](Images/a5_seungheon_02_red_stages.png)
![Console of build #2: app UP, but all 9 calls get 401, because the API needs the admin login](Images/a5_seungheon_03_red_console_401.png)
![Git Polling Log after my new commit: Jenkins only checked main, so no build started](Images/a5_seungheon_04_polling_log.png)
![Build #2 red and build #3 green after the admin login was added](Images/a5_seungheon_05_red_green_stages.png)
![Console of build #3: 11 of 11 calls OK, All tests passed](Images/a5_seungheon_06_green_console.png)
![After the build no hotel-ci container and no volume is left](Images/a5_seungheon_07_cleanup.png)

Patrick's test after the merge (Mac, 30.11.):
![Build #14 on main: Checkout, Build, Test, Docker Build and Integration Test green, Docker Push skipped](Images/a5_patrick_19_main_integration_stages.png)
![Test result of build #14: 41 tests in 6 packages, all passing](Images/a5_patrick_20_main_test_result.png)

Console of build #14, Integration Test (shortened: some columns and the response bodies removed):
```
+ docker compose --env-file ci.env ps
hotel-ci-hotel-app-1   hotel-app:14   Up 1 second              8080/tcp
hotel-ci-mariadb-1     mariadb:11.4   Up 6 seconds (healthy)   3306/tcp
Health: UP
OK   GET rooms without login -> 401 (expected 401)
OK   GET rooms as receptionist -> 403 (expected 403)
OK   POST room 201 -> 201 (expected 201)
OK   POST room 201 again -> 409 (expected 409)
OK   POST capacity 0 -> 400 (expected 400)
OK   PUT room 201 -> 200 (expected 200)
OK   GET all rooms -> 200 (expected 200)
OK   GET room 201 -> 200 (expected 200)
OK   GET room 999 -> 404 (expected 404)
OK   DELETE room 201 -> 204 (expected 204)
OK   GET room 201 after DELETE -> 404 (expected 404)
All tests passed
+ docker compose --env-file ci.env down -v
 Volume hotel-ci_hotel-db-data Removed
 Network hotel-ci_hotel-net Removed
```
Check on the Mac after the build: no `hotel-ci` container or volume left, our local volume `hotel-compose_hotel-db-data` is still there.

### Automatic build after a merge
![Build #4 on Patrick's Jenkins: started by an SCM change after Marin merged the report PR #65, revision 91e6f6d on main](Images/a5_patrick_18_poll_scm_build.png)

- Nobody clicked "Build Now": Poll SCM found the new commit on `main` and started the build by itself.
- A real red build: after the merge of PR #66 (login with Spring Security, final project) build #5 also started by itself and was red in the stage Build: `Could not resolve dependencies ... spring-security-core ... Connect to repo.maven.apache.org:443 ... Connect timed out`. So Maven couldn't download the new libraries, it was the network, not our code. The next manual build was red again, build #7 was green. After that the libraries are in the Maven cache in the workspace.

## 6. Differences from the course and problems
- **Java 21 instead of 17:** the course uses `maven:3.9.5-eclipse-temurin-17`, our app needs Java 21, so we use `maven:3.9.6-eclipse-temurin-21` (the same image as in our Dockerfile).
- **App in a subfolder:** Maven runs in `hotel-app`, the JUnit path is `hotel-app/target/surefire-reports/*.xml`.
- **Docker Compose on the Mac:** the course downloads `docker-compose-linux-x86_64`. That doesn't run on the Apple chip, so the Dockerfile chooses the file with `uname -m` (`aarch64` or `x86_64`).
- **Poll SCM instead of a webhook:** the course shows "Build periodically" and the GitHub webhook. A webhook from GitHub can't reach Jenkins on `localhost`, so we use Poll SCM. It is in the Jenkinsfile, not only in the job settings.
- **Credentials ID:** the course uses `docker-hub-creds`, we use `dockerhub`. Same idea: the token is only in the Jenkins credentials store, not in Git.
- **Socket permission:** the course tests Docker inside Jenkins with `docker exec -u root`. The pipeline runs as user `jenkins`, and for him we got "permission denied". The socket belongs to group 0 with read and write rights, so `--group-add 0` fixed it. Marin and Seungheon use the same `docker run` command on Windows.
- **Jenkins stopped after a restart:** after the plugin install Jenkins restarted itself and the container stayed "Exited (5)". Jenkins in Docker needs a restart policy, so we added `--restart unless-stopped` (`docker update` for the existing container).
- **Poll SCM after changing the branch:** after the merges we changed the job from the PR branch to `*/main`, but no build started. The polling log showed that Jenkins still compared with the last built branch (`jenkins-docker-image`, already deleted). After one manual build on `main` the polling uses `main`.
- **Integration test inside Jenkins:** Jenkins uses the Docker engine of the laptop, so `localhost:8080` inside the Jenkins container is not our app, and a folder of the workspace can't be mounted into another container. So curl runs in its own container in the network of the test stack and gets the script through stdin.
- **Poll SCM after a red build:** after my red build #2 I pushed the fix, but no build started. The polling log showed that Jenkins only checked `main`, the branch of build #1. It seems to use the branch of the last successful build, the same problem Patrick had. After one manual build #3 on my branch the polling used my branch, and my next push started build #4 automatically.
- **Not in the report:** the unlock page with the initial admin password. The password is only in the container and not shown here.

## 7. Rules
- Own branch from `main`, PR with a description, CI (`Test hotel-app`) has to be green.
- The reviewer runs the branch on his own Jenkins before he approves. The author doesn't merge his own PR. Exception: PR #71 was merged before Patrick's own Jenkins run, his test on `main` came right after (build #14 green).
- No passwords or tokens in the Jenkinsfile, the repo or the report. Docker Hub token only in the Jenkins credentials.
- The integration test uses its own Compose project name, so it never touches our local stack `hotel-compose`.

## Own part: Patrick
Role: step 1, review of Marin's step 2, review of Seungheon's step 3, report.

- **Jenkins image (PR #63):** I wrote `jenkins/Dockerfile` like option 2 in the course, but the Compose download uses `uname -m`, because my Mac has an Apple chip. Build and run like in part 4.
- **Docker inside Jenkins:** my first `docker exec jenkins docker ps` failed with "permission denied". I checked the socket (`ls -ln`: owner 0, group 0, `rw` for the group) and the user (`id`: only group 1000). With `--group-add 0` it worked. I tested without `-u root` on purpose, because the pipeline runs as `jenkins`.
- **Jenkinsfile:** Checkout, Build and Test, Maven in a Docker agent with Java 21, `junit` in `post`, Poll SCM in the file. Build #1 on `feature-jenkins` was green, 51 tests.
- **Problems:** the container stopped after the plugin restart (fixed with `--restart unless-stopped`), and Poll SCM didn't start a build after I changed the job to `main` (fixed with one manual build, see part 6).
- **Review of step 2 (PR #64):** I changed my job to `*/jenkins-docker-image` and ran it: build #2 green, `hotel-app:2` and `latest` with the same image ID, push skipped. I checked that no secret is in the Jenkinsfile (`withCredentials`, `--password-stdin`, script in single quotes). In the review I asked Marin to run the push once and mentioned the credentials ID. Then I approved and merged.
- After both merges build #3 on `main` (`24a3a72`) was green and created `hotel-app:3`.
- **Poll SCM proof:** after Marin merged the report PR #65, my Jenkins started build #4 by itself ("started by an SCM change").
- **Step 3 (PR #71):** I updated Seungheon's branch with `main` and merged it. I should have run it on my Jenkins first, I did it right after the merge: build #14 on `main` green, 11 of 11 calls OK, nothing of `hotel-ci` left, our local stack not touched.
- **Report:** structure, parts 1 to 4, 6 and 7, and the final status.

## Own part: Marin
Role: Jenkins on Windows, review of step 1, step 2 (CD part: Docker Build and Docker Push).

- **My Jenkins (Windows):** I used the same `docker build` and `docker run` commands as in part 4, with `--group-add 0` already in it. `docker exec jenkins docker ps` worked at the first try, so I didn't get the "permission denied" from Patrick. Then setup wizard, suggested plugins, plugin "Docker Pipeline" and the job `hotel-app-pipeline`.
- **Review of step 1 (PR #63):** I set the branch of my job to `*/feature-jenkins` and ran it. Build #1 was green with 51 tests. Then I approved and merged it on 24.11.
- **Step 2, Jenkinsfile (PR #64):** branch `jenkins-docker-image` from `main`. I added:
  - `parameters`: `PUSH_IMAGE` (default false), so the pipeline also works without Docker Hub credentials, and `DOCKERHUB_REPO` (default `marin971/hotel-app`).
  - `environment`: `IMAGE_NAME` and `IMAGE_TAG` = build number, so we know which build made which image.
  - Stage **Docker Build**: `docker.build` from the Docker Pipeline plugin with `hotel-app/Dockerfile`, then the tag `latest` on the same image.
  - Stage **Docker Push**: only with `when { expression { params.PUSH_IMAGE } }`. `withCredentials` gives the user and the token from the Jenkins credentials `dockerhub`, login with `--password-stdin`, push of both tags, `docker logout` in `post { always }`.
- **Test of step 2:** build #2 on `*/jenkins-docker-image`: Checkout, Build, Test and Docker Build green, Docker Push skipped. `docker exec jenkins docker image ls hotel-app` showed `hotel-app:2` and `hotel-app:latest` with the same image ID (`5ea99bff6517`), so it is one image with two names.
- **Push to Docker Hub (26.11.):** I created a Docker Hub access token (Read & Write) and saved it in Jenkins as credentials of the type "Username with password" with the ID `dockerhub`. Then I set the job back to `*/main` and used "Build with Parameters" with `PUSH_IMAGE` ticked. Build #3 was green, Docker Push included. On Docker Hub, `marin971/hotel-app` has the tags `3` and `latest` with the same digest (`d1572a2b7538`). In the console the token is shown as `****`.
- **What I saw:**
  - The parameters are only visible ("Build with Parameters") after the first build with the new Jenkinsfile.
  - Docker Build took 36 s in build #2 but only 2 s in build #3, because Docker reused the layers from the cache.
  - The first push took almost 3 minutes, because all the layers were uploaded (161.58 MB compressed on Docker Hub, 580 MB local).
- **Why a token and not my password:** the token only has the rights it needs, and I can delete it on Docker Hub without changing my password. It is only in the Jenkins credentials store, not in Git and not in this report.
## Own part: Seungheon
Role: step 3, integration test with Docker Compose in Jenkins, proof red and green.

- **My Jenkins (Windows):** same `docker build` and `docker run` commands as in part 4. `docker exec jenkins docker ps` worked at the first try. Then setup wizard, suggested plugins, "Docker Pipeline" and the job `hotel-app-pipeline`. Build #1 on `main` was green, so my Jenkins worked before my change.
- **Step 3 (PR #71):** branch `jenkins-compose-test` from `main`. New stage Integration Test in the Jenkinsfile, the override file `docker-compose.ci.yml`, the test script `jenkins/integration-test.sh` and `.gitattributes`.
- **Red:** the first version of the script had the same 9 calls as my `test-compose.ps1` from Assignment 4, without login. In build #2 the app was UP, but all 9 calls got 401. Since PR #66 the API needs the admin login. Integration Test was red and Docker Push was skipped, so this image would not have been pushed.
- **Green:** I added the admin login with HTTP Basic and two checks for the roles: 401 without login and 403 for the receptionist. Build #3 was green with 11 of 11 calls OK.
- **Cleanup:** after the build `docker ps -a` and `docker volume ls` with the filter `hotel-ci` were empty, so the test leaves nothing on the laptop.
- **Poll SCM:** the fix didn't start a build, because Jenkins still polled `main` (see part 6). After the manual build #3 my next push started build #4 automatically.
- **What I learned:** the test from Assignment 4 didn't fit the API anymore after the security change. It only ran by hand, so this was not visible. In Jenkins it runs in every build, so such a change shows up at once.
