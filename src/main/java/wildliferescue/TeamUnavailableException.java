// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: the team is unavailable or already at its maximum workload
public class TeamUnavailableException extends Exception {
    private static final long serialVersionUID = 1L;

    public TeamUnavailableException(String teamId, String reason) {
        super("Team " + teamId + " cannot be assigned: " + reason + ".");
    }
}
