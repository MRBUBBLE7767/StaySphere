package com.staysphere.patterns;

import com.staysphere.model.HousekeepingRequest;
import com.staysphere.model.MaintenanceRequest;
import com.staysphere.model.ServiceRequest;

/**
 * VISITOR PATTERN (Week 14).
 * A visitor has one visit(...) method for each kind of request.
 * We can add new operations on requests without changing the request classes.
 */
public interface RequestVisitor {

    void visit(HousekeepingRequest request);

    void visit(MaintenanceRequest request);

    /** Our visitor: counts open work for the manager's summary line. */
    class OpenWorkCounter implements RequestVisitor {
        private int cleaning;
        private int repairs;
        private int critical;

        @Override
        public void visit(HousekeepingRequest r) {
            if (r.isOpen()) cleaning++;
        }

        @Override
        public void visit(MaintenanceRequest r) {
            if (r.isOpen()) repairs++;
            if (r.isOpen() && r.getPriority() == ServiceRequest.Priority.CRITICAL) critical++;
        }

        public String summary() {
            return String.format("Open work: %d housekeeping, %d maintenance (%d critical)", cleaning, repairs, critical);
        }
    }
}
