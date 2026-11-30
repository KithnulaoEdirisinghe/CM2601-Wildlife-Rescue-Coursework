// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a Amphibian is a kind of Animal
public class Amphibian extends Animal {

    // package-private: created only by RescueIncident (composition)
    Amphibian(AnimalCondition condition, int numberOfAnimals) {
        super(condition, numberOfAnimals);
    }

    @Override
    public String getAnimalType() {
        return "Amphibian";
    }

    @Override
    public String getRequiredSkill() {
        return "Amphibian handling";
    }
}
