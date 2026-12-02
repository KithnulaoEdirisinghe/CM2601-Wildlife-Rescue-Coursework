// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: an incident with the same ID already exists
public class DuplicateIncidentException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateIncidentException(String incidentId) {
        super("Duplicate incident ID: " + incidentId + " already exists.");
    }
}
