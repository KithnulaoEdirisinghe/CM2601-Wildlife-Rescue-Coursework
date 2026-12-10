// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RescueIncidentTest {

    private final Reporter reporter = new Reporter("Test Reporter", "0771234567");

    @BeforeEach
    void setUp() {
        TestData.useTestFiles();
    }

    @Test
    void newIncidentsGetDifferentIds() throws Exception {
        RescueIncident first = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        RescueIncident second = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        assertNotEquals(first.getIncidentId(), second.getIncidentId());
        assertTrue(first.getIncidentId().startsWith("INC"));
    }

    @Test
    void newIncidentStartsPendingAssignment() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals("-", incident.getAssignedTeamId());
    }

    @Test
    void rejectsAnInvalidAnimalType() {
        assertThrows(InvalidAnimalTypeException.class,
                () -> TestData.makeIncident("Dragon", "INJURED", 1, "ROAD", false));
    }

    @Test
    void rejectsAMissingLocation() {
        assertThrows(MissingLocationException.class, () -> new RescueIncident("Bird", "INJURED", 1, "  ",
                "ROAD", false, new ArrayList<>(), reporter));
    }

    @Test
    void rejectsZeroAnimals() {
        assertThrows(InvalidPriorityException.class,
                () -> TestData.makeIncident("Bird", "INJURED", 0, "ROAD", false));
    }

    @Test
    void rejectsAnUnknownCondition() {
        assertThrows(InvalidPriorityException.class,
                () -> TestData.makeIncident("Bird", "SLEEPY", 1, "ROAD", false));
    }

    @Test
    void createsTheCorrectAnimalSubclass() throws Exception {
        RescueIncident incident = TestData.makeIncident("reptile", "TRAPPED", 1, "ROAD", false);
        assertTrue(incident.getAnimal() instanceof Reptile);
        assertEquals("Reptile handling", incident.getAnimal().getRequiredSkill());
    }

    @Test
    void allowsOnlyValidStatusChanges() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        assertTrue(incident.canChangeTo(IncidentStatus.ASSIGNED));
        assertTrue(incident.canChangeTo(IncidentStatus.CANCELLED));
        assertFalse(incident.canChangeTo(IncidentStatus.COMPLETED));
        assertThrows(InvalidStatusException.class, () -> incident.setStatus(IncidentStatus.COMPLETED));
    }

    @Test
    void sortsHigherPriorityFirst() throws Exception {
        PriorityCalculator calculator = new PriorityCalculator();
        RescueIncident low = TestData.makeIncident("Bird", "DISPLACED", 1, "PARK", false);
        RescueIncident critical = TestData.makeIncident("Mammal", "INJURED", 2, "ROAD", true);
        calculator.assess(low);
        calculator.assess(critical);
        List<RescueIncident> list = new ArrayList<>(List.of(low, critical));
        Collections.sort(list);
        assertSame(critical, list.get(0));
    }

    @Test
    void equipmentGetterReturnsACopy() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false, "Ladder");
        incident.getRequiredEquipment().add("Net");
        assertEquals(1, incident.getRequiredEquipment().size());
    }
}
