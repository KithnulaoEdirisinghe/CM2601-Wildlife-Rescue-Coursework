// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.util.ArrayList;
import java.util.List;

// A rescue team with its skills, equipment, members and current workload
public class RescueTeam {
    private static final String[] ANIMAL_CATEGORIES = {"Bird", "Mammal", "Reptile", "Amphibian"};

    private String teamId;
    private int maxSimultaneousIncidents;
    private TeamStatus status = TeamStatus.AVAILABLE;
    private List<String> animalCategories = new ArrayList<>();
    private List<String> skills = new ArrayList<>();
    // Aggregation: RescueTeam (whole) o-- TeamMember and Equipment (parts).
    // The parts are created outside the team and passed in; they can exist without it.
    private List<TeamMember> members = new ArrayList<>();
    private List<Equipment> equipment = new ArrayList<>();
    // Association: RescueTeam 0..1 -- 0..* RescueIncident (bi-directional).
    // RescueTeam is the class responsible for keeping both sides consistent.
    private List<RescueIncident> activeIncidents = new ArrayList<>();

    public RescueTeam(String teamId, int maxSimultaneousIncidents) throws InvalidTeamException {
        if (teamId == null || teamId.trim().isEmpty()) {
            throw new InvalidTeamException("the team ID cannot be blank");
        }
        if (maxSimultaneousIncidents <= 0) {
            throw new InvalidTeamException("team " + teamId.trim()
                    + " must be able to handle at least 1 incident at a time");
        }
        this.teamId = teamId.trim().toUpperCase();
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
    }

    // A team needs at least one animal category and at least one member before it can be used
    public void checkComplete() throws InvalidTeamException {
        if (animalCategories.isEmpty()) {
            throw new InvalidTeamException("team " + teamId + " has no animal categories");
        }
        if (members.isEmpty()) {
            throw new InvalidTeamException("team " + teamId + " has no members");
        }
    }

    // Only the animal types the system supports can be added
    public void addAnimalCategory(String category) throws InvalidTeamException {
        String value = category.trim();
        if (value.isEmpty()) {
            return;
        }
        boolean valid = false;
        for (String type : ANIMAL_CATEGORIES) {
            if (type.equalsIgnoreCase(value)) {
                valid = true;
            }
        }
        if (!valid) {
            throw new InvalidTeamException("\"" + value + "\" is not a valid animal category "
                    + "(Bird, Mammal, Reptile or Amphibian)");
        }
        if (!canHandle(value)) {
            animalCategories.add(value);
        }
    }

    public void addSkill(String skill) {
        if (!skill.trim().isEmpty() && !hasSkill(skill)) {
            skills.add(skill.trim());
        }
    }

    // Aggregation: the member is created outside and passed in
    public void addMember(TeamMember member) {
        members.add(member);
    }

    // Aggregation: the equipment is created outside and passed in
    public void addEquipment(Equipment item) {
        if (!hasEquipment(item.getName())) {
            equipment.add(item);
        }
    }

    public boolean canHandle(String animalType) {
        return containsIgnoreCase(animalCategories, animalType);
    }

    public boolean hasSkill(String skill) {
        return containsIgnoreCase(skills, skill);
    }

    public boolean hasEquipment(String equipmentName) {
        for (Equipment item : equipment) {
            if (item.getName().equalsIgnoreCase(equipmentName.trim())) {
                return true;
            }
        }
        return false;
    }

    // Returns the required items this team does not have (empty list = has everything)
    public List<String> getMissingEquipment(List<String> required) {
        List<String> missing = new ArrayList<>();
        for (String item : required) {
            if (!hasEquipment(item)) {
                missing.add(item);
            }
        }
        return missing;
    }

    private boolean containsIgnoreCase(List<String> list, String value) {
        for (String item : list) {
            if (item.equalsIgnoreCase(value.trim())) {
                return true;
            }
        }
        return false;
    }

    public synchronized int getActiveIncidentCount() {
        return activeIncidents.size();
    }

    public synchronized boolean hasCapacity() {
        return activeIncidents.size() < maxSimultaneousIncidents;
    }

    // Concurrency: synchronized, so the checks and the update happen as one step.
    // Without it, two threads could both see one free slot and both take it (a race condition).
    public synchronized void assignIncident(RescueIncident incident)
            throws TeamUnavailableException, MissingEquipmentException {
        if (status == TeamStatus.UNAVAILABLE) {
            throw new TeamUnavailableException(teamId, "the team is marked unavailable");
        }
        if (!hasCapacity()) {
            throw new TeamUnavailableException(teamId, "the team is already handling the maximum of "
                    + maxSimultaneousIncidents + " incident(s)");
        }
        List<String> missing = getMissingEquipment(incident.getRequiredEquipment());
        if (!missing.isEmpty()) {
            throw new MissingEquipmentException(teamId, String.join(", ", missing));
        }
        activeIncidents.add(incident);
        incident.linkTeam(this);          // keep both ends of the association consistent
        refreshStatus();
    }

    // The incident goes back to Pending Assignment or is cancelled: unlink both sides
    public synchronized void withdrawIncident(RescueIncident incident) {
        activeIncidents.remove(incident);
        incident.unlinkTeam();
        refreshStatus();
    }

    // The incident is completed: it no longer counts towards the workload,
    // but the incident keeps a record of which team handled it
    public synchronized void completeIncident(RescueIncident incident) {
        activeIncidents.remove(incident);
        refreshStatus();
    }

    // package-private: re-links an active incident loaded from the CSV file (no checks needed)
    synchronized void restoreIncident(RescueIncident incident) {
        activeIncidents.add(incident);
        incident.linkTeam(this);
        refreshStatus();
    }

    public synchronized void markUnavailable() {
        status = TeamStatus.UNAVAILABLE;
    }

    public synchronized void markAvailable() {
        status = TeamStatus.AVAILABLE;
        refreshStatus();
    }

    private void refreshStatus() {
        if (status != TeamStatus.UNAVAILABLE) {
            status = activeIncidents.isEmpty() ? TeamStatus.AVAILABLE : TeamStatus.ASSIGNED;
        }
    }

    public String getTeamId() { return teamId; }
    public int getMaxSimultaneousIncidents() { return maxSimultaneousIncidents; }
    public synchronized TeamStatus getStatus() { return status; }
    public List<String> getAnimalCategories() { return new ArrayList<>(animalCategories); }
    public List<String> getSkills() { return new ArrayList<>(skills); }
    public List<TeamMember> getMembers() { return new ArrayList<>(members); }
    public List<Equipment> getEquipment() { return new ArrayList<>(equipment); }
    public synchronized List<RescueIncident> getActiveIncidents() { return new ArrayList<>(activeIncidents); }

    public String getDetails() {
        List<String> memberNames = new ArrayList<>();
        for (TeamMember member : members) {
            memberNames.add(member.getName());
        }
        List<String> equipmentNames = new ArrayList<>();
        for (Equipment item : equipment) {
            equipmentNames.add(item.getName());
        }
        List<String> incidentIds = new ArrayList<>();
        for (RescueIncident incident : getActiveIncidents()) {
            incidentIds.add(incident.getIncidentId());        // IDs only, never the whole incident
        }
        return "Team " + teamId + " [" + getStatus() + "]"
                + "\n  Workload:          " + getActiveIncidentCount() + " of " + maxSimultaneousIncidents
                + (incidentIds.isEmpty() ? "" : " " + incidentIds)
                + "\n  Animal categories: " + String.join(", ", animalCategories)
                + "\n  Skills:            " + String.join(", ", skills)
                + "\n  Equipment:         " + (equipmentNames.isEmpty() ? "None" : String.join(", ", equipmentNames))
                + "\n  Members:           " + (memberNames.isEmpty() ? "None" : String.join(", ", memberNames));
    }

    @Override
    public String toString() {
        return String.format("%-5s %-11s workload %d/%d  handles %s", teamId, getStatus(),
                getActiveIncidentCount(), maxSimultaneousIncidents, String.join(", ", animalCategories));
    }
}
