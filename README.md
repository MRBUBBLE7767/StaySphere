# StaySphere – Hotel Operations App (Java Swing + SQLite)

A small desktop app for a hotel. The **manager** runs the front desk (check guests in and out),
manages rooms and gives jobs to staff. **Staff** (housekeeping / maintenance) start and finish their tasks.
**Guests** ask for help (towels, cleaning, repairs) and see updates.
When a guest checks out, the room becomes DIRTY and a cleaning task is made automatically.
When the cleaning is finished, the room becomes AVAILABLE again.

## What you need
* JDK 17 or newer (`java -version`)
* IntelliJ IDEA (has Maven built in) **or** Maven on the command line
* Internet the **first** time only (Maven downloads the SQLite driver)

## Run it
**IntelliJ:** File > Open > choose this folder (the one with `pom.xml`) > wait for Maven to finish >
open `src/main/java/com/staysphere/Main.java` > click the green Run arrow.

**Terminal:**
```
mvn compile exec:java
```

A `data/` folder is made next to the project. It holds `staysphere.db` (the database) and
`activity.log` (every notification, written by the Decorator). **To start again with fresh demo data,
close the app and delete the `data` folder.**

## Demo accounts
| Role | Username | Password |
|------|----------|----------|
| Manager | manager | Manager@123 |
| Housekeeping | hk.maria / hk.john | Staff@123 |
| Maintenance | mt.ahmed | Staff@123 |
| Guest (Room 203) | guest.sara | Guest@123 |
| Guest (Room 302) | guest.james | Guest@123 |
| Guest (not checked in) | guest.daniel | Guest@123 |

## Code map (27 files)
```
com/staysphere/Main.java          start: connects all parts, opens login
model/     User (abstract) -> Guest, Manager, StaffMember
           ServiceRequest (abstract) -> HousekeepingRequest, MaintenanceRequest
           Room, Reservation, HotelException
db/        Database        Singleton, JDBC, synchronized, reads schema.sql
service/   HotelService    all hotel rules
patterns/  PriorityStrategy, RequestFactory, RequestObserver,
           NotificationSender (Decorator), Command, RequestVisitor
gui/       LoginFrame, MainFrame, BasePanel, RoomPanel, FrontDeskPanel, RequestPanel,
           RoomTableModel (Adapter), IconProxy (Proxy)
resources/schema.sql              the 5 database tables
```
