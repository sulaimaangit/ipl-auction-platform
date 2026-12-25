# BidPavilion

BidPavilion is a web-based cricket auction simulator, inspired by the Indian Premier League (IPL) player
auction. Teams bid on players in real time, budgets are enforced, and every auction is kept in the history.

- `springapp`: backend (Java, Spring Boot, PostgreSQL)
- `angularapp`: website (Angular)

## Running it

You need Java 17 or newer, Node.js 22, 24 or 26, and PostgreSQL. The commands are for PowerShell.

1. Create an empty database called `auctiondb`, in pgAdmin or with:

   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\createdb.exe" -U postgres auctiondb
   ```

2. Copy `springapp\.env.example` to `springapp\.env`. Fill in `DB_PASSWORD` (your PostgreSQL password) and
   `ADMIN_PASSWORD` (a new password for the app's first admin account). Git ignores `.env`.

3. Start the backend. It creates its own tables and listens on port 8090.

   ```powershell
   cd springapp
   .\mvnw spring-boot:run
   ```

4. In a second terminal, start the website and open http://localhost:4200.

   ```powershell
   cd angularapp
   npm install
   npm start
   ```

## Running it with Docker

This needs only Docker Desktop and PostgreSQL, not Java or Node.js. Do steps 1 and 2 above first, then from the
project folder:

```powershell
docker compose up -d --build
```

Open http://localhost:8100. Run the same command again after changing the code.

| Container                | What it is                                                              | Address               |
| ------------------------ | ----------------------------------------------------------------------- | --------------------- |
| `bidpavilion-frontend-1` | The website (nginx); it also passes `/api` requests on to the backend   | http://localhost:8100 |
| `bidpavilion-backend-1`  | The whole backend, as one application                                   | Only inside Docker    |

Both use the PostgreSQL on your computer and the settings in `springapp\.env`, so you see the same data with or without
Docker. Don't run both ways at once: live updates only reach people connected to the same backend.

```powershell
docker compose ps               # are they healthy?
docker compose logs -f backend  # follow the backend's log
docker compose down             # stop and remove the containers; your data stays in PostgreSQL
```

### Letting others join

Normally only your own computer can open the site. To let phones and computers on the same network take part:

1. Create a file called `.env` in the project folder (not the one in `springapp`) with this line:

   ```
   BIDPAVILION_BIND=0.0.0.0
   ```

2. Run `docker compose up -d` again. If Windows asks, allow Docker on private networks.
3. Run `ipconfig` to find your IPv4 address, such as 192.168.1.20. Others then open http://192.168.1.20:8100.

Do this only on a network you trust, such as at home: the site uses http, so passwords are not encrypted on the way.
To close it again, delete the line and run `docker compose up -d`.

## Using it

| Role      | Can do                                                                        |
| --------- | ----------------------------------------------------------------------------- |
| Bidder    | Watch auctions, bid once an admin has given them a team, and see their squad  |
| Organizer | Also start, close and cancel auctions, sell at base price and release players |
| Admin     | Also manage teams, players and users                                          |

Everyone who registers starts as a bidder without a team. Log in as the admin to add teams and players, and to
give people a role or a team.

Under Admin, Players you can add players one by one, or import a CSV file made in Excel or Google Sheets. The import
window has a template to start from.

Click your name in the menu to change your username, full name, email, phone number or password. Admins can edit
everyone's details under Admin, Users. There they can also set a new password for someone who forgot theirs, and disable
or delete accounts. A new password logs that user out everywhere else.

After 5 failed logins within a minute, that username has to wait for the minute to pass.

Logins are kept per browser tab, so you can try an auction alone: use one tab for the admin and one for each bidder.

An auction lasts 60 seconds, a late bid keeps it open for at least 15 more, and each bid must be at least ₹5 lakh higher
than the last. A team can have 25 players, of whom 8 from overseas. Change this under `app.auction` and `app.squad`
in `springapp/src/main/resources/application.properties`.

History shows every finished auction, and on its second tab the players who were sold at base price or released.

Amounts are shown in rupees. To change the currency, edit `angularapp/src/app/shared/money.ts` for the pages and
`springapp/src/main/java/com/examly/springapp/service/Rupees.java` for messages from the backend.

## Tests

```powershell
cd springapp; .\mvnw test
cd angularapp; npm test
```

The backend tests start their own temporary PostgreSQL, so they need no setup and never touch your data.
GitHub runs all tests for every pull request and every push to `main`.

## Changing the database

Tables are defined by the scripts in `springapp/src/main/resources/db/migration`, which run in order at startup.
To change a table, add a new script with the next number, such as `V7__add_player_photo.sql`. Never edit one that has
already run.
