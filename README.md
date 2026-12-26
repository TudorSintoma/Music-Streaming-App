# SoundWake

A full-stack music discovery app for independent artists. Artists publish albums and name their influences; listeners follow artists, like songs and keep playlists.

**Stack:** Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA, PostgreSQL, React 19

![Discovery page](discovery-page.png)

<details>
<summary>More screenshots</summary>

![Artist page](artist-page.png)
![Album page](album-page.png)

</details>

## Features

- Sign up as an artist or a listener, with role-based access to the API
- Filter artists by genre, debut period and popularity, or look one up by name
- Upload albums with cover art and songs
- Like songs, follow artists, and collect liked songs in a playlist
- Reset a forgotten password by email

Song recommendations are planned but not implemented yet. The app manages music metadata and does not stream audio.

## Running locally

You need Java 21, Node.js 22 and PostgreSQL.

**1. Database**

```sql
CREATE DATABASE soundwake;
```

Tables are created on first start.

**2. Backend** (http://localhost:8080)

```bash
cd my-app/demo_backend
cp .env.example .env      # then set DB_PASSWORD and JWT_SECRET
./mvnw spring-boot:run    # Windows: .\mvnw.cmd spring-boot:run
```

`MAIL_USERNAME` and `MAIL_PASSWORD` are only needed to send password reset emails.

**3. Frontend** (http://localhost:3000)

```bash
cd my-app
npm ci
npm start
```

To use a different backend address, set `REACT_APP_API_URL` before starting.

## Tests

```bash
cd my-app/demo_backend
./mvnw test
```

Tests use an in-memory database, so PostgreSQL is not needed. `SecurityIntegrationTests` runs attacks against the whole application, such as reading another user's playlists or resetting someone else's password.

## Project structure

```
my-app/
├── src/              React frontend
├── public/           Static images
├── demo_backend/     Spring Boot API
│   └── src/main/java/com/tudor/demo/
│       ├── controller/     REST endpoints and ownership checks
│       ├── service/        Business logic
│       ├── repository/     Spring Data JPA repositories
│       ├── specification/  Dynamic filters for artist discovery
│       ├── model/, dto/    Entities and request/response objects
│       ├── config/         Security, CORS, error handling
│       └── utils/          JWT handling, current user lookup
└── backend/          Early Express prototype, not used by the app
```

## Security review

A review of the first version found several vulnerabilities. Each fix below has a test, except the first.

| Problem | Fix |
|---|---|
| Credentials were committed to the repository | Read from environment variables or a git-ignored `.env` file |
| Requesting a password reset returned the reset token, allowing any account to be taken over | The token is only sent by email, and the response is the same for unknown addresses |
| A login token could be obtained by sending just an email address | The account is identified from a verified token |
| User endpoints were public and returned password hashes | Login required, and hashes and emails are left out of user responses |
| Users could change other people's playlists, likes, follows and albums by changing an ID | Ownership is checked on the server |
| An uploaded file's name could point outside the upload folder | Names are generated, and only JPEG, PNG and GIF content is accepted |

### Known limitations

- Login and password reset have no rate limiting.
- Tokens are kept in `localStorage` and stay valid for up to 10 hours, even after a password reset.
- Artists are looked up by full name, which is not guaranteed to be unique.
- Most of the frontend is in one file, `App.js`, and has no automated tests.
