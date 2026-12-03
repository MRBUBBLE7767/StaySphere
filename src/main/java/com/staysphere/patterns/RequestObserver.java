package com.staysphere.patterns;

import com.staysphere.db.Database;
import com.staysphere.model.ServiceRequest;
import com.staysphere.model.User;

/**
 * OBSERVER PATTERN (Week 10).
 * HotelService (the "subject") keeps a list of observers.
 * When a request is created or changes status, it tells every observer.
 */
public interface RequestObserver {

    void requestCreated(ServiceRequest request);

    void statusChanged(ServiceRequest request);

    /** The concrete observer: it sends notification messages to the right people. */
    class NotificationObserver implements RequestObserver {
        private final Database db;
        private final NotificationSender sender;

        public NotificationObserver(Database db, NotificationSender sender) {
            this.db = db;
            this.sender = sender;
        }

        @Override
        public void requestCreated(ServiceRequest r) {
            if (r.getGuestId() > 0) {
                sender.send(r.getGuestId(), r.getReference() + " received. Priority: " + r.getPriority());
            }
            if (r.getPriority() == ServiceRequest.Priority.CRITICAL) {
                for (User manager : db.findUsersByRole(User.Role.MANAGER)) {
                    sender.send(manager.getId(), "CRITICAL in Room " + r.getRoomNumber() + ": " + r.getDescription());
                }
            }
        }

        @Override
        public void statusChanged(ServiceRequest r) {
            if (r.getStatus() == ServiceRequest.Status.ASSIGNED) {
                sender.send(r.getStaffId(), "New task " + r.getReference() + " in Room " + r.getRoomNumber());
            }
            if (r.getGuestId() > 0) {
                sender.send(r.getGuestId(), r.getReference() + " is now " + r.getStatus());
            }
        }
    }
}
