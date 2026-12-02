// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a person who belongs to a rescue team
// Part in the aggregation RescueTeam o-- TeamMember (a member can exist without the team)
public class TeamMember extends Person {

    public TeamMember(String name, String contactNumber) {
        super(name, contactNumber);
    }

    @Override
    public String getRole() {
        return "Team Member";
    }
}
