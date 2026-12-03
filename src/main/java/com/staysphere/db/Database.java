package com.staysphere.db;

import com.staysphere.model.Guest;
import com.staysphere.model.HousekeepingRequest;
import com.staysphere.model.Manager;
import com.staysphere.model.Reservation;
import com.staysphere.model.Room;
import com.staysphere.model.ServiceRequest;
import com.staysphere.model.StaffMember;
import com.staysphere.model.User;
import com.staysphere.patterns.RequestFactory;

import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Scanner;

/**
 * All database work (JDBC + SQLite, Week 11). The GUI never writes SQL; only this class does.
 *
 * SINGLETON PATTERN (Week 14): there is only ONE Database object in the whole program.
 * The constructor is private, so other classes must call Database.getInstance().
 *
 * SYNCHRONIZED (Week 8): two threads use this object (the GUI thread and the
 * notification-checking thread in MainFrame). "synchronized" lets only one thread
 * use the connection at a time.
 */
public class Database {

    private static Database instance;      // static: shared by the whole program
    private Connection conn;

    private Database() { }                 // private: nobody else can write "new Database()"

    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    /** Opens (or creates) data/staysphere.db, creates the tables and adds demo data the first time. */
    public synchronized void open(String folder) {
        try {
            new File(folder).mkdirs();
            conn = DriverManager.getConnection("jdbc:sqlite:" + folder + "/staysphere.db");
            createTables();
            if (count("SELECT COUNT(*) FROM users") == 0) {
                addDemoData();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Cannot open the database: " + e.getMessage(), e);
        }
    }

    /** FILE READING (Week 11) with Scanner (Week 2): reads schema.sql and runs each statement. */
    private void createTables() throws SQLException {
        InputStream file = Database.class.getResourceAsStream("/schema.sql");
        try (Scanner scanner = new Scanner(file); Statement st = conn.createStatement()) {
            scanner.useDelimiter(";");                 // one SQL statement ends at each ;
            while (scanner.hasNext()) {
                String sql = scanner.next().trim();
                if (!sql.isEmpty()) {
                    st.execute(sql);
                }
            }
        }
    }

    // ------------------------------------------------------------ small helpers

    /** Builds a PreparedStatement and fills in the ? marks. (Object... = varargs, an array) */
    private PreparedStatement prepare(String sql, Object... values) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            ps.setObject(i + 1, values[i]);
        }
        return ps;
    }

    /** Runs INSERT / UPDATE. For an INSERT it returns the new row id. */
    private int update(String sql, Object... values) {
        try (PreparedStatement ps = prepare(sql, values)) {
            ps.executeUpdate();
            return count("SELECT last_insert_rowid()");
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
    }

    private int count(String sql, Object... values) {
        try (PreparedStatement ps = prepare(sql, values); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------ transactions

    public synchronized void begin() throws SQLException { conn.setAutoCommit(false); }

    public synchronized void commit() throws SQLException { conn.commit(); }

    public synchronized void rollback() {
        try {
            conn.rollback();
        } catch (SQLException e) {
            System.out.println("Rollback failed: " + e.getMessage());
        }
    }

    public synchronized void end() {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            System.out.println("Could not end transaction: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ users

    private static final String USER_SQL = "SELECT u.*, (SELECT COUNT(*) FROM requests q "
            + "WHERE q.staff_id = u.id AND q.status <> 'COMPLETED') AS open_tasks FROM users u ";

    public synchronized User findUser(String username) {
        ArrayList<User> list = findUsers(USER_SQL + "WHERE u.username = ?", username);
        return list.isEmpty() ? null : list.get(0);
    }

    public synchronized ArrayList<User> findUsersByRole(User.Role role) {
        return findUsers(USER_SQL + "WHERE u.role = ? ORDER BY u.name", role.name());
    }

    public synchronized ArrayList<User> findStaff(StaffMember.Department dept) {
        return findUsers(USER_SQL + "WHERE u.role = 'STAFF' AND u.department = ?", dept.name());
    }

    /** Reads rows and makes the right subclass for each one (inheritance + polymorphism). */
    private ArrayList<User> findUsers(String sql, Object... values) {
        ArrayList<User> list = new ArrayList<User>();
        try (PreparedStatement ps = prepare(sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String user = rs.getString("username");
                String pass = rs.getString("password");
                String name = rs.getString("name");
                String role = rs.getString("role");
                if (role.equals("MANAGER")) {
                    list.add(new Manager(id, user, pass, name));
                } else if (role.equals("STAFF")) {
                    list.add(new StaffMember(id, user, pass, name,
                            StaffMember.Department.valueOf(rs.getString("department")), rs.getInt("open_tasks")));
                } else {
                    list.add(new Guest(id, user, pass, name));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    public synchronized boolean usernameExists(String username) {
        return count("SELECT COUNT(*) FROM users WHERE username = ?", username) > 0;
    }

    public synchronized void insertUser(String username, String password, String name, String role, String dept) {
        update("INSERT INTO users(username, password, name, role, department) VALUES(?,?,?,?,?)",
                username, password, name, role, dept);
    }

    // ------------------------------------------------------------ rooms

    public synchronized ArrayList<Room> findRooms() {
        ArrayList<Room> list = new ArrayList<Room>();
        try (PreparedStatement ps = prepare("SELECT * FROM rooms ORDER BY number");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Room(rs.getInt("id"), rs.getString("number"), Room.Type.valueOf(rs.getString("type")),
                        rs.getInt("floor"), rs.getDouble("price"), Room.Status.valueOf(rs.getString("status"))));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    public synchronized Room findRoom(int roomId) {
        for (Room r : findRooms()) {
            if (r.getId() == roomId) {
                return r;
            }
        }
        return null;
    }

    public synchronized void insertRoom(Room r) {
        update("INSERT INTO rooms(number, type, floor, price, status) VALUES(?,?,?,?,?)",
                r.getNumber(), r.getType().name(), r.getFloor(), r.getPricePerNight(), r.getStatus().name());
    }

    public synchronized void updateRoomStatus(int roomId, Room.Status status) {
        update("UPDATE rooms SET status = ? WHERE id = ?", status.name(), roomId);
    }

    // ------------------------------------------------------------ reservations (stays)

    public synchronized ArrayList<Reservation> findActiveStays() {
        ArrayList<Reservation> list = new ArrayList<Reservation>();
        String sql = "SELECT v.*, u.name AS guest_name, r.number AS room_number FROM reservations v "
                + "JOIN users u ON u.id = v.guest_id JOIN rooms r ON r.id = v.room_id "
                + "WHERE v.active = 1 ORDER BY r.number";
        try (PreparedStatement ps = prepare(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Reservation(rs.getInt("id"), rs.getInt("guest_id"), rs.getInt("room_id"),
                        rs.getString("guest_name"), rs.getString("room_number"),
                        LocalDate.parse(rs.getString("check_in")), LocalDate.parse(rs.getString("check_out"))));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    public synchronized void insertStay(int guestId, int roomId, LocalDate in, LocalDate out) {
        update("INSERT INTO reservations(guest_id, room_id, check_in, check_out) VALUES(?,?,?,?)",
                guestId, roomId, in.toString(), out.toString());
    }

    public synchronized void closeStay(int reservationId, double total) {
        update("UPDATE reservations SET active = 0, total = ? WHERE id = ?", total, reservationId);
    }

    // ------------------------------------------------------------ service requests

    /** whereClause lets one method serve everyone, e.g. "q.guest_id = ?" for a guest. */
    public synchronized ArrayList<ServiceRequest> findRequests(String whereClause, Object... values) {
        ArrayList<ServiceRequest> list = new ArrayList<ServiceRequest>();
        String sql = "SELECT q.*, r.number AS room_number, IFNULL(s.name, '') AS staff_name FROM requests q "
                + "JOIN rooms r ON r.id = q.room_id LEFT JOIN users s ON s.id = q.staff_id WHERE " + whereClause;
        try (PreparedStatement ps = prepare(sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ServiceRequest r = RequestFactory.create(rs.getInt("id"),
                        ServiceRequest.Type.valueOf(rs.getString("type")), rs.getInt("guest_id"),
                        rs.getInt("room_id"), rs.getString("description"),
                        LocalDateTime.parse(rs.getString("submitted_at")));
                r.setPriority(ServiceRequest.Priority.valueOf(rs.getString("priority")));
                r.setStatus(ServiceRequest.Status.valueOf(rs.getString("status")));
                r.setStaffId(rs.getInt("staff_id"));
                r.setRoomNumber(rs.getString("room_number"));
                r.setStaffName(rs.getString("staff_name"));
                if (r instanceof HousekeepingRequest) {
                    ((HousekeepingRequest) r).setTurnover(rs.getInt("turnover") == 1);
                }
                list.add(r);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    public synchronized ServiceRequest findRequest(int id) {
        ArrayList<ServiceRequest> list = findRequests("q.id = ?", id);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Saves a new request and returns its new id. */
    public synchronized int insertRequest(ServiceRequest r) {
        boolean turnover = r instanceof HousekeepingRequest && ((HousekeepingRequest) r).isTurnover();
        return update("INSERT INTO requests(type, guest_id, room_id, description, priority, status, "
                        + "staff_id, submitted_at, turnover) VALUES(?,?,?,?,?,?,?,?,?)",
                r.getType().name(), r.getGuestId(), r.getRoomId(), r.getDescription(), r.getPriority().name(),
                r.getStatus().name(), r.getStaffId(), r.getSubmittedAt().withNano(0).toString(), turnover ? 1 : 0);
    }

    public synchronized void updateRequest(ServiceRequest r) {
        update("UPDATE requests SET priority = ?, status = ?, staff_id = ? WHERE id = ?",
                r.getPriority().name(), r.getStatus().name(), r.getStaffId(), r.getId());
    }

    // ------------------------------------------------------------ notifications

    public synchronized void saveNotification(int userId, String message) {
        update("INSERT INTO notifications(user_id, message) VALUES(?,?)", userId, message);
    }

    public synchronized ArrayList<String> findNotifications(int userId) {
        ArrayList<String> list = new ArrayList<String>();
        try (PreparedStatement ps = prepare("SELECT * FROM notifications WHERE user_id = ? ORDER BY id", userId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add((rs.getInt("is_read") == 0 ? "[NEW] " : "      ") + rs.getString("message"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
        return list;
    }

    public synchronized int countUnread(int userId) {
        return count("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0", userId);
    }

    public synchronized void markAllRead(int userId) {
        update("UPDATE notifications SET is_read = 1 WHERE user_id = ?", userId);
    }

    // ------------------------------------------------------------ demo data (first start only)

    private void addDemoData() {
        // 2-D arrays (Week 3): each inner array is one row of data
        String[][] users = {
            {"manager", "Manager@123", "Layla Hassan", "MANAGER", ""},
            {"hk.maria", "Staff@123", "Maria Santos", "STAFF", "HOUSEKEEPING"},
            {"hk.john", "Staff@123", "John Lee", "STAFF", "HOUSEKEEPING"},
            {"mt.ahmed", "Staff@123", "Ahmed Karim", "STAFF", "MAINTENANCE"},
            {"guest.sara", "Guest@123", "Sara Ahmed", "GUEST", ""},
            {"guest.james", "Guest@123", "James Wilson", "GUEST", ""},
            {"guest.daniel", "Guest@123", "Daniel Park", "GUEST", ""}
        };
        for (String[] u : users) {
            insertUser(u[0], u[1], u[2], u[3], u[4]);
        }
        Object[][] rooms = {
            {"101", "STANDARD", 1, "AVAILABLE"}, {"102", "STANDARD", 1, "DIRTY"},
            {"201", "DELUXE", 2, "AVAILABLE"},   {"202", "DELUXE", 2, "AVAILABLE"},
            {"203", "DELUXE", 2, "OCCUPIED"},    {"301", "SUITE", 3, "AVAILABLE"},
            {"302", "SUITE", 3, "OCCUPIED"},     {"303", "SUITE", 3, "OUT_OF_SERVICE"}
        };
        for (Object[] r : rooms) {
            Room.Type type = Room.Type.valueOf((String) r[1]);
            update("INSERT INTO rooms(number, type, floor, price, status) VALUES(?,?,?,?,?)",
                    r[0], r[1], r[2], type.getPrice(), r[3]);
        }
        // Users get ids 1..7 and rooms get ids 1..8 in the same order as above.
        LocalDate today = LocalDate.now();
        insertStay(5, 5, today.minusDays(1), today.plusDays(2));   // Sara in room 203
        insertStay(6, 7, today.minusDays(2), today.plusDays(1));   // James in room 302

        ServiceRequest towels = RequestFactory.create(0, ServiceRequest.Type.EXTRA_TOWELS, 5, 5,
                "Two extra bath towels please", LocalDateTime.now().minusHours(2));
        towels.setStatus(ServiceRequest.Status.ASSIGNED);
        towels.setStaffId(2);
        insertRequest(towels);

        ServiceRequest ac = RequestFactory.create(0, ServiceRequest.Type.AC_REPAIR, 6, 7,
                "AC is blowing warm air", LocalDateTime.now().minusHours(1));
        ac.setPriority(ServiceRequest.Priority.MEDIUM);
        ac.setStatus(ServiceRequest.Status.IN_PROGRESS);
        ac.setStaffId(4);
        insertRequest(ac);

        HousekeepingRequest clean = (HousekeepingRequest) RequestFactory.create(0, ServiceRequest.Type.ROOM_CLEANING,
                0, 2, "Cleaning after checkout of Room 102", LocalDateTime.now().minusMinutes(30));
        clean.setTurnover(true);
        clean.setPriority(ServiceRequest.Priority.HIGH);
        insertRequest(clean);

        saveNotification(1, "Welcome! Demo data is ready.");
    }
}
