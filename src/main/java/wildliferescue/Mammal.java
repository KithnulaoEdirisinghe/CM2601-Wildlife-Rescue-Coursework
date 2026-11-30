// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a Mammal is a kind of Animal
public class Mammal extends Animal {

    // package-private: created only by RescueIncident (composition)
    Mammal(AnimalCondition condition, int numberOfAnimals) {
        super(condition, numberOfAnimals);
    }

    @Override
    public String getAnimalType() {
        return "Mammal";
    }

    @Override
    public String getRequiredSkill() {
        return "Mammal handling";
    }
}
