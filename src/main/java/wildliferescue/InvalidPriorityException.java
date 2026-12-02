// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: information needed to calculate the priority is invalid
public class InvalidPriorityException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidPriorityException(String message) {
        super("Invalid priority information: " + message);
    }
}
