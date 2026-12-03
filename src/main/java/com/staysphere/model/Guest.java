package com.staysphere.model;

/** A hotel guest. Inherits everything from User. */
public class Guest extends User {

    public Guest(int id, String username, String password, String name) {
        super(id, username, password, name);   // calls the User constructor
    }

    @Override
    public Role getRole() {
        return Role.GUEST;
    }
}
