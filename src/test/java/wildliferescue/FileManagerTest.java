// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// File integrity checks: data written to CSV must come back exactly the same
class FileManagerTest {

    private static final String TEAMS = "testdata/teams_test.csv";
    private static final String INCIDENTS = "testdata/incidents_test.csv";

    private FileManager fileManager;

    @BeforeEach
    void setUp() {
        TestData.useTestFiles();
        fileManager = new FileManager();
    }

    private void writeFile(String path, String... lines) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    @Test
    void savedDataLoadsBackTheSame() throws Exception {
        IncidentManager original = new IncidentManager();
        RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling", "Ladder");
        team.addMember(new TeamMember("Nimal Perera", "0771234567"));
        original.addTeam(team);
        RescueIncident incident = TestData.makeIncident("Bird", "TRAPPED", 3, "ROOFTOP", true, "Ladder");
        original.reportIncident(incident);
        original.assignTeam(incident, team, TestData.makeCoordinator());

        fileManager.saveTeams(TEAMS, original.getTeams());
        fileManager.saveIncidents(INCIDENTS, original.getIncidents());

        IncidentManager reloaded = new IncidentManager();
        assertEquals(1, fileManager.loadTeams(TEAMS, reloaded));
        assertEquals(1, fileManager.loadIncidents(INCIDENTS, reloaded));

        RescueIncident copy = reloaded.findIncident(incident.getIncidentId());
        assertNotNull(copy);
        assertEquals("Bird", copy.getAnimal().getAnimalType());
        assertEquals(AnimalCondition.TRAPPED, copy.getAnimal().getCondition());
        assertEquals(3, copy.getAnimal().getNumberOfAnimals());
        assertEquals(LocationType.ROOFTOP, copy.getLocationType());
        assertTrue(copy.isImmediateDanger());
        assertEquals(incident.getRequiredEquipment(), copy.getRequiredEquipment());
        assertEquals(IncidentStatus.ASSIGNED, copy.getStatus());
        assertEquals(incident.getReportedAtText(), copy.getReportedAtText());

        RescueTeam teamCopy = reloaded.findTeam("T01");
        assertEquals(1, teamCopy.getActiveIncidentCount());            // the link was restored
        assertSame(teamCopy, copy.getAssignedTeam());
        assertEquals(2, teamCopy.getMembers().size());                 // both members were saved
        assertEquals("Nimal Perera", teamCopy.getMembers().get(1).getName());
    }

    @Test
    void badLinesAreSkippedAndTheRestStillLoad() throws Exception {
        writeFile(TEAMS,
                "teamId,maxIncidents,status,animalCategories,skills,equipment,members",
                "T01,2,AVAILABLE,Bird,Bird handling,Ladder,Nimal:0771234567",
                "T02,zero,AVAILABLE,Bird,Bird handling,Ladder,None",            // not a number
                "T03,2,AVAILABLE,None,Bird handling,Ladder,None",               // no animal category
                "T04,2,AVAILABLE,Bird");                                        // too few fields
        writeFile(INCIDENTS,
                "incidentId,animalType,condition,numberOfAnimals,location,locationType,immediateDanger,"
                        + "requiredEquipment,reporterName,reporterContact,status,assignedTeamId,reportedAt",
                "INC500,Bird,INJURED,1,Main Street,ROAD,Yes,None,Ann,0771111111,PENDING_ASSIGNMENT,-,2026-11-28 09:00",
                "INC501,Dragon,INJURED,1,Main Street,ROAD,Yes,None,Ann,0771111111,PENDING_ASSIGNMENT,-,2026-11-28 09:00",
                "INC502,Bird,INJURED,1,,ROAD,Yes,None,Ann,0771111111,PENDING_ASSIGNMENT,-,2026-11-28 09:00",
                "INC500,Bird,INJURED,1,Main Street,ROAD,Yes,None,Ann,0771111111,PENDING_ASSIGNMENT,-,2026-11-28 09:00",
                "INC503,Bird,INJURED,1,Main Street,ROAD,Maybe,None,Ann,0771111111,PENDING_ASSIGNMENT,-,2026-11-28 09:00",
                "INC504,Bird,INJURED,1,Main Street,ROAD,Yes,None,Ann,0771111111,PENDING_ASSIGNMENT,-,28/11/2026");

        IncidentManager manager = new IncidentManager();
        assertEquals(1, fileManager.loadTeams(TEAMS, manager));
        assertEquals(1, fileManager.loadIncidents(INCIDENTS, manager));
        assertNotNull(manager.findIncident("INC500"));
        assertEquals(8, fileManager.getSkippedLineCount());         // 3 bad team lines + 5 bad incident lines
    }

    @Test
    void aMissingFileThrowsIOException() {
        IncidentManager manager = new IncidentManager();
        assertThrows(IOException.class, () -> fileManager.loadTeams("testdata/does_not_exist.csv", manager));
    }

    @Test
    void reportListsCompletedAndPendingIncidents() throws Exception {
        IncidentManager manager = new IncidentManager();
        RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling");
        RescueIncident done = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false);
        RescueIncident waiting = TestData.makeIncident("Bird", "TRAPPED", 1, "PARK", false);
        manager.reportIncident(done);
        manager.reportIncident(waiting);
        manager.assignTeam(done, team, TestData.makeCoordinator());
        manager.updateStatus(done, IncidentStatus.IN_PROGRESS);
        manager.updateStatus(done, IncidentStatus.COMPLETED);

        fileManager.writeReport("testdata/report_test.txt", manager);

        String report = Files.readString(Path.of("testdata/report_test.txt"));
        assertTrue(report.contains("COMPLETED INCIDENTS (1)"));
        assertTrue(report.contains("PENDING INCIDENTS"));
        assertTrue(report.contains(done.getIncidentId()));
        assertTrue(report.contains(waiting.getIncidentId()));
    }
}
