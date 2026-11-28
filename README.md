# UniReserve – University Resource Management System

SE432 project: a Java web application for reserving university laboratories, computer workstations, scientific equipment and meeting rooms. Students and faculty request time slots; laboratory administrators approve or reject the requests, schedule maintenance and follow how each resource is used; the system administrator manages users, faculties, departments, categories and settings.

**Stack:** Java 17 · Jakarta Servlets 6.1 + JSP/JSTL (Tomcat 11) · MySQL 8+ · MVC · Bootstrap 5 · plain JDBC (HikariCP pool) · BCrypt · JUnit 5

---

## 1. First-time setup

### Database (once)

Run these from the project folder in a terminal. Each command asks for the MySQL **root** password.

```powershell
$mysql = "C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe"
Get-Content database\setup.sql  | & $mysql -u root -p          # databases rms_db + rms_test, user rms_app
Get-Content database\schema.sql | & $mysql -u root -p rms_db   # tables, keys, constraints, indexes
Get-Content database\seed.sql   | & $mysql -u root -p rms_db   # sample data
```

`setup.sql` creates the application user `rms_app` with the password `Rms_App#2026`. If you change it there, change `db.password` in [src/main/resources/app.properties](src/main/resources/app.properties) and [src/test/resources/test-db.properties](src/test/resources/test-db.properties) too.

Run `schema.sql` and then `seed.sql` again at any time to reset the demo data. Reservation dates in the sample data are relative to the day you run the script.

### Sample accounts (password `Password@123`)

| Role | E-mail |
|---|---|
| System administrator | `admin@university.edu` |
| Lab administrator – Software Engineering | `labadmin.se@university.edu` |
| Lab administrator – Chemistry | `labadmin.chem@university.edu` |
| Faculty member | `rana.saleh@university.edu`, `samir.odeh@university.edu` |
| Student | `omar.khalil@university.edu`, `maya.yousef@university.edu`, `yazan.amin@university.edu` (has GC training) |
| Blocked student | `hala.fares@university.edu` |

## 2. Running the application

> **Port 8080 is taken on this machine** by an Apache `httpd` service, so Tomcat's default port does not work. Use another port as shown below.

### Option A – the run script (any editor)

```powershell
.\run.ps1                 # builds and starts Tomcat → http://localhost:8095/rms
.\run.ps1 -Port 8090      # another port
.\run.ps1 -SkipBuild      # reuse the last build
```

The script does not modify your Tomcat installation. It keeps its own copy of the configuration in `.tomcat\`. Press **Ctrl+C** to stop the server.

### Option B – NetBeans 23

1. **File → Open Project** → choose this folder (NetBeans recognises `pom.xml`).
2. **Services → Servers → Add Server → Apache Tomcat or TomEE** → server location `C:\apache-tomcat-11.0.27\apache-tomcat-11.0.27`, then create a manager user.
3. In that server's **Properties → Connection**, change the server port from 8080 to a free port (e.g. 8095).
4. Right-click the project → **Properties → Run** → choose that Tomcat server → **Run**.

### Option C – VS Code

Install the recommended extensions (Java Extension Pack, Maven) when VS Code offers them. Then open a terminal and run `.\run.ps1`. Tests can be run from the Testing panel.

## 3. Running the tests

```powershell
mvn test            # or: right-click the project → Test (NetBeans) / Testing panel (VS Code)
```

The 58 tests cover every item in the "Testing" section of the project description. For a live demonstration of each item, follow **[DEMO.md](DEMO.md)**. It includes `demo\simultaneous-requests.ps1`, which sends simultaneous booking requests to the running app. Database tests rebuild the separate `rms_test` database from `database/schema.sql`. If MySQL is not running, they are **skipped**, not failed.

| Required demonstration | Test |
|---|---|
| Registration and login | `AuthAndAccessDbTest` (register → login, validation, duplicates, blocked accounts) |
| Correct role-based access | `AccessControlTest` (URL rules), `AuthAndAccessDbTest.studentVisibility`, `ReservationWorkflowDbTest.labAdminScope` |
| Resource creation using the Factory Method | `ResourceFactoryTest` |
| Resource search using the Strategy pattern | `SearchStrategyTest`, `AuthAndAccessDbTest.combinedSearch` |
| Reservation and cancellation | `ReservationWorkflowDbTest` |
| Prevention of overlapping reservations | `ReservationWorkflowDbTest.overlapsAreRefused`, `approvalRechecksOverlap`, `maintenanceBlocksReservations` |
| Simultaneous reservation requests | `ConcurrencyAndTransactionDbTest` – 20 threads request the same slot at the same instant → exactly 1 accepted, 19 refused |
| Database transaction integrity | `ConcurrencyAndTransactionDbTest.rollbackOnFailure`, `resourceCreationIsAtomic`, `reservationAndHistoryAreSavedTogether` |

## 4. Where each requirement is implemented

| Requirement | Implementation |
|---|---|
| MVC | Model: [model/](src/main/java/com/rms/model) · View: JSPs in [WEB-INF/views/](src/main/webapp/WEB-INF/views) (not reachable by URL) · Controller: servlets in [controller/](src/main/java/com/rms/controller). Business rules in [service/](src/main/java/com/rms/service), SQL in [dao/](src/main/java/com/rms/dao) |
| **Factory Method** | [ResourceFactory](src/main/java/com/rms/factory/ResourceFactory.java) (creator, factory method `createResource()`) + one concrete factory per type ([LaboratoryFactory](src/main/java/com/rms/factory/LaboratoryFactory.java), …), chosen by [ResourceFactoryProvider](src/main/java/com/rms/factory/ResourceFactoryProvider.java). Used both by the create/edit form and when loading resources from the database ([ResourceDao](src/main/java/com/rms/dao/ResourceDao.java)) |
| **Strategy** | [SearchStrategy](src/main/java/com/rms/search/SearchStrategy.java) with the 8 required strategies (name, type, faculty/department, location, availability, date & time, capacity, equipment specifications), combined by [CompositeSearchStrategy](src/main/java/com/rms/search/CompositeSearchStrategy.java) and executed by [ResourceSearchService](src/main/java/com/rms/search/ResourceSearchService.java) (context). [AccessScopeStrategy](src/main/java/com/rms/search/AccessScopeStrategy.java) is always added so students only see resources they may access |
| Session management | [LoginServlet](src/main/java/com/rms/controller/LoginServlet.java) stores the user and role in the `HttpSession` (new session id after login). [AuthenticationFilter](src/main/java/com/rms/filter/AuthenticationFilter.java) protects every page and signs out blocked users at once. [LogoutServlet](src/main/java/com/rms/controller/LogoutServlet.java) invalidates the session |
| Role-based access control | [AccessControl](src/main/java/com/rms/filter/AccessControl.java) + [AuthorizationFilter](src/main/java/com/rms/filter/AuthorizationFilter.java) (URLs), [Permissions](src/main/java/com/rms/service/Permissions.java) (lab admins only manage their own department; users only change their own reservations) |
| Concurrency | [ReservationService](src/main/java/com/rms/service/ReservationService.java): booking, approval and maintenance scheduling run in one transaction ([Db.inTransaction](src/main/java/com/rms/db/Db.java)) that first locks the resource row (`SELECT … FOR UPDATE`), then re-checks overlaps with reservations and maintenance. Concurrent requests for the same resource are processed one at a time, so overlaps are impossible; requests for different resources do not wait for each other |
| Security | Prepared statements everywhere; BCrypt password hashes ([PasswordHasher](src/main/java/com/rms/util/PasswordHasher.java)); server-side validation ([Validator](src/main/java/com/rms/util/Validator.java)); output escaping in JSPs; CSRF token on every form ([CsrfFilter](src/main/java/com/rms/filter/CsrfFilter.java)); images checked for size ≤ 5 MB, type, extension and real file signature, stored outside the web app under random names ([ImageStorageService](src/main/java/com/rms/service/ImageStorageService.java)) |
| Database | [database/schema.sql](database/schema.sql) – 14 tables with primary/foreign keys, unique and check constraints, and indexes. Includes maintenance schedules and the approval history (`reservation_history`) |
| Background jobs | [AppContextListener](src/main/java/com/rms/web/AppContextListener.java) runs every minute. It completes approved reservations whose end time has passed, rejects requests that were never reviewed before their start time, and starts and finishes maintenance windows |

## 5. Design decisions (where the project description left room)

- **Who sees what.** Each resource is open to "students and faculty" or "faculty only", and can be limited to its own department. Scientific equipment can require a training authorization; students only see it after a lab administrator authorizes them under *Training authorizations*.
- **Pending requests hold the slot** (first come, first served). Approval checks again against approved reservations.
- **Registration** is for students and faculty members. The system administrator creates laboratory administrators.
- **University e-mail** is enforced through the allowed domain under *Settings* (default `university.edu`).
- **Maintenance** blocks reservations. Scheduling it cancels approved reservations and rejects pending requests in that period, and the reason is shown to their owners. A resource shows "Under maintenance" while a window is in progress.
- A reservation books the **whole resource** for its time slot, inside the resource's daily operating hours.

## 6. Project structure

```
database/            setup.sql, schema.sql, seed.sql
src/main/java/com/rms/
  config/            app.properties loader
  controller/        servlets (one per feature area)
  dao/               JDBC data access
  db/                connection pool + transactions
  exception/         validation / access / not-found errors
  factory/           Factory Method: ResourceFactory and concrete factories
  filter/            authentication, role-based access, CSRF
  model/             entities and enums
  search/            Strategy: search strategies and the search service
  service/           business rules (reservations, maintenance, users, …)
  util/              validation, password hashing, formatting
  web/               base servlet, flash messages, start-up listener
src/main/webapp/
  WEB-INF/views/     JSP views    WEB-INF/tags/  layout and shared tag files
  assets/            CSS, JavaScript, icon
src/test/            JUnit tests (unit + database)
run.ps1              build and run on a private Tomcat
```

## 7. Troubleshooting

| Problem | Fix |
|---|---|
| `Address already in use` / page served by another program | Use another port: `.\run.ps1 -Port 8090` |
| `Access denied for user 'rms_app'` | Run `database/setup.sql` as root, or put the right password in `app.properties` |
| Login page shows an error page | MySQL is not running, or `schema.sql` / `seed.sql` have not been loaded into `rms_db` |
| Uploaded images | Stored in `%USERPROFILE%\rms-uploads` (change with `upload.dir` in `app.properties`) |
