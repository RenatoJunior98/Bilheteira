# Bilheteira

Desktop box-office app for a stadium: list upcoming events, see free seats per zone on the stadium map, buy tickets by zone, refund tickets, and (for staff) create events and close zones, for example the ones behind a stage.

**Stack:** Java 21 · JavaFX 21 (FXML, MVC) · JDBC / MySQL 8 · bcrypt · JUnit 5 + H2 · Maven · GitHub Actions

> **Origin:** two-person university project (Universidade Europeia, 2019) by **Renato Júnior** and **Ricardo Cruz**. In 2026 Renato rebuilt the data and security layer. See [What changed in 2026](#what-changed-in-2026). The UI is in Portuguese.

![Poster](docs/poster.png)

## How it works

- Tickets are sold **by zone, not by seat**. Each zone has a gate, a capacity and a price rate. A ticket costs the event's base price × the zone rate.
- **Customers** (`USER`) buy tickets and refund their own tickets before the event.
- **Staff** (`ADMIN`) also create events, choose which zones are closed, and refund any ticket.
- Every ticket gets a random 10-character code (for example `K7PQ2MXR4H`), used for refunds.

## Run it

Requires JDK 21 and Maven. The database is MySQL 8; the easiest way to get it is Docker:

```bash
echo DB_PASSWORD=choose-a-password > .env
docker compose up -d          # MySQL with db/01-schema.sql + db/02-seed.sql
```

Point the app at it with environment variables, then start it:

```bash
# PowerShell: $env:BILHETEIRA_DB_PASSWORD="choose-a-password"
export BILHETEIRA_DB_PASSWORD=choose-a-password
# optional: BILHETEIRA_DB_URL (default jdbc:mysql://localhost:3306/bilheteira), BILHETEIRA_DB_USER (default bilheteira)
mvn javafx:run
```

Demo accounts: **admin / demo1234** (staff) and **cliente / demo1234** (customer).

**Tests:** `mvn test` runs 17 tests against an in-memory H2 database loaded with the real schema, so MySQL isn't needed.

## Structure

```
src/main/java/
  application/            Main (window handling), Dialogs (error/info boxes)
  bilheteira/controllers/ one controller per screen
  bilheteira/dao/         UserDAO, EventDAO, TicketDAO (all SQL, transactions)
  bilheteira/db/          Database (connection settings from environment variables)
  bilheteira/models/      Event, Purchase, User, Role
  bilheteira/security/    Passwords (bcrypt), Session
  bilheteira/service/     TicketCodes, BusinessException
src/main/resources/application/view/   FXML screens
db/                       schema and demo data
docs/                     ER diagram, class diagram (2019), poster
```

## What changed in 2026

| Problem in the 2019 version | Fix |
|---|---|
| **Database credentials hardcoded** in `DBConnector.java` | Read from environment variables |
| **No real login**: buying unlocked with the password `"1234"`/`"123456"`, and the user was looked up *by password alone*; one shared password `"admin"` unlocked event creation | Username + password login with bcrypt-hashed passwords, `USER`/`ADMIN` roles, constant-time handling of unknown usernames, lockout of the login window after 5 failed attempts |
| **Guessable ticket codes**: the code was the auto-increment ID, so anyone could refund other people's tickets by trying nearby numbers | Random 10-character codes from `SecureRandom`; refunds only by the ticket's owner (or staff), and someone else's ticket gives the same "not found" as a wrong code |
| Tickets could be **refunded twice**, refunds of non-existent codes "succeeded", and refunds were allowed after the event | Refund runs in a transaction with a row lock and checks existence, ownership, status and event date |
| **No capacity check**: zones could be oversold | Purchase runs in a transaction that locks the event-zone row (`SELECT … FOR UPDATE`) while counting seats |
| From the second event created in a session, **every zone was inserted twice** (static list never cleared); the new event was found with `MAX(eventoID)` | Event and its zones created in one transaction using the generated key |
| Seat counts ignored refunded tickets on the stadium map but not in the event list | One consistent query per view; refunded tickets free their seat |
| `ONLY_FULL_GROUP_BY` turned off at runtime to make queries run; N+1 queries for the event list | Standard `GROUP BY` queries; one query for the event list |
| Crashes on bad input (letters in the refund code, empty price, no zone selected) | Validation with error dialogs |
| Dates stored as text, prices as `double`, connections and statements never closed | `DATETIME`, `DECIMAL`/`BigDecimal`, try-with-resources everywhere |
| Strings compared with `==` | Removed with the login redesign |
| Eclipse-only build with jars committed to the repo; images loaded from the Eclipse `bin/` folder; JFoenix (abandoned) controls | Maven build, standard JavaFX controls, resources on the classpath |
| Source files in Windows-1252, so accents showed garbled on GitHub | UTF-8 |
| Presentation videos and slides (~30 MB) in the repo | Removed; diagrams kept in `docs/` |
| No tests | 17 JUnit tests with H2 covering login, roles, capacity, refunds and event creation; GitHub Actions CI |
