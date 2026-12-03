package com.staysphere.model;

import com.staysphere.patterns.RequestVisitor;

import java.time.LocalDateTime;

/** Cleaning, towels, laundry. "Turnover" = cleaning after a guest checks out. */
public class HousekeepingRequest extends ServiceRequest {

    private boolean turnover;

    public HousekeepingRequest(int id, Type type, int guestId, int roomId,
                               String description, LocalDateTime submittedAt) {
        super(id, type, guestId, roomId, description, submittedAt);
    }

    @Override
    public StaffMember.Department getDepartment() {
        return StaffMember.Department.HOUSEKEEPING;
    }

    @Override
    public void accept(RequestVisitor visitor) {
        visitor.visit(this);    // Java picks visit(HousekeepingRequest)
    }

    public boolean isTurnover() { return turnover; }
    public void setTurnover(boolean turnover) { this.turnover = turnover; }
}
