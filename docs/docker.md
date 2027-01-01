# Docker commands

The Docker commands used in this project, with their options. Add a command here when we use it for the first time.

Run them from the `hub/` folder, with Docker Desktop started. On Windows, use PowerShell.

## 1. In short

| I want to | Command |
|---|---|
| Check that Docker is running | `docker version` |
| Start the local database | `docker compose up -d --wait` |
| Stop it and keep the data | `docker compose stop postgres` |
| Start it again | `docker compose start postgres` |
| Remove the container and keep the data | `docker compose down` |
| Start again from an empty database | `docker compose down -v`, then `docker compose up -d --wait` |
| List the tables | `docker compose exec postgres psql -U hub -d captureanywhere -c "\dt"` |
| Run an SQL script | `$sql \| docker compose exec -T postgres psql -U hub -d captureanywhere` |
| Build the image of the hub | `docker build -t captureanywhere-hub .` |
| Run it with the limits of Render | see [section 3](#3-the-image-of-the-hub) |
| See the memory it uses | `docker stats --no-stream hub` |

**Words:** an *image* is a package ready to run. A *container* is an image that is running. A *volume* keeps data outside the container.

## 2. The local database

`docker compose` reads [`hub/compose.yml`](../hub/compose.yml).

### `docker compose up -d --wait`

Creates the container, the network and the volume if they do not exist, then starts them.

| Option | Meaning |
|---|---|
| `-d` | Detached: runs in the background, the terminal stays free |
| `--wait` | Waits until PostgreSQL is ready (its `healthcheck`) |

### `stop`, `start`, `down`

| Command | Container | Data |
|---|---|---|
| `docker compose stop postgres` | Stopped, still exists | Kept |
| `docker compose start postgres` | Started again; fails if it was removed | Kept |
| `docker compose down` | Removed | Kept in the volume |
| `docker compose down -v` | Removed | **Deleted** (`-v`: volumes too) |

`postgres` is the name of the service in `compose.yml`.

### `docker compose exec postgres psql -U hub -d captureanywhere -c "\dt"`

Runs a command inside a running container.

| Part | Meaning |
|---|---|
| `exec postgres` | In the `postgres` container |
| `psql` | The PostgreSQL client, already in the container |
| `-U hub` | User |
| `-d captureanywhere` | Database |
| `-c "\dt"` | Runs this command, then leaves. `\dt` lists the tables |

### `$sql | docker compose exec -T postgres psql -U hub -d captureanywhere`

Sends the SQL of the PowerShell variable `$sql` to the database, for example to create local test data.

| Part | Meaning |
|---|---|
| `\|` | Sends the text on the left to the command on the right |
| `-T` | No terminal: needed when the input comes from a pipe |
| `-v key=value` | Optional, at the end: a variable, written `:'key'` in the SQL |

Use fictitious data only (`@example.com`).

## 3. The image of the hub

### `docker build -t captureanywhere-hub .`

Builds an image from [`hub/Dockerfile`](../hub/Dockerfile).

| Part | Meaning |
|---|---|
| `-t captureanywhere-hub` | Tag: the name of the image |
| `.` | The folder sent to Docker, without the files of `.dockerignore` |

Lines marked `CACHED` were not run again: nothing changed up to that line.

### `docker run`

Start the local database first, then:

```
docker run --rm --name hub --memory=512m --memory-swap=512m --network captureanywhere_default -p 8080:8080 -e DATABASE_URL=jdbc:postgresql://postgres:5432/captureanywhere captureanywhere-hub
```

| Option | Meaning |
|---|---|
| `--rm` | Removes the container when it stops |
| `--name hub` | Name of the container, used by `docker stats` |
| `--memory=512m` | Memory limit, the same as Render (ADR-013) |
| `--memory-swap=512m` | Memory and swap together. The same value as `--memory` means no swap |
| `--network captureanywhere_default` | Joins the network created by `docker compose` |
| `-p 8080:8080` | Port of the computer : port of the container |
| `-e NAME=value` | Environment variable |
| `captureanywhere-hub` | The image to run |

Stop it with `Ctrl+C`.

**Never put a real password after `-e`:** it stays in the history of the terminal.

### `docker stats --no-stream hub`

Shows the processor and memory used by the container. Without `--no-stream`, the display is refreshed until `Ctrl+C`.

## 4. Write a Dockerfile

A Dockerfile is a recipe: Docker runs it from top to bottom and gets an image. Ours is [`hub/Dockerfile`](../hub/Dockerfile).

### The instructions we use

| Instruction | Meaning | In our file |
|---|---|---|
| `FROM image` | The image we start from. Always the first instruction | `eclipse-temurin:25-jdk` |
| `FROM image AS name` | The same, and gives a name to this stage | `AS build` |
| `WORKDIR /folder` | The folder of the next instructions; created if missing | `/build`, `/application` |
| `COPY source target` | Copies files from the computer into the image | `COPY src src` |
| `COPY --from=name source target` | Copies files from another stage | `--from=build` |
| `RUN command` | Runs a command **while the image is built** | `./mvnw package` |
| `USER name` | The user for the next instructions and for the application. Without it: administrator (`root`) | `hub` |
| `ENTRYPOINT ["program", "option"]` | The program to run **when the container starts** | `java ... -jar application.jar` |

`.dockerignore` lists the files that are not sent to Docker, for example `target`.

### Good habits

1. **Choose a version** (`25-jre`), never `latest`: the same recipe must give the same image next month.
2. **Copy what changes rarely first.** Docker reuses each result until the first line that changed. We copy `pom.xml`, download the libraries, and only then copy `src`.
3. **No secret in a Dockerfile.** Anyone who has the image can read it. Secrets come from environment variables when the container starts.
4. **Do not run as administrator:** `USER hub`.
5. **Keep the final image small:** only what is needed to run.

### One or several `FROM`?

Each `FROM` starts a new stage from zero. **Only the last stage becomes the image**; the others are thrown away, except the files copied with `COPY --from`.

**One `FROM` is enough** when there is nothing to build: a ready-made application, a script, or static files.

**Several `FROM` are useful in these cases:**

| Case | Example | Used here |
|---|---|---|
| Building needs more tools than running | JDK and Maven to build, JRE to run | Yes |
| Two parts are built with different tools | Node.js builds a web site, Maven builds an API, the last stage takes both results | No: the web apps go to Cloudflare Workers |
| Two images share the same start | `FROM base AS dev` and `FROM base AS production` | No |
| We need one file from an existing image | `COPY --from=<image> <file> <target>`, without a stage of our own | No |

With several stages, `docker build --target build .` stops at the stage named `build`. Useful to look for a problem.

## 5. Other commands

| Command | Use |
|---|---|
| `docker version` | Shows the client and the server. No "Server" part: Docker Desktop is not started |
| `docker pull testcontainers/ryuk:0.14.0` | Downloads an image without running it. Useful when a test waits for a long time on this image |

The tests need no command: Testcontainers starts and removes its own PostgreSQL containers. Ryuk is the container that cleans up after them.

## 6. Good to know

- **`localhost` in a container is the container itself.** From the computer, the database is `localhost:5433`. From another container of the same network, it is `postgres:5432`.
- **Port 5433 already in use:** another project is using it. Stop its container first.
- **After an edit of a migration that is not merged yet,** Flyway refuses to start (`checksum mismatch`): start again from an empty database.
