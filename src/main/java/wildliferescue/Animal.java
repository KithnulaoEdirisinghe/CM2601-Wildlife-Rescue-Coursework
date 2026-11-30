// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Abstraction + generalization: every animal is a Bird, Mammal, Reptile or Amphibian.
// An "animal" on its own never exists, so the class is abstract.
// Part in the composition RescueIncident *-- Animal: the part does not know its whole.
public abstract class Animal {
    private AnimalCondition condition;
    private int numberOfAnimals;

    // package-private: only RescueIncident (the whole) creates animals
    Animal(AnimalCondition condition, int numberOfAnimals) {
        this.condition = condition;
        this.numberOfAnimals = numberOfAnimals;
    }

    // Polymorphism: each subclass gives its own type name and the skill needed to rescue it
    public abstract String getAnimalType();

    public abstract String getRequiredSkill();

    public AnimalCondition getCondition() {
        return condition;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    @Override
    public String toString() {
        return numberOfAnimals + " x " + getAnimalType() + " (" + condition + ")";
    }
}
