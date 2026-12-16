// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

// File handling: loads and saves teams and incidents as CSV, and writes the rescue report.
// Every method takes the file path as a parameter, so the tests can use their own files.
public class FileManager {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String TEAM_HEADER =
            "teamId,maxIncidents,status,animalCategories,skills,equipment,members";
    private static final String INCIDENT_HEADER =
            "incidentId,animalType,condition,numberOfAnimals,location,locationType,immediateDanger,"
                    + "requiredEquipment,reporterName,reporterContact,status,assignedTeamId,reportedAt";

    private int skippedLineCount;                                // bad CSV lines skipped while loading

    // ---------- Loading ----------

    // A missing file throws IOException to the caller. A bad line is caught inside the loop,
    // so the rest of the file still loads.
    public int loadTeams(String filePath, IncidentManager manager) throws IOException {
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line = reader.readLine();                     // skip the header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    manager.addTeam(parseTeam(line));
                    loaded++;
                } catch (IllegalArgumentException | InvalidTeamException e) {
                    skipLine(filePath, line, e);
                }
            }
        }
        return loaded;
    }

    // Format: teamId,maxIncidents,status,animalCategories,skills,equipment,members
    // Lists inside a field are separated by ';' and a member is written as name:contact
    private RescueTeam parseTeam(String line) throws InvalidTeamException {
        String[] p = line.split(",", -1);                        // -1 keeps empty fields
        if (p.length != 7) {
            throw new IllegalArgumentException("expected 7 fields but found " + p.length);
        }
        RescueTeam team = new RescueTeam(p[0], Integer.parseInt(p[1].trim()));
        TeamStatus status = TeamStatus.valueOf(p[2].trim().toUpperCase());
        for (String category : splitList(p[3])) {
            team.addAnimalCategory(category);
        }
        for (String skill : splitList(p[4])) {
            team.addSkill(skill);
        }
        for (String item : splitList(p[5])) {
            team.addEquipment(new Equipment(item));              // aggregation: created here, passed in
        }
        for (String member : splitList(p[6])) {
            String[] m = member.split(":");
            if (m.length != 2) {
                throw new IllegalArgumentException("member \"" + member + "\" must be written as name:contact");
            }
            team.addMember(new TeamMember(m[0].trim(), m[1].trim()));
        }
        if (status == TeamStatus.UNAVAILABLE) {
            team.markUnavailable();
        }
        return team;
    }

    // Teams must be loaded first, so assigned incidents can be linked to their team
    public int loadIncidents(String filePath, IncidentManager manager) throws IOException {
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line = reader.readLine();                     // skip the header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    loadIncidentLine(line, manager);
                    loaded++;
                } catch (IllegalArgumentException | DateTimeParseException | InvalidAnimalTypeException
                         | InvalidPriorityException | MissingLocationException | DuplicateIncidentException e) {
                    skipLine(filePath, line, e);
                }
            }
        }
        return loaded;
    }

    private void loadIncidentLine(String line, IncidentManager manager)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException,
            DuplicateIncidentException {
        String[] p = line.split(",", -1);
        if (p.length != 13) {
            throw new IllegalArgumentException("expected 13 fields but found " + p.length);
        }
        int numberOfAnimals = Integer.parseInt(p[3].trim());
        boolean danger = parseYesNo(p[6]);
        Reporter reporter = new Reporter(p[8].trim(), p[9].trim());
        IncidentStatus status = IncidentStatus.valueOf(p[10].trim().toUpperCase());
        LocalDateTime reportedAt = LocalDateTime.parse(p[12].trim(), TIME_FORMAT);

        // Check the team before the incident is stored, so a bad line changes nothing
        RescueTeam team = null;
        String teamId = p[11].trim();
        if (!teamId.isEmpty() && !teamId.equals("-")) {
            team = manager.findTeam(teamId);
            if (team == null) {
                throw new IllegalArgumentException("unknown team " + teamId);
            }
        }
        boolean active = (status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS);
        if (active && team == null) {
            throw new IllegalArgumentException("an " + status + " incident must have a team");
        }

        RescueIncident incident = new RescueIncident(p[0], p[1], p[2], numberOfAnimals, p[4], p[5],
                danger, splitList(p[7]), reporter, status, reportedAt);
        manager.addIncident(incident);                           // may throw DuplicateIncidentException

        if (team != null) {
            if (active) {
                team.restoreIncident(incident);                  // links both sides, counts as workload
            } else {
                incident.linkTeam(team);                         // completed: a record of who handled it
            }
        }
    }

    private boolean parseYesNo(String text) {
        String value = text.trim();
        if (value.equalsIgnoreCase("Yes")) {
            return true;
        } else if (value.equalsIgnoreCase("No")) {
            return false;
        }
        throw new IllegalArgumentException("immediate danger must be Yes or No, not \"" + value + "\"");
    }

    // The details of a bad line go to the audit log, so the console only needs to show how many were skipped
    private void skipLine(String filePath, String line, Exception e) {
        skippedLineCount++;
        AuditLogger.log("CSV_LINE_SKIPPED", filePath, e.getMessage() + " [line: " + line + "]");
    }

    public int getSkippedLineCount() {
        return skippedLineCount;
    }

    // ---------- Saving ----------

    public void saveTeams(String filePath, List<RescueTeam> teams) throws IOException {
        makeParentFolder(filePath);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write(TEAM_HEADER);
            writer.newLine();
            for (RescueTeam team : teams) {
                List<String> equipmentNames = new ArrayList<>();
                for (Equipment item : team.getEquipment()) {
                    equipmentNames.add(item.getName());
                }
                List<String> members = new ArrayList<>();
                for (TeamMember member : team.getMembers()) {
                    members.add(member.getName() + ":" + member.getContactNumber());
                }
                // only UNAVAILABLE needs saving: AVAILABLE/ASSIGNED is worked out from the workload
                String status = (team.getStatus() == TeamStatus.UNAVAILABLE) ? "UNAVAILABLE" : "AVAILABLE";
                writer.write(team.getTeamId() + "," + team.getMaxSimultaneousIncidents() + "," + status + ","
                        + joinList(team.getAnimalCategories()) + "," + joinList(team.getSkills()) + ","
                        + joinList(equipmentNames) + "," + joinList(members));
                writer.newLine();
            }
        }
    }

    public void saveIncidents(String filePath, List<RescueIncident> incidents) throws IOException {
        makeParentFolder(filePath);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write(INCIDENT_HEADER);
            writer.newLine();
            for (RescueIncident incident : incidents) {
                Animal animal = incident.getAnimal();
                writer.write(incident.getIncidentId() + ","
                        + animal.getAnimalType() + ","
                        + animal.getCondition() + ","
                        + animal.getNumberOfAnimals() + ","
                        + clean(incident.getLocation()) + ","
                        + incident.getLocationType() + ","
                        + (incident.isImmediateDanger() ? "Yes" : "No") + ","
                        + joinList(incident.getRequiredEquipment()) + ","
                        + clean(incident.getReporter().getName()) + ","
                        + clean(incident.getReporter().getContactNumber()) + ","
                        + incident.getStatus() + ","
                        + incident.getAssignedTeamId() + ","
                        + incident.getReportedAtText());
                writer.newLine();
            }
        }
    }

    // ---------- Report ----------

    // Generate Rescue Report use case: completed and pending incidents
    public void writeReport(String filePath, IncidentManager manager) throws IOException {
        makeParentFolder(filePath);
        List<RescueIncident> completed = manager.getIncidentsByStatus(IncidentStatus.COMPLETED);
        List<RescueIncident> pending = manager.getPendingIncidents();
        List<RescueIncident> active = manager.getIncidentsByStatus(IncidentStatus.ASSIGNED);
        active.addAll(manager.getIncidentsByStatus(IncidentStatus.IN_PROGRESS));
        int cancelled = manager.getIncidentsByStatus(IncidentStatus.CANCELLED).size();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("URBAN WILDLIFE RESCUE COORDINATION SYSTEM - RESCUE REPORT");
            writer.newLine();
            writer.write("Generated: " + LocalDateTime.now().format(TIME_FORMAT));
            writer.newLine();
            writeSection(writer, "COMPLETED INCIDENTS", completed);
            writeSection(writer, "PENDING INCIDENTS (awaiting a team, highest priority first)", pending);
            writeSection(writer, "ACTIVE INCIDENTS (assigned or in progress)", active);
            writer.newLine();
            writer.write(String.format("Summary: %d completed, %d pending, %d active, %d cancelled, %d in total",
                    completed.size(), pending.size(), active.size(), cancelled, manager.getIncidents().size()));
            writer.newLine();
        }
    }

    private void writeSection(BufferedWriter writer, String title, List<RescueIncident> list) throws IOException {
        writer.newLine();
        writer.write(title + " (" + list.size() + ")");
        writer.newLine();
        writer.write("-".repeat(100));
        writer.newLine();
        if (list.isEmpty()) {
            writer.write("None");
            writer.newLine();
            return;
        }
        writer.write(String.format("%-7s %-9s %-26s %-22s %-19s %s", "ID", "Priority", "Animal", "Location",
                "Status", "Team"));
        writer.newLine();
        for (RescueIncident incident : list) {
            writer.write(incident.toString());
            writer.newLine();
        }
    }

    // ---------- Helpers ----------

    private List<String> splitList(String field) {
        List<String> items = new ArrayList<>();
        for (String item : field.split(";")) {
            if (!item.trim().isEmpty() && !item.trim().equalsIgnoreCase("None")) {
                items.add(item.trim());
            }
        }
        return items;
    }

    private String joinList(List<String> items) {
        if (items.isEmpty()) {
            return "None";
        }
        List<String> cleaned = new ArrayList<>();
        for (String item : items) {
            cleaned.add(clean(item));
        }
        return String.join(";", cleaned);
    }

    // Commas and semicolons would break the CSV columns, so they are replaced with spaces
    private String clean(String text) {
        return text.replace(",", " ").replace(";", " ");
    }

    private void makeParentFolder(String filePath) {
        File parent = new File(filePath).getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
    }
}
