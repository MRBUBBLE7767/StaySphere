package com.staysphere.patterns;

import com.staysphere.model.HousekeepingRequest;
import com.staysphere.model.MaintenanceRequest;
import com.staysphere.model.ServiceRequest;
import com.staysphere.model.ServiceRequest.Priority;

import java.util.StringTokenizer;

/**
 * STRATEGY PATTERN (Week 10).
 * One job ("decide the priority of a request") with two different ways (strategies) to do it.
 * The two strategies are written as nested classes inside the interface.
 */
public interface PriorityStrategy {

    Priority decide(ServiceRequest request);

    /** Picks the right strategy for a request (this is the "context"). */
    static PriorityStrategy choose(ServiceRequest request) {
        if (request instanceof MaintenanceRequest) {
            return new SafetyFirst();
        }
        return new GuestComfort();
    }

    /** Strategy 1 - for repairs. Danger words make it CRITICAL. */
    class SafetyFirst implements PriorityStrategy {
        private static final String[] DANGER_WORDS = {"fire", "smoke", "spark", "sparking", "gas", "flood", "shock"};

        @Override
        public Priority decide(ServiceRequest request) {
            // StringTokenizer splits the description into single words (Week 3)
            StringTokenizer words = new StringTokenizer(request.getDescription().toLowerCase(), " ,.!?");
            while (words.hasMoreTokens()) {
                String word = words.nextToken();
                for (String danger : DANGER_WORDS) {
                    if (word.equals(danger)) {
                        return Priority.CRITICAL;
                    }
                }
            }
            return request.getType() == ServiceRequest.Type.ELECTRICAL ? Priority.HIGH : Priority.MEDIUM;
        }
    }

    /** Strategy 2 - for housekeeping. Turnover cleaning is HIGH, "urgent" is MEDIUM. */
    class GuestComfort implements PriorityStrategy {
        @Override
        public Priority decide(ServiceRequest request) {
            if (request instanceof HousekeepingRequest && ((HousekeepingRequest) request).isTurnover()) {
                return Priority.HIGH;
            }
            return request.getDescription().toLowerCase().contains("urgent") ? Priority.MEDIUM : Priority.LOW;
        }
    }
}
