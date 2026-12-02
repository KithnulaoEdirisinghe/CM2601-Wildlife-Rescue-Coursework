// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a member of the public (or staff) who reports an incident
public class Reporter extends Person {

    public Reporter(String name, String contactNumber) {
        super(name, contactNumber);
    }

    @Override
    public String getRole() {
        return "Reporter";
    }
}
