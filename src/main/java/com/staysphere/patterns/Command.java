package com.staysphere.patterns;

import com.staysphere.model.HotelException;
import com.staysphere.model.ServiceRequest.Priority;
import com.staysphere.service.HotelService;

/**
 * COMMAND PATTERN (Week 14).
 * An action is stored as an object, so we can UNDO it later.
 * HotelService keeps the done commands in a LinkedList (used as a stack).
 */
public interface Command {

    void execute() throws HotelException;

    void undo() throws HotelException;

    String describe();

    /** The one command we use: the manager changes a request's priority. */
    class ChangePriority implements Command {
        private final HotelService service;
        private final int requestId;
        private final Priority newPriority;
        private Priority oldPriority;          // remembered so that undo() can put it back

        public ChangePriority(HotelService service, int requestId, Priority newPriority) {
            this.service = service;
            this.requestId = requestId;
            this.newPriority = newPriority;
        }

        @Override
        public void execute() throws HotelException {
            oldPriority = service.setPriority(requestId, newPriority);
        }

        @Override
        public void undo() throws HotelException {
            service.setPriority(requestId, oldPriority);
        }

        @Override
        public String describe() {
            return "priority of request " + requestId + " back to " + oldPriority;
        }
    }
}
