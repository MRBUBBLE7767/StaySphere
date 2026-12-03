package com.staysphere.patterns;

import com.staysphere.model.HousekeepingRequest;
import com.staysphere.model.MaintenanceRequest;
import com.staysphere.model.ServiceRequest;

import java.time.LocalDateTime;

/**
 * FACTORY METHOD PATTERN (Week 14).
 * The caller only gives a request TYPE. The factory decides which class to create.
 * The caller never writes "new HousekeepingRequest" or "new MaintenanceRequest" itself.
 */
public class RequestFactory {

    public static ServiceRequest create(int id, ServiceRequest.Type type, int guestId, int roomId,
                                        String description, LocalDateTime submittedAt) {
        if (type.isHousekeeping()) {
            return new HousekeepingRequest(id, type, guestId, roomId, description, submittedAt);
        }
        return new MaintenanceRequest(id, type, guestId, roomId, description, submittedAt);
    }
}
