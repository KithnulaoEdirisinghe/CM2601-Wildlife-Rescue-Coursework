// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: the team does not have the equipment the incident needs
public class MissingEquipmentException extends Exception {
    private static final long serialVersionUID = 1L;

    public MissingEquipmentException(String teamId, String missingEquipment) {
        super("Team " + teamId + " is missing the required equipment: " + missingEquipment + ".");
    }
}
