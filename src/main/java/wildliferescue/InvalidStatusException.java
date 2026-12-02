// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: an incident status change that the business rules do not allow
public class InvalidStatusException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidStatusException(String incidentId, IncidentStatus from, IncidentStatus to) {
        super("Incident " + incidentId + " cannot change from " + from + " to " + to + ".");
    }
}
