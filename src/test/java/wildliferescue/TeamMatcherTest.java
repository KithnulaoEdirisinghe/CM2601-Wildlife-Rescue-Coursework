// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TeamMatcherTest {

    private TeamMatcher matcher;
    private RescueIncident birdNeedingLadder;

    @BeforeEach
    void setUp() throws Exception {
        TestData.useTestFiles();
        matcher = new TeamMatcher();
        birdNeedingLadder = TestData.makeIncident("Bird", "TRAPPED", 1, "ROOFTOP", false, "Ladder");
    }

    @Test
    void acceptsATeamThatMeetsEveryRule() throws Exception {
        RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling", "Ladder");
        assertTrue(matcher.isSuitable(team, birdNeedingLadder));
    }

    @Test
    void rejectsTheWrongAnimalType() throws Exception {
        RescueTeam team = TestData.makeTeam("T02", 2, "Mammal", "Bird handling", "Ladder");
        assertFalse(matcher.isSuitable(team, birdNeedingLadder));
    }

    @Test
    void rejectsAMissingSkill() throws Exception {
        RescueTeam team = TestData.makeTeam("T03", 2, "Bird", "Climbing", "Ladder");
        assertFalse(matcher.isSuitable(team, birdNeedingLadder));
    }

    @Test
    void rejectsMissingEquipment() throws Exception {
        RescueTeam team = TestData.makeTeam("T04", 2, "Bird", "Bird handling", "Net");
        assertTrue(matcher.getMismatchReason(team, birdNeedingLadder).contains("Ladder"));
    }

    @Test
    void rejectsAnUnavailableTeam() throws Exception {
        RescueTeam team = TestData.makeTeam("T05", 2, "Bird", "Bird handling", "Ladder");
        team.markUnavailable();
        assertFalse(matcher.isSuitable(team, birdNeedingLadder));
    }

    @Test
    void rejectsATeamAtMaximumWorkload() throws Exception {
        RescueTeam team = TestData.makeTeam("T06", 1, "Bird", "Bird handling", "Ladder");
        team.assignIncident(TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false));
        assertFalse(matcher.isSuitable(team, birdNeedingLadder));
    }

    @Test
    void returnsAnEmptyListWhenNothingMatches() throws Exception {
        RescueTeam team = TestData.makeTeam("T07", 2, "Reptile", "Reptile handling");
        assertTrue(matcher.findSuitableTeams(birdNeedingLadder, List.of(team)).isEmpty());
    }

    @Test
    void putsTheTeamWithTheLowestWorkloadFirst() throws Exception {
        RescueTeam busy = TestData.makeTeam("T08", 3, "Bird", "Bird handling", "Ladder");
        busy.assignIncident(TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false));
        RescueTeam free = TestData.makeTeam("T09", 3, "Bird", "Bird handling", "Ladder");
        List<RescueTeam> result = matcher.findSuitableTeams(birdNeedingLadder, List.of(busy, free));
        assertEquals(2, result.size());
        assertSame(free, result.get(0));
    }
}
