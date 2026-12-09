// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// A reported incident involving one or more animals.
// Realization: implements Comparable so incidents can be ordered by priority (Critical first).
public class RescueIncident implements Comparable<RescueIncident> {
    // Concurrency: thread-safe counter, so two report threads never get the same incident ID
    private static final AtomicInteger counter = new AtomicInteger(0);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private String incidentId;
    private Animal animal;                           // composition: created inside this class
    private String location;
    private LocationType locationType;
    private boolean immediateDanger;
    private List<String> requiredEquipment = new ArrayList<>();
    private Reporter reporter;                       // association (one-way)
    private LocalDateTime reportedAt;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private RescueTeam assignedTeam;                 // association (bi-directional with RescueTeam)
    private RescueCoordinator assignedBy;            // association (one-way)

    // Constructor 1 (overloaded): a brand-new report. The system generates the unique ID.
    public RescueIncident(String animalType, String condition, int numberOfAnimals, String location,
                          String locationType, boolean immediateDanger, List<String> requiredEquipment,
                          Reporter reporter)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException {
        setDetails(animalType, condition, numberOfAnimals, location, locationType, immediateDanger,
                requiredEquipment, reporter);
        // the ID is only taken once the details are valid, so no numbers are wasted
        this.incidentId = String.format("INC%03d", counter.incrementAndGet());
        this.reportedAt = LocalDateTime.now();
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    // Constructor 2 (overloaded): an existing incident loaded from the CSV file
    public RescueIncident(String incidentId, String animalType, String condition, int numberOfAnimals,
                          String location, String locationType, boolean immediateDanger,
                          List<String> requiredEquipment, Reporter reporter, IncidentStatus status,
                          LocalDateTime reportedAt)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException {
        setDetails(animalType, condition, numberOfAnimals, location, locationType, immediateDanger,
                requiredEquipment, reporter);
        this.incidentId = checkId(incidentId);
        this.status = status;
        this.reportedAt = reportedAt;
    }

    // Validation happens here, inside the class that owns the data, by throwing exceptions
    private void setDetails(String animalType, String condition, int numberOfAnimals, String location,
                            String locationType, boolean immediateDanger, List<String> requiredEquipment,
                            Reporter reporter)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException {
        if (location == null || location.trim().isEmpty()) {
            throw new MissingLocationException();
        }
        if (numberOfAnimals <= 0) {
            throw new InvalidPriorityException("the number of animals must be at least 1");
        }
        AnimalCondition parsedCondition = parseCondition(condition);
        this.locationType = parseLocationType(locationType);
        this.animal = createAnimal(animalType, parsedCondition, numberOfAnimals);
        this.location = location.trim();
        this.immediateDanger = immediateDanger;
        for (String item : requiredEquipment) {
            if (!item.trim().isEmpty() && !item.trim().equalsIgnoreCase("None")) {
                this.requiredEquipment.add(item.trim());
            }
        }
        this.reporter = reporter;
    }

    // Composition: the whole (RescueIncident) creates its part (Animal) from the raw report data.
    // Returns the parent type Animal but creates the correct subclass (polymorphism).
    private static Animal createAnimal(String animalType, AnimalCondition condition, int numberOfAnimals)
            throws InvalidAnimalTypeException {
        if (animalType == null) {
            throw new InvalidAnimalTypeException("");
        }
        String type = animalType.trim();
        if (type.equalsIgnoreCase("Bird")) {
            return new Bird(condition, numberOfAnimals);
        } else if (type.equalsIgnoreCase("Mammal")) {
            return new Mammal(condition, numberOfAnimals);
        } else if (type.equalsIgnoreCase("Reptile")) {
            return new Reptile(condition, numberOfAnimals);
        } else if (type.equalsIgnoreCase("Amphibian")) {
            return new Amphibian(condition, numberOfAnimals);
        }
        throw new InvalidAnimalTypeException(type);
    }

    // Conversion: text -> enum. An unknown value becomes a custom exception.
    private static AnimalCondition parseCondition(String condition) throws InvalidPriorityException {
        if (condition == null) {
            throw new InvalidPriorityException("the animal condition is missing");
        }
        try {
            return AnimalCondition.valueOf(condition.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("unknown animal condition \"" + condition.trim() + "\"");
        }
    }

    private static LocationType parseLocationType(String locationType) throws InvalidPriorityException {
        if (locationType == null) {
            throw new InvalidPriorityException("the location type is missing");
        }
        try {
            return LocationType.valueOf(locationType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidPriorityException("unknown location type \"" + locationType.trim() + "\"");
        }
    }

    // Checks a loaded ID looks like INC001 and moves the counter past it,
    // so incidents reported later never reuse a loaded ID
    private static synchronized String checkId(String incidentId) {
        String id = (incidentId == null) ? "" : incidentId.trim().toUpperCase();
        if (!id.startsWith("INC") || id.length() < 4) {
            throw new IllegalArgumentException("incident ID \"" + id + "\" must look like INC001");
        }
        int number = Integer.parseInt(id.substring(3));   // NumberFormatException if not digits
        if (number > counter.get()) {
            counter.set(number);
        }
        return id;
    }

    // Business rule: which status changes are allowed
    public boolean canChangeTo(IncidentStatus newStatus) {
        switch (status) {
            case PENDING_ASSIGNMENT:
                return newStatus == IncidentStatus.ASSIGNED || newStatus == IncidentStatus.CANCELLED;
            case ASSIGNED:
                return newStatus == IncidentStatus.IN_PROGRESS || newStatus == IncidentStatus.PENDING_ASSIGNMENT
                        || newStatus == IncidentStatus.CANCELLED;
            case IN_PROGRESS:
                return newStatus == IncidentStatus.COMPLETED;
            default:
                return false;      // COMPLETED and CANCELLED are final
        }
    }

    // package-private: status changes go through IncidentManager
    void setStatus(IncidentStatus newStatus) throws InvalidStatusException {
        if (!canChangeTo(newStatus)) {
            throw new InvalidStatusException(incidentId, status, newStatus);
        }
        status = newStatus;
    }

    // package-private: called only by RescueTeam, which keeps both sides of the association consistent
    void linkTeam(RescueTeam team) {
        this.assignedTeam = team;
    }

    void unlinkTeam() {
        this.assignedTeam = null;
        this.assignedBy = null;
    }

    void setAssignedBy(RescueCoordinator coordinator) {
        this.assignedBy = coordinator;
    }

    // package-private: set by PriorityCalculator
    void setPriority(int score, PriorityLevel level) {
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    // Comparable: higher priority score first, then the older report, then the ID
    @Override
    public int compareTo(RescueIncident other) {
        if (this.priorityScore != other.priorityScore) {
            return Integer.compare(other.priorityScore, this.priorityScore);
        }
        if (!this.reportedAt.equals(other.reportedAt)) {
            return this.reportedAt.compareTo(other.reportedAt);
        }
        return this.incidentId.compareTo(other.incidentId);
    }

    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public String getLocation() { return location; }
    public LocationType getLocationType() { return locationType; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getRequiredEquipment() { return new ArrayList<>(requiredEquipment); }
    public Reporter getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public String getReportedAtText() { return reportedAt.format(TIME_FORMAT); }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriorityLevel() { return priorityLevel; }
    public IncidentStatus getStatus() { return status; }
    public RescueTeam getAssignedTeam() { return assignedTeam; }
    public RescueCoordinator getAssignedBy() { return assignedBy; }

    // Prints only the team's ID, never the whole team object (avoids endless toString recursion)
    public String getAssignedTeamId() {
        return (assignedTeam == null) ? "-" : assignedTeam.getTeamId();
    }

    public String getDetails() {
        String requirements = requiredEquipment.isEmpty() ? "None" : String.join(", ", requiredEquipment);
        String assignedByText = (assignedBy == null) ? "" : " (assigned by " + assignedBy.getName() + ")";
        return "Incident " + incidentId
                + "\n  Animal:               " + animal
                + "\n  Skill needed:         " + animal.getRequiredSkill()
                + "\n  Location:             " + location + " [" + locationType + "]"
                + "\n  Immediate danger:     " + (immediateDanger ? "Yes" : "No")
                + "\n  Special requirements: " + requirements
                + "\n  Reported by:          " + reporter
                + "\n  Reported at:          " + getReportedAtText()
                + "\n  Priority:             " + priorityLevel + " (score " + priorityScore + ")"
                + "\n  Status:               " + status
                + "\n  Assigned team:        " + getAssignedTeamId() + assignedByText;
    }

    @Override
    public String toString() {
        String shortLocation = location.length() > 22 ? location.substring(0, 19) + "..." : location;
        return String.format("%-7s %-9s %-26s %-22s %-19s %s", incidentId,
                (priorityLevel == null ? "-" : priorityLevel), animal, shortLocation, status, getAssignedTeamId());
    }
}
