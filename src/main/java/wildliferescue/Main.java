// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.util.Scanner;

// Driver class: creates the main objects, wires them together and starts the console UI
public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);      // one Scanner, created once and passed in
        IncidentManager manager = new IncidentManager();
        FileManager fileManager = new FileManager();

        ConsoleUI ui = new ConsoleUI(scanner, manager, fileManager);
        ui.start();
    }
}
