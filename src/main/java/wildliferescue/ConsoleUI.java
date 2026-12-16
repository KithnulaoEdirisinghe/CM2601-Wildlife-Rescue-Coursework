// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

// Boundary class: all console input and output (like Lecturer_UI in the Week 9 sequence diagram).
// It reads and validates input, then asks IncidentManager and FileManager to do the work.
public class ConsoleUI {
    private static final String TEAMS_FILE = "data/teams.csv";
    private static final String INCIDENTS_FILE = "data/incidents.csv";
    private static final String REPORT_FILE = "reports/rescue_report.txt";

    // Layout: every screen has a title between '=' lines; '-' lines separate parts of a screen
    private static final int WIDTH = 64;
    private static final String DOUBLE_LINE = "=".repeat(WIDTH);
    private static final String SINGLE_LINE = "-".repeat(WIDTH);
    private static final String TABLE_LINE = "-".repeat(100);

    private Scanner scanner;
    private IncidentManager manager;
    private FileManager fileManager;
    private RescueCoordinator coordinator;

    public ConsoleUI(Scanner scanner, IncidentManager manager, FileManager fileManager) {
        this.scanner = scanner;
        this.manager = manager;
        this.fileManager = fileManager;
    }

    public void start() {
        printBanner("URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        loadData();
        try {
            printTitle("COORDINATOR SIGN IN");
            String name = readNonEmpty("Name     : ");
            String staffId = readNonEmpty("Staff ID : ");
            coordinator = new RescueCoordinator(staffId, name, "Head office");
            System.out.println(SINGLE_LINE);
            printSuccess("Welcome, " + coordinator.getName() + " (" + staffId + ").");
            runMenu();
        } catch (NoSuchElementException e) {
            // the input was closed (e.g. Ctrl+Z / Ctrl+D): save instead of crashing
            System.out.println();
            printWarning("Input closed. Saving data before exiting.");
            saveAll();
        }
    }

    private void runMenu() {
        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option (0-10): ", 0, 10);
            switch (choice) {
                case 1: reportIncident(); break;
                case 2: viewAllIncidents(); break;
                case 3: viewIncidentDetails(); break;
                case 4: registerTeam(); break;
                case 5: viewTeams(); break;
                case 6: assignTeam(); break;
                case 7: updateStatus(); break;
                case 8: autoAssignPending(); break;
                case 9: simulateIncomingReports(); break;
                case 10: generateReport(); break;
                case 0:
                    saveAll();
                    System.out.println();
                    printBanner("Data saved. Goodbye.");
                    running = false;
                    break;
                default:
                    printWarning("Unknown option.");
            }
            if (running) {
                pause();                                   // keeps the result on screen until Enter is pressed
            }
        }
    }

    private void printMenu() {
        printTitle("MAIN MENU");
        System.out.println("  INCIDENTS");
        System.out.println("     1. Report a new incident");
        System.out.println("     2. View all incidents");
        System.out.println("     3. View incident details");
        System.out.println("  RESCUE TEAMS");
        System.out.println("     4. Register a rescue team");
        System.out.println("     5. View rescue teams");
        System.out.println("  ASSIGNMENT AND STATUS");
        System.out.println("     6. Find suitable teams and assign a team");
        System.out.println("     7. Update incident status");
        System.out.println("  AUTOMATIC PROCESSING (CONCURRENT)");
        System.out.println("     8. Auto-assign all pending incidents");
        System.out.println("     9. Simulate several incoming reports at once");
        System.out.println("  REPORTS");
        System.out.println("    10. Generate rescue report");
        System.out.println(SINGLE_LINE);
        System.out.println("     0. Save and exit");
        System.out.println(DOUBLE_LINE);
    }

    // ---------- Layout helpers ----------

    // A title centred between two '=' lines
    private void printBanner(String title) {
        int padding = Math.max(0, (WIDTH - title.length()) / 2);
        System.out.println(DOUBLE_LINE);
        System.out.println(" ".repeat(padding) + title);
        System.out.println(DOUBLE_LINE);
    }

    // A banner with a blank line above it, used at the start of every screen
    private void printTitle(String title) {
        System.out.println();
        printBanner(title);
    }

    private void printSuccess(String message) {
        System.out.println("  [OK] " + message);
    }

    private void printWarning(String message) {
        System.out.println("  [!]  " + message);
    }

    private void printInfo(String message) {
        System.out.println("  " + message);
    }

    // Indents every line of a multi-line block of text, e.g. getDetails()
    private void printBlock(String text) {
        System.out.println("  " + text.replace("\n", "\n  "));
    }

    private void pause() {
        System.out.println(SINGLE_LINE);
        readLine("Press Enter to return to the main menu...");
    }

    // ---------- File handling ----------

    private void loadData() {
        int teams = 0;
        int incidents = 0;
        try {
            teams = fileManager.loadTeams(TEAMS_FILE, manager);
        } catch (IOException e) {
            printWarning("Could not read " + TEAMS_FILE + " (" + e.getMessage() + "). Starting with no teams.");
            AuditLogger.log("FILE_ERROR", TEAMS_FILE, e.getMessage());
        }
        try {
            incidents = fileManager.loadIncidents(INCIDENTS_FILE, manager);
        } catch (IOException e) {
            printWarning("Could not read " + INCIDENTS_FILE + " (" + e.getMessage()
                    + "). Starting with no incidents.");
            AuditLogger.log("FILE_ERROR", INCIDENTS_FILE, e.getMessage());
        }
        printInfo("Loaded " + teams + " rescue team(s) and " + incidents + " incident(s).");
        int skipped = fileManager.getSkippedLineCount();
        if (skipped > 0) {
            printWarning(skipped + " invalid record(s) skipped. Details: " + AuditLogger.getLogFile());
        }

        // Concurrency 2: priorities of all loaded incidents are calculated at the same time
        try {
            manager.assessPrioritiesConcurrently(manager.getIncidents());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Each save has its own try/catch, so one failure does not stop the other
    private void saveAll() {
        try {
            fileManager.saveIncidents(INCIDENTS_FILE, manager.getIncidents());
        } catch (IOException e) {
            printWarning("Incidents could not be saved (" + e.getMessage() + ").");
            AuditLogger.log("FILE_ERROR", INCIDENTS_FILE, e.getMessage());
        }
        try {
            fileManager.saveTeams(TEAMS_FILE, manager.getTeams());
        } catch (IOException e) {
            printWarning("Teams could not be saved (" + e.getMessage() + ").");
            AuditLogger.log("FILE_ERROR", TEAMS_FILE, e.getMessage());
        }
    }

    // ---------- 1. Report Incident ----------

    private void reportIncident() {
        printTitle("REPORT A NEW INCIDENT");
        String reporterName = readNonEmpty("Reporter name: ");
        String reporterContact = readPhone("Reporter contact number (10 digits): ");
        String animalType = readLine("Animal type (Bird / Mammal / Reptile / Amphibian): ");
        String condition = chooseOption("Animal condition:", AnimalCondition.values());
        int count = readInt("Number of animals involved: ", 1, 1000);
        String location = readLine("Approximate location: ");
        String locationType = chooseOption("Type of location:", LocationType.values());
        boolean danger = readYesNo("Is there immediate danger? (y/n): ");
        List<String> equipment = readList("Special requirements, e.g. Ladder; Animal carrier (blank for none): ");
        Reporter reporter = new Reporter(reporterName, reporterContact);
        System.out.println(SINGLE_LINE);

        // The incident validates itself. If a value is rejected, ask for that value again.
        while (true) {
            try {
                RescueIncident incident = new RescueIncident(animalType, condition, count, location,
                        locationType, danger, equipment, reporter);
                PriorityLevel level = manager.reportIncident(incident);
                printSuccess("Incident recorded with ID " + incident.getIncidentId() + ".");
                printInfo("     Priority: " + level + " (score " + incident.getPriorityScore() + ")");
                printInfo("     Status:   Pending Assignment. Use option 6 to assign a team.");
                saveAll();
                return;
            } catch (InvalidAnimalTypeException e) {
                printWarning(e.getMessage());
                animalType = readLine("Animal type (Bird / Mammal / Reptile / Amphibian): ");
            } catch (MissingLocationException e) {
                printWarning(e.getMessage());
                location = readLine("Approximate location: ");
            } catch (DuplicateIncidentException e) {
                // the ID is already in use: creating the incident again gives it a new ID
                printWarning(e.getMessage() + " A new ID will be generated.");
            } catch (InvalidPriorityException e) {
                printWarning(e.getMessage() + ". The report was not saved.");
                return;
            }
        }
    }

    // ---------- 2 and 3. View incidents ----------

    private void viewAllIncidents() {
        printTitle("ALL INCIDENTS (HIGHEST PRIORITY FIRST)");
        List<RescueIncident> incidents = manager.getIncidents();
        if (incidents.isEmpty()) {
            printInfo("There are no incidents yet.");
            return;
        }
        Collections.sort(incidents);                       // Critical first (Comparable)
        printIncidentTable(incidents);
        printInfo(incidents.size() + " incident(s) in total.");
    }

    private void printIncidentTable(List<RescueIncident> incidents) {
        printInfo(TABLE_LINE);
        printInfo(String.format("%-7s %-9s %-26s %-22s %-19s %s", "ID", "Priority", "Animal",
                "Location", "Status", "Team"));
        printInfo(TABLE_LINE);
        for (RescueIncident incident : incidents) {
            printInfo(incident.toString());
        }
        printInfo(TABLE_LINE);
    }

    private void viewIncidentDetails() {
        printTitle("INCIDENT DETAILS");
        RescueIncident incident = readExistingIncident();
        if (incident != null) {
            System.out.println(SINGLE_LINE);
            printBlock(incident.getDetails());
        }
    }

    // ---------- 4 and 5. Teams ----------

    private void registerTeam() {
        printTitle("REGISTER A RESCUE TEAM");
        String teamId = readNonEmpty("Team ID (e.g. T07): ");
        int max = readInt("Maximum number of simultaneous incidents: ", 1, 20);
        try {
            RescueTeam team = new RescueTeam(teamId, max);
            for (String category : readList("Animal categories, e.g. Bird; Mammal: ")) {
                team.addAnimalCategory(category);
            }
            for (String skill : readList("Rescue skills, e.g. Bird handling; Climbing: ")) {
                team.addSkill(skill);
            }
            for (String item : readList("Equipment, e.g. Ladder; Net (blank for none): ")) {
                team.addEquipment(new Equipment(item));
            }
            while (readYesNo("Add a team member? (y/n): ")) {
                String name = readNonEmpty("  Member name: ");
                String contact = readPhone("  Member contact number (10 digits): ");
                team.addMember(new TeamMember(name, contact));
            }
            System.out.println(SINGLE_LINE);
            manager.addTeam(team);                         // checks for duplicates and missing categories
            AuditLogger.log("TEAM_REGISTERED", team.getTeamId(), team.getAnimalCategories().toString());
            printSuccess("Team " + team.getTeamId() + " registered.");
            saveAll();
        } catch (InvalidTeamException e) {
            printWarning(e.getMessage() + ". The team was not registered.");
        }
    }

    private void viewTeams() {
        printTitle("RESCUE TEAMS");
        List<RescueTeam> teams = manager.getTeams();
        if (teams.isEmpty()) {
            printInfo("There are no rescue teams yet.");
            return;
        }
        for (int i = 0; i < teams.size(); i++) {
            if (i > 0) {
                System.out.println(SINGLE_LINE);
            }
            printBlock(teams.get(i).getDetails());
        }
    }

    // ---------- 6. Assign Rescue Team ----------

    private void assignTeam() {
        printTitle("ASSIGN A RESCUE TEAM");
        List<RescueIncident> pending = manager.getPendingIncidents();
        if (pending.isEmpty()) {
            printInfo("No incidents are waiting for a team.");
            return;
        }
        printInfo("Incidents awaiting a team (highest priority first):");
        printIncidentTable(pending);
        RescueIncident incident = null;
        while (incident == null) {
            incident = readExistingIncident();
            if (incident == null) {
                return;
            }
            if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
                printWarning("Incident " + incident.getIncidentId() + " is " + incident.getStatus()
                        + ", so it cannot be assigned.");
                return;
            }
            // Warn if a pending incident with a higher priority score is still waiting
            RescueIncident highest = pending.get(0);
            if (highest.getPriorityScore() > incident.getPriorityScore()) {
                printWarning(highest.getIncidentId() + " (" + highest.getPriorityLevel()
                        + ", score " + highest.getPriorityScore() + ") has a higher priority than "
                        + incident.getIncidentId() + " (score " + incident.getPriorityScore() + ").");
                if (readYesNo("Choose another incident instead? (y/n): ")) {
                    incident = null;                       // back to selecting an incident
                }
            }
        }

        // Search Available Teams (<<include>>)
        System.out.println(SINGLE_LINE);
        List<RescueTeam> suitable = manager.findSuitableTeams(incident);
        if (suitable.isEmpty()) {
            printWarning("No suitable team is available:");
            for (String reason : manager.explainNoMatch(incident)) {
                printInfo("     - " + reason);
            }
            printInfo("Incident " + incident.getIncidentId() + " stays in Pending Assignment.");
            AuditLogger.log("PENDING_ASSIGNMENT", incident.getIncidentId(), "no suitable team available");
            return;
        }
        printInfo("Suitable teams (most suitable first):");
        for (int i = 0; i < suitable.size(); i++) {
            printInfo("  " + (i + 1) + ". " + suitable.get(i));
        }

        String teamId = readNonEmpty("Enter the ID of the team to assign: ");
        RescueTeam team = manager.findTeam(teamId);
        if (team == null) {
            printWarning("There is no team with ID " + teamId + ".");
            return;
        }
        // A team that fails any matching rule cannot be assigned
        String reason = manager.getMismatchReason(team, incident);
        if (reason != null) {
            printWarning("Team " + team.getTeamId() + " " + reason + ", so it cannot be assigned.");
            printInfo("Incident " + incident.getIncidentId() + " stays in Pending Assignment.");
            return;
        }
        try {
            manager.assignTeam(incident, team, coordinator);
            printSuccess("Team " + team.getTeamId() + " assigned to " + incident.getIncidentId() + ".");
            saveAll();
        } catch (TeamUnavailableException e) {
            printWarning(e.getMessage());
        } catch (MissingEquipmentException e) {
            printWarning(e.getMessage());
        } catch (InvalidStatusException e) {
            printWarning(e.getMessage());
        }
    }

    // ---------- 7. Update Incident Status ----------

    private void updateStatus() {
        printTitle("UPDATE INCIDENT STATUS");
        RescueIncident incident = readExistingIncident();
        if (incident == null) {
            return;
        }
        printInfo("Current status: " + incident.getStatus());
        List<IncidentStatus> options = new ArrayList<>();
        for (IncidentStatus status : IncidentStatus.values()) {
            // ASSIGNED is only reached through option 6
            if (status != IncidentStatus.ASSIGNED && incident.canChangeTo(status)) {
                options.add(status);
            }
        }
        if (options.isEmpty()) {
            printWarning("No further status changes are allowed for this incident.");
            return;
        }
        for (int i = 0; i < options.size(); i++) {
            printInfo("  " + (i + 1) + ". " + options.get(i));
        }
        int choice = readInt("Choose the new status: ", 1, options.size());
        try {
            manager.updateStatus(incident, options.get(choice - 1));
            printSuccess("Incident " + incident.getIncidentId() + " is now " + incident.getStatus() + ".");
            saveAll();
        } catch (InvalidStatusException e) {
            printWarning(e.getMessage());
        }
    }

    // ---------- 8 and 9. Concurrency ----------

    private void autoAssignPending() {
        printTitle("AUTO-ASSIGN PENDING INCIDENTS");
        int pending = manager.getPendingIncidents().size();
        if (pending == 0) {
            printInfo("No incidents are waiting for a team.");
            return;
        }
        printInfo("Searching for teams for " + pending + " pending incident(s) on separate threads...");
        System.out.println(SINGLE_LINE);
        try {
            int assigned = manager.autoAssignPending(coordinator);
            System.out.println(SINGLE_LINE);
            printSuccess(assigned + " of " + pending + " incident(s) assigned.");
            saveAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void simulateIncomingReports() {
        printTitle("SIMULATE INCOMING REPORTS");
        printInfo("Simulating 5 reports arriving at the same moment (one thread each)...");
        System.out.println(SINGLE_LINE);
        List<RescueIncident> reports = new ArrayList<>();
        try {
            reports.add(new RescueIncident("Bird", "INJURED", 1, "Galle Road Wellawatte", "ROAD", true,
                    new ArrayList<>(), new Reporter("Demo caller 1", "0770000001")));
            reports.add(new RescueIncident("Mammal", "TRAPPED", 2, "Storm drain Rajagiriya", "WATER", true,
                    List.of("Rope"), new Reporter("Demo caller 2", "0770000002")));
            reports.add(new RescueIncident("Reptile", "DISPLACED", 1, "Apartment lobby Nugegoda", "RESIDENTIAL",
                    false, List.of("Snake hook"), new Reporter("Demo caller 3", "0770000003")));
            reports.add(new RescueIncident("Bird", "ABANDONED", 4, "Viharamahadevi Park", "PARK", false,
                    List.of("Animal carrier"), new Reporter("Demo caller 4", "0770000004")));
            reports.add(new RescueIncident("Amphibian", "DISPLACED", 6, "Beira Lake path", "OTHER", false,
                    new ArrayList<>(), new Reporter("Demo caller 5", "0770000005")));
            int accepted = manager.processReportsConcurrently(reports);
            System.out.println(SINGLE_LINE);
            printSuccess(accepted + " report(s) recorded, each with its own unique ID.");
            saveAll();
        } catch (InvalidAnimalTypeException | InvalidPriorityException | MissingLocationException e) {
            printWarning(e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------- 10. Generate Rescue Report ----------

    private void generateReport() {
        printTitle("GENERATE RESCUE REPORT");
        try {
            fileManager.writeReport(REPORT_FILE, manager);
            AuditLogger.log("REPORT_GENERATED", REPORT_FILE, manager.getIncidents().size() + " incidents");
            printSuccess("Report written to " + REPORT_FILE);
            System.out.println(SINGLE_LINE);
            printInfo(String.format("%-14s %d", "Completed:", manager.getIncidentsByStatus(IncidentStatus.COMPLETED).size()));
            printInfo(String.format("%-14s %d", "Pending:", manager.getPendingIncidents().size()));
            printInfo(String.format("%-14s %d", "Assigned:", manager.getIncidentsByStatus(IncidentStatus.ASSIGNED).size()));
            printInfo(String.format("%-14s %d", "In progress:", manager.getIncidentsByStatus(IncidentStatus.IN_PROGRESS).size()));
        } catch (IOException e) {
            printWarning("The report could not be written: " + e.getMessage());
            AuditLogger.log("FILE_ERROR", REPORT_FILE, e.getMessage());
        }
    }

    // ---------- Input helpers (validate and re-prompt) ----------

    private String readLine(String prompt) {
        System.out.print("  " + prompt);
        return scanner.nextLine().trim();
    }

    private String readNonEmpty(String prompt) {
        String text = readLine(prompt);
        while (text.isEmpty()) {
            printWarning("This value cannot be blank.");
            text = readLine(prompt);
        }
        return text;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                printWarning("Please enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                printWarning("\"" + text + "\" is not a whole number. Please try again.");
            }
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (text.equalsIgnoreCase("y") || text.equalsIgnoreCase("yes")) {
                return true;
            } else if (text.equalsIgnoreCase("n") || text.equalsIgnoreCase("no")) {
                return false;
            }
            printWarning("Please answer y or n.");
        }
    }

    private String readPhone(String prompt) {
        while (true) {
            String text = readLine(prompt);
            boolean allDigits = !text.isEmpty();
            for (char c : text.toCharArray()) {
                if (!Character.isDigit(c)) {
                    allDigits = false;
                }
            }
            if (allDigits && text.length() == 10) {
                return text;
            }
            printWarning("A contact number must be exactly 10 digits, e.g. 0771234567.");
        }
    }

    // Splits "a; b, c" into a list (both ; and , are accepted)
    private List<String> readList(String prompt) {
        List<String> items = new ArrayList<>();
        for (String item : readLine(prompt).replace(",", ";").split(";")) {
            if (!item.trim().isEmpty()) {
                items.add(item.trim());
            }
        }
        return items;
    }

    // Shows numbered options (e.g. the values of an enum) and returns the chosen one's name
    private String chooseOption(String title, Object[] options) {
        printInfo(title);
        for (int i = 0; i < options.length; i++) {
            printInfo("  " + (i + 1) + ". " + options[i]);
        }
        int choice = readInt("Choose 1-" + options.length + ": ", 1, options.length);
        return options[choice - 1].toString();
    }

    private RescueIncident readExistingIncident() {
        String id = readNonEmpty("Incident ID (e.g. INC001): ");
        RescueIncident incident = manager.findIncident(id);
        if (incident == null) {
            printWarning("There is no incident with ID " + id + ".");
        }
        return incident;
    }
}
