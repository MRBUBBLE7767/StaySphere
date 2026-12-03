package com.staysphere.model;

import java.util.ArrayList;

/**
 * A hotel room.
 * Shows: constructor overloading, enum + switch, assertions / invariant,
 * shallow copy vs deep copy (clone), equals / hashCode / toString.
 */
public class Room implements Cloneable {

    /** Room life cycle: AVAILABLE -> OCCUPIED -> DIRTY -> AVAILABLE */
    public enum Status {
        AVAILABLE, OCCUPIED, DIRTY, OUT_OF_SERVICE;

        /** Which moves are allowed? (switch = control flow, Week 1) */
        public boolean canChangeTo(Status next) {
            switch (this) {
                case AVAILABLE:      return next == OCCUPIED || next == OUT_OF_SERVICE;
                case OCCUPIED:       return next == DIRTY;
                case DIRTY:          return next == AVAILABLE || next == OUT_OF_SERVICE;
                case OUT_OF_SERVICE: return next == AVAILABLE || next == DIRTY;
                default:             return false;
            }
        }
    }

    /** Room types with a default price and a list of amenities (arrays, Week 3). */
    public enum Type {
        STANDARD(350, new String[]{"Wi-Fi", "TV"}),
        DELUXE(550, new String[]{"Wi-Fi", "Smart TV", "Mini Fridge"}),
        SUITE(950, new String[]{"Wi-Fi", "Smart TV", "Mini Bar", "Bathtub"});

        private final double price;
        private final String[] amenities;

        Type(double price, String[] amenities) {
            this.price = price;
            this.amenities = amenities;
        }

        public double getPrice() { return price; }
        public String[] getAmenities() { return amenities; }
    }

    private int id;
    private final String number;
    private final Type type;
    private final int floor;
    private final double pricePerNight;
    private Status status;
    private ArrayList<String> amenities = new ArrayList<String>();   // a mutable object inside Room

    /** Full constructor (used when we load a room from the database). */
    public Room(int id, String number, Type type, int floor, double pricePerNight, Status status) {
        this.id = id;
        this.number = number;
        this.type = type;
        this.floor = floor;
        this.pricePerNight = pricePerNight;
        this.status = status;
        for (String a : type.getAmenities()) {
            amenities.add(a);
        }
        checkInvariant();
    }

    /** Overloaded constructor (Week 2): a NEW room uses the default price. */
    public Room(String number, Type type, int floor) {
        this(0, number, type, floor, type.getPrice(), Status.AVAILABLE);
    }

    /** Class invariant (Week 14): these must ALWAYS be true for a Room. */
    private void checkInvariant() {
        assert number != null && !number.trim().isEmpty() : "Room number must not be empty";
        assert floor >= 0 : "Floor cannot be negative";
        assert pricePerNight > 0 : "Price must be positive";
    }

    /** Changes the status, but only if the move is allowed. */
    public void changeStatus(Status next) throws HotelException {
        if (!status.canChangeTo(next)) {                         // precondition
            throw new HotelException("Room " + number + " cannot go from " + status + " to " + next);
        }
        status = next;
        assert status == next : "Postcondition failed";          // postcondition
    }

    /** SHALLOW copy: new Room object, but it SHARES the same amenities list. */
    @Override
    public Room clone() {
        try {
            return (Room) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);   // cannot happen, Room implements Cloneable
        }
    }

    /** DEEP copy: new Room object AND its own new amenities list. */
    public Room deepCopy() {
        Room copy = clone();
        copy.amenities = new ArrayList<String>(this.amenities);
        return copy;
    }

    public double calculateBill(long nights) {
        return pricePerNight * nights;
    }

    public int getId() { return id; }
    public String getNumber() { return number; }
    public Type getType() { return type; }
    public int getFloor() { return floor; }
    public double getPricePerNight() { return pricePerNight; }
    public Status getStatus() { return status; }
    public ArrayList<String> getAmenities() { return amenities; }

    /** Two Room objects are "equal" if they have the same room number. */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Room)) return false;
        return number.equals(((Room) other).number);
    }

    @Override
    public int hashCode() {
        return number.hashCode();
    }

    @Override
    public String toString() {
        return "Room " + number + " (" + type + ", AED " + (int) pricePerNight + ")";
    }
}
