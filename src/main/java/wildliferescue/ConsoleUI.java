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
    private static final String LINE = "-".repeat(100);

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
        System.out.println("=====================================================");
        System.out.println("   URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("=====================================================");
        loadData();
        try {
            String name = readNonEmpty("Coordinator name: ");
            String staffId = readNonEmpty("Staff ID: ");
            coordinator = new RescueCoordinator(staffId, name, "Head office");
            System.out.println("Welcome, " + coordinator.getName() + ".");
            runMenu();
        } catch (NoSuchElementException e) {
            // the input was closed (e.g. Ctrl+Z / Ctrl+D): save instead of crashing
            System.out.println("\nInput closed. Saving data before exiting.");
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
                    System.out.println("Data saved. Goodbye.");
                    running = false;
                    break;
                default:
                    System.out.println("Unknown option.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("===================== MAIN MENU =====================");
        System.out.println(" 1. Report a new incident");
        System.out.println(" 2. View all incidents");
        System.out.println(" 3. View incident details");
        System.out.println(" 4. Register a rescue team");
        System.out.println(" 5. View rescue teams");
        System.out.println(" 6. Find suitable teams and assign a team");
        System.out.println(" 7. Update incident status");
        System.out.println(" 8. Auto-assign all pending incidents (concurrent team search)");
        System.out.println(" 9. Simulate several incoming reports at once (concurrency demo)");
        System.out.println("10. Generate rescue report");
        System.out.println(" 0. Save and exit");
    }

    // ---------- File handling ----------

    private void loadData() {
        try {
            int teams = fileManager.loadTeams(TEAMS_FILE, manager);
            System.out.println("Loaded " + teams + " rescue team(s) from " + TEAMS_FILE);
        } catch (IOException e) {
            System.out.println("Could not read the teams file (" + e.getMessage() + "). Starting with no teams.");
            AuditLogger.log("FILE_ERROR", TEAMS_FILE, e.getMessage());
        }
        try {
            int incidents = fileManager.loadIncidents(INCIDENTS_FILE, manager);
            System.out.println("Loaded " + incidents + " incident(s) from " + INCIDENTS_FILE);
        } catch (IOException e) {
            System.out.println("Could not read the incidents file (" + e.getMessage() + "). Starting with no incidents.");
            AuditLogger.log("FILE_ERROR", INCIDENTS_FILE, e.getMessage());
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
            System.out.println("Warning: incidents could not be saved (" + e.getMessage() + ").");
            AuditLogger.log("FILE_ERROR", INCIDENTS_FILE, e.getMessage());
        }
        try {
            fileManager.saveTeams(TEAMS_FILE, manager.getTeams());
        } catch (IOException e) {
            System.out.println("Warning: teams could not be saved (" + e.getMessage() + ").");
            AuditLogger.log("FILE_ERROR", TEAMS_FILE, e.getMessage());
        }
    }

    // ---------- 1. Report Incident ----------

    private void reportIncident() {
        System.out.println("\n--- Report a new incident ---");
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

        // The incident validates itself. If a value is rejected, ask for that value again.
        while (true) {
            try {
                RescueIncident incident = new RescueIncident(animalType, condition, count, location,
                        locationType, danger, equipment, reporter);
                PriorityLevel level = manager.reportIncident(incident);
                System.out.println("Incident recorded with ID " + incident.getIncidentId()
                        + ". Priority: " + level + " (score " + incident.getPriorityScore() + ").");
                System.out.println("Status: Pending Assignment. Use option 6 to assign a team.");
                saveAll();
                return;
            } catch (InvalidAnimalTypeException e) {
                System.out.println("  " + e.getMessage());
                animalType = readLine("Animal type (Bird / Mammal / Reptile / Amphibian): ");
            } catch (MissingLocationException e) {
                System.out.println("  " + e.getMessage());
                location = readLine("Approximate location: ");
            } catch (DuplicateIncidentException e) {
                // the ID is already in use: creating the incident again gives it a new ID
                System.out.println("  " + e.getMessage() + " A new ID will be generated.");
            } catch (InvalidPriorityException e) {
                System.out.println("  " + e.getMessage() + ". The report was not saved.");
                return;
            }
        }
    }

    // ---------- 2 and 3. View incidents ----------

    private void viewAllIncidents() {
        List<RescueIncident> incidents = manager.getIncidents();
        if (incidents.isEmpty()) {
            System.out.println("There are no incidents yet.");
            return;
        }
        Collections.sort(incidents);                       // Critical first (Comparable)
        printIncidentTable(incidents);
    }

    private void printIncidentTable(List<RescueIncident> incidents) {
        System.out.println(LINE);
        System.out.println(String.format("%-7s %-9s %-26s %-22s %-19s %s", "ID", "Priority", "Animal",
                "Location", "Status", "Team"));
        System.out.println(LINE);
        for (RescueIncident incident : incidents) {
            System.out.println(incident);
        }
        System.out.println(LINE);
    }

    private void viewIncidentDetails() {
        RescueIncident incident = readExistingIncident();
        if (incident != null) {
            System.out.println(incident.getDetails());
        }
    }

    // ---------- 4 and 5. Teams ----------

    private void registerTeam() {
        System.out.println("\n--- Register a rescue team ---");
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
            manager.addTeam(team);                         // checks for duplicates and missing categories
            AuditLogger.log("TEAM_REGISTERED", team.getTeamId(), team.getAnimalCategories().toString());
            System.out.println("Team " + team.getTeamId() + " registered.");
            saveAll();
        } catch (InvalidTeamException e) {
            System.out.println("  " + e.getMessage() + ". The team was not registered.");
        }
    }

    private void viewTeams() {
        List<RescueTeam> teams = manager.getTeams();
        if (teams.isEmpty()) {
            System.out.println("There are no rescue teams yet.");
            return;
        }
        for (RescueTeam team : teams) {
            System.out.println(team.getDetails());
        }
    }

    // ---------- 6. Assign Rescue Team ----------

    private void assignTeam() {
        List<RescueIncident> pending = manager.getPendingIncidents();
        if (pending.isEmpty()) {
            System.out.println("No incidents are waiting for a team.");
            return;
        }
        System.out.println("\nIncidents awaiting a team (highest priority first):");
        printIncidentTable(pending);
        RescueIncident incident = null;
        while (incident == null) {
            incident = readExistingIncident();
            if (incident == null) {
                return;
            }
            if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
                System.out.println("Incident " + incident.getIncidentId() + " is " + incident.getStatus()
                        + ", so it cannot be assigned.");
                return;
            }
            // Warn if a pending incident with a higher priority score is still waiting
            RescueIncident highest = pending.get(0);
            if (highest.getPriorityScore() > incident.getPriorityScore()) {
                System.out.println("Warning: " + highest.getIncidentId() + " (" + highest.getPriorityLevel()
                        + ", score " + highest.getPriorityScore() + ") has a higher priority than "
                        + incident.getIncidentId() + " (score " + incident.getPriorityScore() + ").");
                if (readYesNo("Choose another incident instead? (y/n): ")) {
                    incident = null;                       // back to selecting an incident
                }
            }
        }

        // Search Available Teams (<<include>>)
        List<RescueTeam> suitable = manager.findSuitableTeams(incident);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team is available:");
            for (String reason : manager.explainNoMatch(incident)) {
                System.out.println("  - " + reason);
            }
            System.out.println("Incident " + incident.getIncidentId() + " stays in Pending Assignment.");
            AuditLogger.log("PENDING_ASSIGNMENT", incident.getIncidentId(), "no suitable team available");
            return;
        }
        System.out.println("Suitable teams (most suitable first):");
        for (int i = 0; i < suitable.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + suitable.get(i));
        }

        String teamId = readNonEmpty("Enter the ID of the team to assign: ");
        RescueTeam team = manager.findTeam(teamId);
        if (team == null) {
            System.out.println("There is no team with ID " + teamId + ".");
            return;
        }
        String reason = manager.getMismatchReason(team, incident);
        if (reason != null && !readYesNo("Warning: team " + team.getTeamId() + " " + reason
                + ". Try to assign it anyway? (y/n): ")) {
            return;
        }
        try {
            manager.assignTeam(incident, team, coordinator);
            System.out.println("Team " + team.getTeamId() + " assigned to " + incident.getIncidentId() + ".");
            saveAll();
        } catch (TeamUnavailableException e) {
            System.out.println("  " + e.getMessage());
        } catch (MissingEquipmentException e) {
            System.out.println("  " + e.getMessage());
        } catch (InvalidStatusException e) {
            System.out.println("  " + e.getMessage());
        }
    }

    // ---------- 7. Update Incident Status ----------

    private void updateStatus() {
        RescueIncident incident = readExistingIncident();
        if (incident == null) {
            return;
        }
        System.out.println("Current status: " + incident.getStatus());
        List<IncidentStatus> options = new ArrayList<>();
        for (IncidentStatus status : IncidentStatus.values()) {
            // ASSIGNED is only reached through option 6
            if (status != IncidentStatus.ASSIGNED && incident.canChangeTo(status)) {
                options.add(status);
            }
        }
        if (options.isEmpty()) {
            System.out.println("No further status changes are allowed for this incident.");
            return;
        }
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + options.get(i));
        }
        int choice = readInt("Choose the new status: ", 1, options.size());
        try {
            manager.updateStatus(incident, options.get(choice - 1));
            System.out.println("Incident " + incident.getIncidentId() + " is now " + incident.getStatus() + ".");
            saveAll();
        } catch (InvalidStatusException e) {
            System.out.println("  " + e.getMessage());
        }
    }

    // ---------- 8 and 9. Concurrency ----------

    private void autoAssignPending() {
        int pending = manager.getPendingIncidents().size();
        if (pending == 0) {
            System.out.println("No incidents are waiting for a team.");
            return;
        }
        System.out.println("Searching for teams for " + pending + " pending incident(s) on separate threads...");
        try {
            int assigned = manager.autoAssignPending(coordinator);
            System.out.println(assigned + " of " + pending + " incident(s) assigned.");
            saveAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void simulateIncomingReports() {
        System.out.println("Simulating 5 reports arriving at the same moment (one thread each)...");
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
            System.out.println(accepted + " report(s) recorded, each with its own unique ID.");
            saveAll();
        } catch (InvalidAnimalTypeException | InvalidPriorityException | MissingLocationException e) {
            System.out.println("  " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------- 10. Generate Rescue Report ----------

    private void generateReport() {
        try {
            fileManager.writeReport(REPORT_FILE, manager);
            AuditLogger.log("REPORT_GENERATED", REPORT_FILE, manager.getIncidents().size() + " incidents");
            System.out.println("Report written to " + REPORT_FILE + ":");
            System.out.println("  Completed: " + manager.getIncidentsByStatus(IncidentStatus.COMPLETED).size()
                    + " | Pending: " + manager.getPendingIncidents().size()
                    + " | Assigned: " + manager.getIncidentsByStatus(IncidentStatus.ASSIGNED).size()
                    + " | In progress: " + manager.getIncidentsByStatus(IncidentStatus.IN_PROGRESS).size());
        } catch (IOException e) {
            System.out.println("The report could not be written: " + e.getMessage());
            AuditLogger.log("FILE_ERROR", REPORT_FILE, e.getMessage());
        }
    }

    // ---------- Input helpers (validate and re-prompt) ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String readNonEmpty(String prompt) {
        String text = readLine(prompt);
        while (text.isEmpty()) {
            System.out.println("  This value cannot be blank.");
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
                System.out.println("  Please enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  \"" + text + "\" is not a whole number. Please try again.");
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
            System.out.println("  Please answer y or n.");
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
            System.out.println("  A contact number must be exactly 10 digits, e.g. 0771234567.");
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
        System.out.println(title);
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + ". " + options[i]);
        }
        int choice = readInt("Choose 1-" + options.length + ": ", 1, options.length);
        return options[choice - 1].toString();
    }

    private RescueIncident readExistingIncident() {
        String id = readNonEmpty("Incident ID (e.g. INC001): ");
        RescueIncident incident = manager.findIncident(id);
        if (incident == null) {
            System.out.println("There is no incident with ID " + id + ".");
        }
        return incident;
    }
}
