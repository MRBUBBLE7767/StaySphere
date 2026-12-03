package com.staysphere.model;

/** A worker in Housekeeping or Maintenance. */
public class StaffMember extends User {

    public enum Department { HOUSEKEEPING, MAINTENANCE }

    private final Department department;
    private final int openTasks;          // how many unfinished tasks this person has

    public StaffMember(int id, String username, String password, String name,
                       Department department, int openTasks) {
        super(id, username, password, name);
        this.department = department;
        this.openTasks = openTasks;
    }

    @Override
    public Role getRole() {
        return Role.STAFF;
    }

    @Override
    public String getWelcomeMessage() {
        return department + " Staff - " + getName();
    }

    public Department getDepartment() { return department; }
    public int getOpenTasks() { return openTasks; }

    @Override
    public String toString() {
        return getName() + " - open tasks: " + openTasks;
    }
}
