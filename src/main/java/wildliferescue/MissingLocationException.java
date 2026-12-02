// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: an incident was reported without a location
public class MissingLocationException extends Exception {
    private static final long serialVersionUID = 1L;

    public MissingLocationException() {
        super("The approximate location of the incident is missing.");
    }
}
