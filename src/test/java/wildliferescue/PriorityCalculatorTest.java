// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PriorityCalculatorTest {

    private PriorityCalculator calculator;

    @BeforeEach
    void setUp() {
        TestData.useTestFiles();
        calculator = new PriorityCalculator();
    }

    @Test
    void conditionPointsMatchTheScoringTable() {
        assertEquals(30, calculator.conditionPoints(AnimalCondition.INJURED));
        assertEquals(25, calculator.conditionPoints(AnimalCondition.TRAPPED));
        assertEquals(15, calculator.conditionPoints(AnimalCondition.ABANDONED));
        assertEquals(10, calculator.conditionPoints(AnimalCondition.DISPLACED));
    }

    @Test
    void immediateDangerAddsThirtyPoints() {
        assertEquals(30, calculator.dangerPoints(true));
        assertEquals(0, calculator.dangerPoints(false));
    }

    @Test
    void countPointsChangeAtTwoAndFiveAnimals() {
        assertEquals(0, calculator.countPoints(1));
        assertEquals(10, calculator.countPoints(2));
        assertEquals(10, calculator.countPoints(4));
        assertEquals(20, calculator.countPoints(5));
    }

    @Test
    void locationPointsMatchTheScoringTable() {
        assertEquals(20, calculator.locationPoints(LocationType.ROAD));
        assertEquals(15, calculator.locationPoints(LocationType.ROOFTOP));
        assertEquals(15, calculator.locationPoints(LocationType.WATER));
        assertEquals(10, calculator.locationPoints(LocationType.RESIDENTIAL));
        assertEquals(5, calculator.locationPoints(LocationType.PARK));
        assertEquals(0, calculator.locationPoints(LocationType.OTHER));
    }

    @Test
    void classifiesScoresAtEachBoundary() {
        assertEquals(PriorityLevel.LOW, calculator.classify(29));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(30));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(49));
        assertEquals(PriorityLevel.HIGH, calculator.classify(50));
        assertEquals(PriorityLevel.HIGH, calculator.classify(69));
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(70));
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(100));
    }

    @Test
    void rejectsScoresOutsideZeroToHundred() {
        assertThrows(IllegalArgumentException.class, () -> calculator.classify(-1));
        assertThrows(IllegalArgumentException.class, () -> calculator.classify(101));
    }

    @Test
    void bothOverloadedVersionsGiveTheSameScore() throws Exception {
        RescueIncident incident = TestData.makeIncident("Mammal", "INJURED", 2, "ROAD", true);
        int fromIncident = calculator.calculateScore(incident);
        int fromValues = calculator.calculateScore(AnimalCondition.INJURED, true, 2, LocationType.ROAD);
        assertEquals(90, fromIncident);
        assertEquals(fromValues, fromIncident);
    }

    @Test
    void assessStoresScoreAndLevelOnTheIncident() throws Exception {
        RescueIncident incident = TestData.makeIncident("Bird", "DISPLACED", 1, "PARK", false);
        PriorityLevel level = calculator.assess(incident);
        assertEquals(PriorityLevel.LOW, level);
        assertEquals(15, incident.getPriorityScore());
        assertEquals(PriorityLevel.LOW, incident.getPriorityLevel());
    }
}
