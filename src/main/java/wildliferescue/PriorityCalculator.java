// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Calculates an incident's priority score (0-100) and classifies it.
// Each factor has its own small method, so every rule is easy to test on its own.
public class PriorityCalculator {

    public int conditionPoints(AnimalCondition condition) {
        switch (condition) {
            case INJURED:
                return 30;
            case TRAPPED:
                return 25;
            case ABANDONED:
                return 15;
            case DISPLACED:
                return 10;
            default:
                return 0;
        }
    }

    public int dangerPoints(boolean immediateDanger) {
        return immediateDanger ? 30 : 0;
    }

    public int countPoints(int numberOfAnimals) {
        if (numberOfAnimals >= 5) {
            return 20;
        } else if (numberOfAnimals >= 2) {
            return 10;
        }
        return 0;
    }

    public int locationPoints(LocationType locationType) {
        switch (locationType) {
            case ROAD:
                return 20;
            case ROOFTOP:
            case WATER:
                return 15;
            case RESIDENTIAL:
                return 10;
            case PARK:
                return 5;
            default:
                return 0;
        }
    }

    // Method overloading: same name, different parameter lists
    public int calculateScore(AnimalCondition condition, boolean immediateDanger, int numberOfAnimals,
                              LocationType locationType) {
        return conditionPoints(condition) + dangerPoints(immediateDanger)
                + countPoints(numberOfAnimals) + locationPoints(locationType);
    }

    public int calculateScore(RescueIncident incident) {
        Animal animal = incident.getAnimal();
        return calculateScore(animal.getCondition(), incident.isImmediateDanger(),
                animal.getNumberOfAnimals(), incident.getLocationType());
    }

    public PriorityLevel classify(int score) {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("A priority score must be between 0 and 100");
        }
        if (score >= 70) {
            return PriorityLevel.CRITICAL;
        } else if (score >= 50) {
            return PriorityLevel.HIGH;
        } else if (score >= 30) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }

    // Assess Incident Priority use case: calculate, classify and store the result on the incident
    public PriorityLevel assess(RescueIncident incident) {
        int score = calculateScore(incident);
        PriorityLevel level = classify(score);
        incident.setPriority(score, level);
        return level;
    }
}
