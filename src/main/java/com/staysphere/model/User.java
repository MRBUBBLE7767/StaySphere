package com.staysphere.model;

/**
 * Parent class of every person who can log in.
 * Week 5: abstract class + inheritance.  Week 4: private / protected / public.
 */
public abstract class User {

    public enum Role { MANAGER, STAFF, GUEST }

    private final int id;                 // final: set once in the constructor (Week 2)
    private final String username;
    private final String password;
    private final String name;
    protected String title = "User";      // protected: subclasses can see it (used in Manager)

    protected User(int id, String username, String password, String name) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.name = name;
    }

    /** Every subclass MUST say which role it is (abstract method). */
    public abstract Role getRole();

    /** Subclasses may override this (method overriding, Week 5). */
    public String getWelcomeMessage() {
        return "Welcome, " + name;
    }

    public boolean checkPassword(String typed) {
        return password.equals(typed);
    }

    // Accessors (getters) - Week 2
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getName() { return name; }

    @Override
    public String toString() {           // Object class method (Week 8)
        return name;
    }
}
