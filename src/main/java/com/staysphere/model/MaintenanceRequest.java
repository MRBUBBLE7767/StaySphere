package com.staysphere.model;

import com.staysphere.patterns.RequestVisitor;

import java.time.LocalDateTime;

/** Repairs: AC, plumbing, electrical. */
public class MaintenanceRequest extends ServiceRequest {

    public MaintenanceRequest(int id, Type type, int guestId, int roomId,
                              String description, LocalDateTime submittedAt) {
        super(id, type, guestId, roomId, description, submittedAt);
    }

    @Override
    public StaffMember.Department getDepartment() {
        return StaffMember.Department.MAINTENANCE;
    }

    @Override
    public void accept(RequestVisitor visitor) {
        visitor.visit(this);    // Java picks visit(MaintenanceRequest)
    }
}
