# Demonstration guide – SE432 "Testing" requirements

How to demonstrate each of the 8 required items. Each one can be shown **live** in the running application, and each has an **automated test** as proof.

All sample accounts use the password `Password@123`.

## Before the demo

1. Reload the sample data so its dates are upcoming again (README §1): run `schema.sql`, then `seed.sql`.
2. Start the app with `.\run.ps1` and open http://localhost:8095/rms.
3. Run the automated tests once and keep the window open:
   `& "C:\Program Files\NetBeans-23\netbeans\java\maven\bin\mvn.cmd" test` → **Tests run: 58, Failures: 0**.
   You can also right-click the project → *Test* in NetBeans, or use the Testing panel in VS Code.

---

## 1. Successful user registration and login

**Live**
1. On the sign-in page, click **Create one**.
2. Fill in the form:
   - I am a: Student
   - Full name, and an e-mail ending in `@university.edu`
   - University ID
   - Faculty of Information Technology → Software Engineering
   - A password with a letter and a digit
3. Click **Create account**. The page says "Your account has been created", and the new account can sign in.
4. Show the validation: an `@gmail.com` address, mismatched passwords, or an e-mail that is already registered are all refused, each with a clear message.
5. Show that passwords are hashed: `SELECT email, password_hash FROM users ORDER BY id DESC LIMIT 1;` returns a `$2a$10$…` BCrypt hash, never the password itself.
6. Sign in as the blocked user `hala.fares@university.edu`. The page says "Your account has been blocked".

**Automated:** `AuthAndAccessDbTest` (registerAndLogin, registrationIsValidated, duplicateEmailOrUniversityIdIsRejected, wrongPasswordAndBlockedAccountCannotLogIn)

## 2. Correct role-based access

**Live**
1. Sign in as the student `omar.khalil@…`. The menu only shows Dashboard, Find resources and My reservations.
2. Type `/rms/admin/users` or `/rms/manage/resources` in the address bar. You get "You don't have access to this page" (403).
3. Students only see resources they may use: **GPU Workstation GW-01** (faculty only) and **Gas Chromatograph** (training required) do not appear. Sign in as the faculty member `rana.saleh@…` and the GPU workstation appears.
4. Sign in as the lab administrator `labadmin.se@…`. You only manage Software Engineering resources; `/rms/manage/resources/edit?id=6` (a Chemistry lab) returns 403.
5. Sign out, then press the browser's **Back** button. You are sent back to the sign-in page, because the session was invalidated.
6. Sign in as `omar` in one browser. In another browser, the admin blocks Omar under **Users**. Omar's next click lands on the sign-in page.

**Automated:** `AccessControlTest`, `AuthAndAccessDbTest.studentVisibility`, `ReservationWorkflowDbTest.labAdminScope`

## 3. Resource creation using the Factory Method pattern

**Live**
1. As `labadmin.se@…`, open **Manage resources → Add a resource**.
2. Choose one of the 4 types. Each type shows its own fields (laboratory number and supervisor, specifications and OS, model and serial number, room number and seats).
3. Create a resource. It appears with its asset code, e.g. `EQ <serial>`.

**Code to show:**
- [ResourceFactory.java](src/main/java/com/rms/factory/ResourceFactory.java) – the abstract creator. `createResource()` is the factory method.
- [LaboratoryFactory.java](src/main/java/com/rms/factory/LaboratoryFactory.java) and the other three concrete factories each instantiate their own subclass.
- [ResourceFactoryProvider.java](src/main/java/com/rms/factory/ResourceFactoryProvider.java) picks the factory for a type.
- The same factories also rebuild resources from database rows ([ResourceDao.java](src/main/java/com/rms/dao/ResourceDao.java), `map`).

**Automated:** `ResourceFactoryTest` (one factory per type, the correct subclass and fields, validation)

## 4. Resource search using the Strategy pattern

**Live** (as `rana.saleh@…`, faculty)
1. **Find resources** → Type *Computer Workstation* + Specifications `GPU` → 1 result. The grey chips list the active strategies.
2. Combine others, for example Faculty/Department + Minimum capacity 20 + Location "IT Building".
3. Under **Free between**, enter the day after tomorrow, 10:00–11:00. *Software Engineering Lab 1* disappears, because it is booked then.

**Code to show:**
- [SearchStrategy.java](src/main/java/com/rms/search/SearchStrategy.java) – the strategy interface.
- The 8 strategy classes in [search/](src/main/java/com/rms/search).
- [CompositeSearchStrategy.java](src/main/java/com/rms/search/CompositeSearchStrategy.java) combines several criteria.
- [ResourceSearchService.java](src/main/java/com/rms/search/ResourceSearchService.java) – the context.
- [AccessScopeStrategy.java](src/main/java/com/rms/search/AccessScopeStrategy.java) is always added, so students only see what they may access.

**Automated:** `SearchStrategyTest`, `AuthAndAccessDbTest.combinedSearch`

## 5. Successful reservation and cancellation

**Live**
1. As `omar.khalil@…`, open **IT Meeting Room M1**, pick a date and 14:00–15:00. The day rail shows "Your request" in teal.
2. Click **Request reservation**. The status is **Pending Approval** and the history shows "Reservation requested".
3. As `labadmin.se@…`, open **Reservation requests** and click **Approve**. Omar now sees **Approved**.
4. As Omar, open **My reservations → Cancel** and add an optional reason. The status becomes **Cancelled**, and the history records who cancelled and why.
5. As `maya.yousef@…`, book the same slot. It is accepted, because the slot became free when Omar cancelled.

**Automated:** `ReservationWorkflowDbTest` (requestIsPending, approveAndReject, cancellationFreesTheSlot, cannotCancelAfterTheStartTime)

## 6. Prevention of overlapping reservations

**Live**
1. As `maya.yousef@…`, open a resource that already has a booking on the selected day.
2. Type an overlapping time. The rail turns red and warns before submitting.
3. Submit anyway. The server refuses: "This time slot is no longer available…".
4. A touching slot (e.g. ending exactly when the other starts) is accepted.
5. As the lab admin, schedule **Maintenance** over a booked period. The booking is cancelled with the reason, and nobody can book inside the window.

**Automated:** `ReservationWorkflowDbTest` (overlapsAreRefused, approvalRechecksOverlap, maintenanceBlocksReservations)

## 7. Correct handling of simultaneous reservation requests

**Live** (app running)

```powershell
.\demo\simultaneous-requests.ps1
```

Five sample users sign in, then send 10 requests for the same slot **at the same moment**. Expected result: **Accepted: 1 · Refused: 9**. Use `-RequestsPerUser 4` for 20 requests. Then open **Reservation requests** as the lab admin to show that only one request exists for that slot. Running the script again on the same slot gives 0 accepted.

**Why it works:** each request runs in one database transaction that first locks the resource's row (`SELECT … FOR UPDATE` in [ResourceDao.lockForUpdate](src/main/java/com/rms/dao/ResourceDao.java)). It then checks for overlaps and inserts the request ([ReservationService.create](src/main/java/com/rms/service/ReservationService.java)). The second request waits at the lock, then sees the first booking and is refused.

**Automated:** `ConcurrencyAndTransactionDbTest` prints:
`20 simultaneous requests -> 1 accepted, 19 refused as overlapping`. It also covers staggered overlapping requests, two simultaneous approvals, and a booking racing a maintenance window.

## 8. Database transaction integrity

**Live**
1. As `labadmin.chem@…`, add a **Scientific Equipment** resource with serial number `GC2030-0047`, which is already used by the gas chromatograph.
2. The form says "Another piece of equipment already has this serial number."
3. The resource list is unchanged. The common `resources` row was inserted first, and the transaction rolled it back when the equipment row failed. No half-created resource remains.

**Code to show:** [Db.inTransaction](src/main/java/com/rms/db/Db.java) – commit, or roll back on any error.

**Automated:** `ConcurrencyAndTransactionDbTest` (rollbackOnFailure, resourceCreationIsAtomic, reservationAndHistoryAreSavedTogether)
