package com.staysphere.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One guest stay in one room (check-in date to check-out date). */
public class Reservation {

    private final int id;
    private final int guestId;
    private final int roomId;
    private final String guestName;
    private final String roomNumber;
    private final LocalDate checkIn;
    private final LocalDate checkOut;

    public Reservation(int id, int guestId, int roomId, String guestName, String roomNumber,
                       LocalDate checkIn, LocalDate checkOut) {
        // Precondition (Week 14): check-out must be after check-in.
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        this.id = id;
        this.guestId = guestId;
        this.roomId = roomId;
        this.guestName = guestName;
        this.roomNumber = roomNumber;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
    }

    public long getNights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public int getId() { return id; }
    public int getGuestId() { return guestId; }
    public int getRoomId() { return roomId; }
    public String getGuestName() { return guestName; }
    public String getRoomNumber() { return roomNumber; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
}
