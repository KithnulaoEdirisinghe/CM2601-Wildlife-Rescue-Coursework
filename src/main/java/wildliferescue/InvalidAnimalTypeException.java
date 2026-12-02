// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Custom checked exception: the reported animal type is not one the system supports
public class InvalidAnimalTypeException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidAnimalTypeException(String animalType) {
        super("Invalid animal type: \"" + animalType + "\". Valid types are Bird, Mammal, Reptile and Amphibian.");
    }
}
