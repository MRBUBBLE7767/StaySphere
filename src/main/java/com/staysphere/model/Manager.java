package com.staysphere.model;

/** The hotel manager. Can do everything at the front desk and assign work. */
public class Manager extends User {

    // Week 5 - INSTANCE VARIABLE HIDING:
    // this field has the same name as User.title, so it HIDES the parent field.
    // Inside Manager, "title" means "Manager" but "super.title" still means "User".
    private String title = "Manager";

    public Manager(int id, String username, String password, String name) {
        super(id, username, password, name);
    }

    @Override
    public Role getRole() {
        return Role.MANAGER;
    }

    @Override
    public String getWelcomeMessage() {          // method overriding
        return title + " Console - " + getName(); // uses the hiding field "Manager", not super.title
    }
}
