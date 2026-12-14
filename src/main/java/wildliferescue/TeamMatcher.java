// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.util.ArrayList;
import java.util.List;

// Finds the rescue teams that suit an incident
public class TeamMatcher {

    // Returns why a team does not suit the incident, or null when it is suitable
    public String getMismatchReason(RescueTeam team, RescueIncident incident) {
        Animal animal = incident.getAnimal();
        if (!team.canHandle(animal.getAnimalType())) {
            return "does not handle " + animal.getAnimalType();
        }
        if (!team.hasSkill(animal.getRequiredSkill())) {
            return "does not have the skill \"" + animal.getRequiredSkill() + "\"";
        }
        List<String> missing = team.getMissingEquipment(incident.getRequiredEquipment());
        if (!missing.isEmpty()) {
            return "is missing equipment: " + String.join(", ", missing);
        }
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            return "is unavailable";
        }
        if (!team.hasCapacity()) {
            return "is at its maximum workload";
        }
        return null;
    }

    public boolean isSuitable(RescueTeam team, RescueIncident incident) {
        return getMismatchReason(team, incident) == null;
    }

    // Checks animal type, skills, equipment, availability and workload.
    // The most suitable team (the one with the lowest workload) comes first.
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(team, incident)) {
                suitable.add(team);
            }
        }
        sortByWorkload(suitable);
        return suitable;
    }

    // Bubble sort (as in CM1601): fewest active incidents first
    private void sortByWorkload(List<RescueTeam> teams) {
        for (int pass = 0; pass < teams.size() - 1; pass++) {
            for (int i = 0; i < teams.size() - 1 - pass; i++) {
                if (teams.get(i).getActiveIncidentCount() > teams.get(i + 1).getActiveIncidentCount()) {
                    RescueTeam temp = teams.get(i);
                    teams.set(i, teams.get(i + 1));
                    teams.set(i + 1, temp);
                }
            }
        }
    }
}
