// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: the staff member who assigns teams and manages incidents
public class RescueCoordinator extends Person {
    private String staffId;

    public RescueCoordinator(String staffId, String name, String contactNumber) {
        super(name, contactNumber);
        this.staffId = staffId;
    }

    public String getStaffId() {
        return staffId;
    }

    @Override
    public String getRole() {
        return "Rescue Coordinator";
    }
}
