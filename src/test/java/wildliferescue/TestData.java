// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.io.File;
import java.util.List;

// Helper methods that build test objects, so each test stays short
class TestData {

    // Tests never touch the real data or log files
    static void useTestFiles() {
        new File("testdata").mkdirs();
        AuditLogger.setLogFile("testdata/test_audit_log.txt");
    }

    static RescueIncident makeIncident(String animalType, String condition, int count, String locationType,
                                       boolean danger, String... equipment) throws Exception {
        return new RescueIncident(animalType, condition, count, "Test Street", locationType, danger,
                List.of(equipment), new Reporter("Test Reporter", "0771234567"));
    }

    static RescueTeam makeTeam(String teamId, int max, String category, String skill, String... equipment)
            throws InvalidTeamException {
        RescueTeam team = new RescueTeam(teamId, max);
        team.addAnimalCategory(category);
        team.addSkill(skill);
        team.addMember(new TeamMember("Test Member", "0770000000"));
        for (String item : equipment) {
            team.addEquipment(new Equipment(item));
        }
        return team;
    }

    static RescueCoordinator makeCoordinator() {
        return new RescueCoordinator("S001", "Test Coordinator", "0710000000");
    }
}
