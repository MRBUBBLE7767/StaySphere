package com.staysphere.model;

/**
 * Our own checked exception (Week 7).
 * We "throw" it when a rule is broken, e.g. "Room 203 is not available".
 * The GUI "catches" it and shows the message in a pop-up.
 */
public class HotelException extends Exception {

    public HotelException(String message) {
        super(message);
    }
}
