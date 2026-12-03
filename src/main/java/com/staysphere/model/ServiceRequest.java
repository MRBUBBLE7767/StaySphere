package com.staysphere.model;

import com.staysphere.patterns.RequestVisitor;

import java.time.LocalDateTime;

/**
 * A job for the hotel staff, e.g. "extra towels" or "AC repair".
 * Abstract parent of HousekeepingRequest and MaintenanceRequest.
 * Implements Comparable so a list of requests can be sorted (Week 6).
 */
public abstract class ServiceRequest implements Comparable<ServiceRequest> {

    public enum Type {
        ROOM_CLEANING(true), EXTRA_TOWELS(true), LAUNDRY(true),
        AC_REPAIR(false), PLUMBING(false), ELECTRICAL(false);

        private final boolean housekeeping;

        Type(boolean housekeeping) { this.housekeeping = housekeeping; }

        public boolean isHousekeeping() { return housekeeping; }
    }

    public enum Priority { LOW, MEDIUM, HIGH, CRITICAL }

    /** A request moves forward one step at a time. */
    public enum Status {
        SUBMITTED, ASSIGNED, IN_PROGRESS, COMPLETED;

        public boolean canChangeTo(Status next) {
            return next.ordinal() == this.ordinal() + 1;
        }
    }

    public static final String PREFIX = "REQ-";   // static final constant (Week 2)

    private final int id;
    private final Type type;
    private final int guestId;          // 0 when the hotel itself made the request
    private final int roomId;
    private final String description;
    private final LocalDateTime submittedAt;
    private Priority priority = Priority.LOW;
    private Status status = Status.SUBMITTED;
    private int staffId;                // 0 = nobody assigned yet
    private String roomNumber = "";
    private String staffName = "";

    protected ServiceRequest(int id, Type type, int guestId, int roomId,
                             String description, LocalDateTime submittedAt) {
        this.id = id;
        this.type = type;
        this.guestId = guestId;
        this.roomId = roomId;
        this.description = description;
        this.submittedAt = submittedAt;
    }

    /** Each subclass says which department does the work. */
    public abstract StaffMember.Department getDepartment();

    /** Visitor pattern: "let the visitor visit me". */
    public abstract void accept(RequestVisitor visitor);

    public boolean isOpen() {
        return status != Status.COMPLETED;
    }

    public String getReference() {
        return String.format("%s%04d", PREFIX, id);   // e.g. REQ-0007
    }

    /** Sort order: higher priority first; if equal, the older request first. */
    @Override
    public int compareTo(ServiceRequest other) {
        if (this.priority != other.priority) {
            return other.priority.ordinal() - this.priority.ordinal();
        }
        return this.submittedAt.compareTo(other.submittedAt);
    }

    // Accessors and mutators (getters and setters) - Week 2
    public int getId() { return id; }
    public Type getType() { return type; }
    public int getGuestId() { return guestId; }
    public int getRoomId() { return roomId; }
    public String getDescription() { return description; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public int getStaffId() { return staffId; }
    public void setStaffId(int staffId) { this.staffId = staffId; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }

    @Override
    public String toString() {
        return getReference() + " " + type + " (" + priority + ")";
    }
}
