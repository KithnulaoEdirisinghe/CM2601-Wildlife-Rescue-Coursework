// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentManagerTest {

    private IncidentManager manager;
    private RescueCoordinator coordinator;

    @BeforeEach
    void setUp() {
        TestData.useTestFiles();
        manager = new IncidentManager();
        coordinator = TestData.makeCoordinator();
    }

    @Test
    void rejectsADuplicateIncidentId() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        manager.addIncident(incident);
        assertThrows(DuplicateIncidentException.class, () -> manager.addIncident(incident));
    }

    @Test
    void rejectsADuplicateTeamId() throws Exception {
        manager.addTeam(TestData.makeTeam("T01", 2, "Bird", "Bird handling"));
        assertThrows(InvalidTeamException.class,
                () -> manager.addTeam(TestData.makeTeam("t01", 2, "Mammal", "Mammal handling")));
    }

    @Test
    void reportingAnIncidentAssessesItsPriority() throws Exception {
        RescueIncident incident = TestData.makeIncident("Mammal", "INJURED", 2, "ROAD", true);
        assertEquals(PriorityLevel.CRITICAL, manager.reportIncident(incident));
        assertSame(incident, manager.findIncident(incident.getIncidentId()));
    }

    @Test
    void pendingListPutsCriticalIncidentsFirst() throws Exception {
        RescueIncident low = TestData.makeIncident("Bird", "DISPLACED", 1, "PARK", false);
        RescueIncident critical = TestData.makeIncident("Mammal", "INJURED", 2, "ROAD", true);
        manager.reportIncident(low);
        manager.reportIncident(critical);
        List<RescueIncident> pending = manager.getPendingIncidents();
        assertSame(critical, pending.get(0));
        assertSame(low, pending.get(1));
    }

    @Test
    void assigningATeamUpdatesTheIncident() throws Exception {
        RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling");
        manager.addTeam(team);
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        manager.reportIncident(incident);

        manager.assignTeam(incident, team, coordinator);

        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("T01", incident.getAssignedTeamId());
        assertSame(coordinator, incident.getAssignedBy());
    }

    @Test
    void cannotAssignAnIncidentThatIsNotPending() throws Exception {
        RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling");
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        manager.reportIncident(incident);
        manager.updateStatus(incident, IncidentStatus.CANCELLED);
        assertThrows(InvalidStatusException.class, () -> manager.assignTeam(incident, team, coordinator));
    }

    @Test
    void completingAnIncidentFreesTheTeam() throws Exception {
        RescueTeam team = TestData.makeTeam("T01", 1, "Bird", "Bird handling");
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        manager.reportIncident(incident);
        manager.assignTeam(incident, team, coordinator);
        manager.updateStatus(incident, IncidentStatus.IN_PROGRESS);
        manager.updateStatus(incident, IncidentStatus.COMPLETED);
        assertTrue(team.hasCapacity());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void assignedCanOnlyBeReachedThroughAssignTeam() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        manager.reportIncident(incident);
        assertThrows(InvalidStatusException.class, () -> manager.updateStatus(incident, IncidentStatus.ASSIGNED));
    }

    @Test
    void autoAssignGivesTheOnlyFreeTeamToTheCriticalIncident() throws Exception {
        manager.addTeam(TestData.makeTeam("T01", 1, "Bird", "Bird handling"));
        RescueIncident low = TestData.makeIncident("Bird", "DISPLACED", 1, "PARK", false);
        RescueIncident critical = TestData.makeIncident("Bird", "INJURED", 5, "ROAD", true);
        manager.reportIncident(low);
        manager.reportIncident(critical);

        int assigned = manager.autoAssignPending(coordinator);

        assertEquals(1, assigned);
        assertEquals(IncidentStatus.ASSIGNED, critical.getStatus());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, low.getStatus());
    }
}
