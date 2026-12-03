package com.staysphere.service;

import com.staysphere.db.Database;
import com.staysphere.model.Guest;
import com.staysphere.model.HotelException;
import com.staysphere.model.HousekeepingRequest;
import com.staysphere.model.Reservation;
import com.staysphere.model.Room;
import com.staysphere.model.ServiceRequest;
import com.staysphere.model.StaffMember;
import com.staysphere.model.User;
import com.staysphere.patterns.Command;
import com.staysphere.patterns.NotificationSender;
import com.staysphere.patterns.PriorityStrategy;
import com.staysphere.patterns.RequestFactory;
import com.staysphere.patterns.RequestObserver;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedList;

/**
 * All the hotel RULES live here. The GUI calls these methods; these methods call the Database.
 * Every rule that fails throws a HotelException with a clear message (Week 7).
 */
public class HotelService {

    private final Database db;
    private final NotificationSender sender;
    private final ArrayList<RequestObserver> observers = new ArrayList<RequestObserver>();
    private final LinkedList<Command> undoStack = new LinkedList<Command>();   // LinkedList as a stack (Week 4)
    private User currentUser;

    public HotelService(Database db, NotificationSender sender) {
        this.db = db;
        this.sender = sender;
    }

    // ================================================================ login

    public User login(String username, String password) throws HotelException {
        if (username.trim().isEmpty() || password.isEmpty()) {
            throw new HotelException("Please type a username and a password.");
        }
        User user = db.findUser(username.trim());
        if (user == null || !user.checkPassword(password)) {      // null check (Week 2)
            throw new HotelException("Wrong username or password.");
        }
        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
        undoStack.clear();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    /** Stops a user from doing something their role is not allowed to do. */
    private void requireRole(User.Role role) throws HotelException {
        if (currentUser == null || currentUser.getRole() != role) {
            throw new HotelException("Only a " + role + " can do this.");
        }
    }

    // ================================================================ rooms

    public ArrayList<Room> getRooms() {
        return db.findRooms();
    }

    /** Returns only the AVAILABLE rooms. Uses an Iterator to remove the others (Week 4). */
    public ArrayList<Room> getAvailableRooms() {
        ArrayList<Room> rooms = db.findRooms();
        Iterator<Room> it = rooms.iterator();
        while (it.hasNext()) {
            if (it.next().getStatus() != Room.Status.AVAILABLE) {
                it.remove();
            }
        }
        return rooms;
    }

    public void addRoom(String number, Room.Type type, int floor) throws HotelException {
        requireRole(User.Role.MANAGER);
        if (number.trim().isEmpty() || floor < 0) {
            throw new HotelException("Enter a room number and a floor of 0 or more.");
        }
        Room room = new Room(number.trim(), type, floor);     // overloaded constructor
        if (db.findRooms().contains(room)) {                  // contains() uses Room.equals()
            throw new HotelException("Room " + number + " already exists.");
        }
        db.insertRoom(room);
    }

    public void changeRoomStatus(Room room, Room.Status next) throws HotelException {
        requireRole(User.Role.MANAGER);
        // We change a DEEP COPY. If changeStatus() throws, the original object stays untouched.
        Room copy = room.deepCopy();
        copy.changeStatus(next);
        db.updateRoomStatus(copy.getId(), copy.getStatus());
    }

    // ================================================================ guests and stays

    public ArrayList<User> getGuests() {
        return db.findUsersByRole(User.Role.GUEST);
    }

    public void registerGuest(String name, String username, String password) throws HotelException {
        requireRole(User.Role.MANAGER);
        if (name.trim().isEmpty() || username.trim().length() < 3 || password.length() < 6) {
            throw new HotelException("Name is required, username needs 3+ letters, password needs 6+ letters.");
        }
        if (db.usernameExists(username.trim())) {
            throw new HotelException("Username '" + username.trim() + "' is already taken.");
        }
        db.insertUser(username.trim(), password, name.trim(), "GUEST", "");
    }

    public ArrayList<Reservation> getActiveStays() {
        return db.findActiveStays();
    }

    /** The current stay of a guest, or null if the guest is not checked in. */
    public Reservation getStayOf(int guestId) {
        for (Reservation r : db.findActiveStays()) {
            if (r.getGuestId() == guestId) {
                return r;
            }
        }
        return null;
    }

    public void checkIn(User guest, Room room, int nights) throws HotelException {
        requireRole(User.Role.MANAGER);
        if (!(guest instanceof Guest)) {
            throw new HotelException("Please choose a guest.");
        }
        if (getStayOf(guest.getId()) != null) {
            throw new HotelException(guest.getName() + " is already checked in.");
        }
        if (nights < 1 || nights > 30) {
            throw new HotelException("Nights must be between 1 and 30.");
        }
        Room fresh = db.findRoom(room.getId());
        fresh.changeStatus(Room.Status.OCCUPIED);   // throws if the room is not AVAILABLE
        db.insertStay(guest.getId(), room.getId(), LocalDate.now(), LocalDate.now().plusDays(nights));
        db.updateRoomStatus(room.getId(), Room.Status.OCCUPIED);
        sender.send(guest.getId(), "Welcome! You are checked in to Room " + room.getNumber() + ".");
    }

    /**
     * Check-out: closes the stay, makes the bill, marks the room DIRTY and
     * creates a cleaning task. All 4 steps are ONE database transaction:
     * either everything is saved, or (if something fails) nothing is saved.
     */
    public String checkOut(Reservation stay) throws HotelException {
        requireRole(User.Role.MANAGER);
        Room room = db.findRoom(stay.getRoomId());
        long nights = Math.max(1, stay.getNights());
        double total = room.calculateBill(nights);
        try {
            db.begin();
            db.closeStay(stay.getId(), total);
            room.changeStatus(Room.Status.DIRTY);
            db.updateRoomStatus(room.getId(), Room.Status.DIRTY);
            HousekeepingRequest clean = (HousekeepingRequest) RequestFactory.create(0,
                    ServiceRequest.Type.ROOM_CLEANING, 0, room.getId(),
                    "Cleaning after checkout of Room " + room.getNumber(), LocalDateTime.now());
            clean.setTurnover(true);
            saveNewRequest(clean, room);
            db.commit();
        } catch (SQLException | RuntimeException e) {     // multi-catch
            db.rollback();
            throw new HotelException("Check-out failed: " + e.getMessage());
        } catch (HotelException e) {
            db.rollback();
            throw e;
        } finally {
            db.end();                                     // ALWAYS runs (Week 7)
        }
        sender.send(stay.getGuestId(), "Thank you for staying with us! Total bill: AED " + total);

        // StringBuffer builds a long text piece by piece (Week 3)
        StringBuffer bill = new StringBuffer();
        bill.append("Guest  : ").append(stay.getGuestName()).append('\n');
        bill.append("Room   : ").append(room.getNumber()).append(" (").append(room.getType()).append(")\n");
        bill.append("Nights : ").append(nights).append(" x AED ").append(room.getPricePerNight()).append('\n');
        bill.append("TOTAL  : AED ").append(String.format("%.2f", total)).append("\n\n");
        bill.append("Room is now DIRTY and a cleaning task was created.");
        return bill.toString();
    }

    // ================================================================ service requests

    public void addObserver(RequestObserver observer) {
        observers.add(observer);
    }

    /** A guest (for their own room) or the manager (for any room) creates a request. */
    public ServiceRequest submitRequest(ServiceRequest.Type type, Room room, String description)
            throws HotelException {
        if (description.trim().length() < 3) {
            throw new HotelException("Please describe the problem (at least 3 letters).");
        }
        int guestId = 0;
        if (currentUser.getRole() == User.Role.GUEST) {
            Reservation stay = getStayOf(currentUser.getId());
            if (stay == null || stay.getRoomId() != room.getId()) {
                throw new HotelException("Guests can only ask for help in their own room.");
            }
            guestId = currentUser.getId();
        }
        ServiceRequest request = RequestFactory.create(0, type, guestId, room.getId(),
                description.trim(), LocalDateTime.now());           // FACTORY decides the class
        return saveNewRequest(request, room);
    }

    /** Uses the STRATEGY to set the priority, saves, then tells the OBSERVERS. */
    private ServiceRequest saveNewRequest(ServiceRequest request, Room room) {
        request.setPriority(PriorityStrategy.choose(request).decide(request));
        int newId = db.insertRequest(request);
        ServiceRequest saved = db.findRequest(newId);
        for (RequestObserver o : observers) {
            o.requestCreated(saved);
        }
        return saved;
    }

    /** Guest sees own requests, staff see own tasks, manager sees everything. Sorted by priority. */
    public ArrayList<ServiceRequest> getRequests() {
        ArrayList<ServiceRequest> list;
        if (currentUser.getRole() == User.Role.GUEST) {
            list = db.findRequests("q.guest_id = ?", currentUser.getId());
        } else if (currentUser.getRole() == User.Role.STAFF) {
            list = db.findRequests("q.staff_id = ?", currentUser.getId());
        } else {
            list = db.findRequests("1 = 1");
        }
        Collections.sort(list);          // uses ServiceRequest.compareTo (Comparable)
        return list;
    }

    /** Staff of the right department, least busy first. The first one is our recommendation. */
    public ArrayList<StaffMember> getStaffFor(ServiceRequest request) {
        ArrayList<StaffMember> staff = new ArrayList<StaffMember>();
        for (User u : db.findStaff(request.getDepartment())) {
            staff.add((StaffMember) u);
        }
        // ANONYMOUS CLASS implementing the Comparator interface (Week 6)
        Collections.sort(staff, new Comparator<StaffMember>() {
            @Override
            public int compare(StaffMember a, StaffMember b) {
                return a.getOpenTasks() - b.getOpenTasks();
            }
        });
        return staff;
    }

    public void assign(ServiceRequest request, StaffMember staff) throws HotelException {
        requireRole(User.Role.MANAGER);
        if (request.getStatus() != ServiceRequest.Status.SUBMITTED) {
            throw new HotelException(request.getReference() + " is already " + request.getStatus() + ".");
        }
        request.setStaffId(staff.getId());
        moveTo(request, ServiceRequest.Status.ASSIGNED);
    }

    /** Staff press "Start" (IN_PROGRESS) or "Complete" (COMPLETED) on their own task. */
    public void updateMyTask(ServiceRequest request, ServiceRequest.Status next) throws HotelException {
        requireRole(User.Role.STAFF);
        if (request.getStaffId() != currentUser.getId()) {
            throw new HotelException("This task is not yours.");
        }
        moveTo(request, next);
        // Room turnover: when the after-checkout cleaning is done, the room is ready again.
        if (next == ServiceRequest.Status.COMPLETED && request instanceof HousekeepingRequest
                && ((HousekeepingRequest) request).isTurnover()) {
            Room room = db.findRoom(request.getRoomId());
            if (room.getStatus() == Room.Status.DIRTY) {
                db.updateRoomStatus(room.getId(), Room.Status.AVAILABLE);
            }
        }
    }

    private void moveTo(ServiceRequest request, ServiceRequest.Status next) throws HotelException {
        if (!request.getStatus().canChangeTo(next)) {
            throw new HotelException(request.getReference() + " cannot go from "
                    + request.getStatus() + " to " + next + ".");
        }
        request.setStatus(next);
        db.updateRequest(request);
        for (RequestObserver o : observers) {
            o.statusChanged(request);
        }
    }

    /** Used by the ChangePriority command. Returns the OLD priority so it can be undone. */
    public ServiceRequest.Priority setPriority(int requestId, ServiceRequest.Priority priority)
            throws HotelException {
        requireRole(User.Role.MANAGER);
        ServiceRequest request = db.findRequest(requestId);
        ServiceRequest.Priority old = request.getPriority();
        request.setPriority(priority);
        db.updateRequest(request);
        return old;
    }

    // ---------------------------------------------------------------- COMMAND + undo

    public void run(Command command) throws HotelException {
        command.execute();
        undoStack.push(command);          // push = add to the front
    }

    public String undoLast() throws HotelException {
        if (undoStack.isEmpty()) {
            throw new HotelException("Nothing to undo.");
        }
        Command last = undoStack.pop();   // pop = take from the front
        last.undo();
        return last.describe();
    }

    // ================================================================ notifications

    public ArrayList<String> getNotifications() {
        return db.findNotifications(currentUser.getId());
    }

    public int countUnread(int userId) {
        return db.countUnread(userId);
    }

    public void markAllRead() {
        db.markAllRead(currentUser.getId());
    }
}
