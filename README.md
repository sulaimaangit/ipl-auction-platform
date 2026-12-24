# IPL Auction Platform

IPL Auction Management System is a web-based application that simulates the Indian Premier League (IPL) player
auction. Teams bid on players in real time, budgets are enforced, and every auction is kept in the history.

- `springapp`: backend (Java, Spring Boot, PostgreSQL)
- `angularapp`: website (Angular)

## Running it

You need Java 17 or newer, Node.js 22, 24 or 26, and PostgreSQL. The commands are for PowerShell.

1. Create an empty database called `appdb`, in pgAdmin or with:

   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\createdb.exe" -U postgres appdb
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

## Using it

| Role      | Can do                                                                        |
| --------- | ----------------------------------------------------------------------------- |
| Bidder    | Watch auctions, see the history, and bid once an admin has given them a team  |
| Organizer | Also start, close and cancel auctions, sell at base price and release players |
| Admin     | Also manage teams, players and users                                          |

Everyone who registers starts as a bidder without a team. Log in as the admin to add teams and players, and to
give people a role or a team.

Logins are kept per browser tab, so you can try an auction alone: use one tab for the admin and one for each bidder.

An auction lasts 60 seconds, a late bid keeps it open for at least 15 more, and each bid must be at least 100 higher
than the last. Change this under `app.auction` in `springapp/src/main/resources/application.properties`.

## Tests

```powershell
cd springapp; .\mvnw test
cd angularapp; npm test
```

The backend tests start their own temporary PostgreSQL, so they need no setup and never touch your data.

## Changing the database

Tables are defined by the scripts in `springapp/src/main/resources/db/migration`, which run in order at startup.
To change a table, add a new script such as `V2__add_player_country.sql`. Never edit one that has already run.
