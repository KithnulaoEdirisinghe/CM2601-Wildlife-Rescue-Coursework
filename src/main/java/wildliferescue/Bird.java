// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a Bird is a kind of Animal
public class Bird extends Animal {

    // package-private: created only by RescueIncident (composition)
    Bird(AnimalCondition condition, int numberOfAnimals) {
        super(condition, numberOfAnimals);
    }

    @Override
    public String getAnimalType() {
        return "Bird";
    }

    @Override
    public String getRequiredSkill() {
        return "Bird handling";
    }
}
