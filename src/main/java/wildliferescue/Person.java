// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

// Abstraction + generalization: common details of every person who uses the system
public abstract class Person {
    private String name;
    private String contactNumber;

    public Person(String name, String contactNumber) {
        this.name = name;
        this.contactNumber = contactNumber;
    }

    // Polymorphism: each kind of person describes its own role
    public abstract String getRole();

    public String getName() {
        return name;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    @Override
    public String toString() {
        return getRole() + ": " + name + " (" + contactNumber + ")";
    }
}
