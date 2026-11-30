// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Generalization: a Reptile is a kind of Animal
public class Reptile extends Animal {

    // package-private: created only by RescueIncident (composition)
    Reptile(AnimalCondition condition, int numberOfAnimals) {
        super(condition, numberOfAnimals);
    }

    @Override
    public String getAnimalType() {
        return "Reptile";
    }

    @Override
    public String getRequiredSkill() {
        return "Reptile handling";
    }
}
