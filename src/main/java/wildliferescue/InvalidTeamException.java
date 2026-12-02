// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: rescue team information is invalid or duplicated
public class InvalidTeamException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidTeamException(String message) {
        super("Invalid team information: " + message);
    }
}
