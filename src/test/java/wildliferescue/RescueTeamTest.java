// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RescueTeamTest {

    private RescueTeam team;

    @BeforeEach
    void setUp() throws Exception {
        TestData.useTestFiles();
        team = TestData.makeTeam("T01", 1, "Bird", "Bird handling", "Ladder");
    }

    @Test
    void rejectsAZeroMaximumWorkload() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("T09", 0));
    }

    @Test
    void rejectsABlankTeamId() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(" ", 2));
    }

    @Test
    void needsAtLeastOneAnimalCategory() throws Exception {
        RescueTeam empty = new RescueTeam("T09", 2);
        assertThrows(InvalidTeamException.class, () -> empty.checkComplete());
    }

    @Test
    void needsAtLeastOneMember() throws Exception {
        RescueTeam noMembers = new RescueTeam("T09", 2);
        noMembers.addAnimalCategory("Bird");
        assertThrows(InvalidTeamException.class, () -> noMembers.checkComplete());
    }

    @Test
    void rejectsAnUnknownAnimalCategory() {
        assertThrows(InvalidTeamException.class, () -> team.addAnimalCategory("Dragon"));
    }

    @Test
    void assigningLinksBothSides() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false, "Ladder");
        team.assignIncident(incident);
        assertEquals(1, team.getActiveIncidentCount());
        assertSame(team, incident.getAssignedTeam());
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
    }

    @Test
    void throwsWhenTheTeamIsUnavailable() throws Exception {
        team.markUnavailable();
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        assertThrows(TeamUnavailableException.class, () -> team.assignIncident(incident));
    }

    @Test
    void throwsWhenTheTeamIsFull() throws Exception {
        team.assignIncident(TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false));
        RescueIncident second = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        assertThrows(TeamUnavailableException.class, () -> team.assignIncident(second));
    }

    @Test
    void throwsWhenEquipmentIsMissing() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false, "Animal carrier");
        assertThrows(MissingEquipmentException.class, () -> team.assignIncident(incident));
        assertEquals(0, team.getActiveIncidentCount());
    }

    @Test
    void withdrawingUnlinksBothSides() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        team.assignIncident(incident);
        team.withdrawIncident(incident);
        assertEquals(0, team.getActiveIncidentCount());
        assertNull(incident.getAssignedTeam());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void completingFreesCapacityButKeepsTheRecord() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        team.assignIncident(incident);
        team.completeIncident(incident);
        assertTrue(team.hasCapacity());
        assertSame(team, incident.getAssignedTeam());
    }
}
