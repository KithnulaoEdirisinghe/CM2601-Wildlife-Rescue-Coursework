// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// Controller class: coordinates incidents, teams, priority assessment and team matching
public class IncidentManager {
    // Aggregation: incidents and teams are created elsewhere (reported or loaded from file) and passed in
    private List<RescueIncident> incidents = new ArrayList<>();
    private List<RescueTeam> teams = new ArrayList<>();
    private PriorityCalculator priorityCalculator = new PriorityCalculator();
    private TeamMatcher teamMatcher = new TeamMatcher();

    // synchronized: several report threads may add incidents at the same time
    public synchronized void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (findIncident(incident.getIncidentId()) != null) {
            throw new DuplicateIncidentException(incident.getIncidentId());
        }
        incidents.add(incident);
    }

    public synchronized void addTeam(RescueTeam team) throws InvalidTeamException {
        team.checkComplete();
        if (findTeam(team.getTeamId()) != null) {
            throw new InvalidTeamException("a team with ID " + team.getTeamId() + " already exists");
        }
        teams.add(team);
    }

    // Report Incident use case: always assess the priority (<<include>>), then store the incident
    public PriorityLevel reportIncident(RescueIncident incident) throws DuplicateIncidentException {
        PriorityLevel level = priorityCalculator.assess(incident);
        addIncident(incident);
        AuditLogger.log("INCIDENT_REPORTED", incident.getIncidentId(),
                level + " (score " + incident.getPriorityScore() + ")");
        return level;
    }

    public synchronized RescueIncident findIncident(String incidentId) {
        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId().equalsIgnoreCase(incidentId.trim())) {
                return incident;
            }
        }
        return null;
    }

    public synchronized RescueTeam findTeam(String teamId) {
        for (RescueTeam team : teams) {
            if (team.getTeamId().equalsIgnoreCase(teamId.trim())) {
                return team;
            }
        }
        return null;
    }

    // Copies, so no other class can change the manager's lists directly
    public synchronized List<RescueIncident> getIncidents() {
        return new ArrayList<>(incidents);
    }

    public synchronized List<RescueTeam> getTeams() {
        return new ArrayList<>(teams);
    }

    // Sorted with Comparable: Critical incidents first
    public List<RescueIncident> getIncidentsByStatus(IncidentStatus status) {
        List<RescueIncident> result = new ArrayList<>();
        for (RescueIncident incident : getIncidents()) {
            if (incident.getStatus() == status) {
                result.add(incident);
            }
        }
        Collections.sort(result);
        return result;
    }

    public List<RescueIncident> getPendingIncidents() {
        return getIncidentsByStatus(IncidentStatus.PENDING_ASSIGNMENT);
    }

    public List<RescueTeam> findSuitableTeams(RescueIncident incident) {
        return teamMatcher.findSuitableTeams(incident, getTeams());
    }

    public String getMismatchReason(RescueTeam team, RescueIncident incident) {
        return teamMatcher.getMismatchReason(team, incident);
    }

    // Explains why each team is unsuitable (shown when no team matches)
    public List<String> explainNoMatch(RescueIncident incident) {
        List<String> reasons = new ArrayList<>();
        for (RescueTeam team : getTeams()) {
            String reason = teamMatcher.getMismatchReason(team, incident);
            if (reason != null) {
                reasons.add(team.getTeamId() + " " + reason);
            }
        }
        return reasons;
    }

    // Assign Rescue Team use case
    public void assignTeam(RescueIncident incident, RescueTeam team, RescueCoordinator coordinator)
            throws InvalidStatusException, TeamUnavailableException, MissingEquipmentException {
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidStatusException(incident.getIncidentId(), incident.getStatus(), IncidentStatus.ASSIGNED);
        }
        team.assignIncident(incident);                 // may throw; links both sides of the association
        incident.setStatus(IncidentStatus.ASSIGNED);
        incident.setAssignedBy(coordinator);
        AuditLogger.log("TEAM_ASSIGNED", incident.getIncidentId(),
                team.getTeamId() + " by " + coordinator.getName());
    }

    // Update Incident Status use case (ASSIGNED is only reached through assignTeam)
    public void updateStatus(RescueIncident incident, IncidentStatus newStatus) throws InvalidStatusException {
        if (newStatus == IncidentStatus.ASSIGNED) {
            throw new InvalidStatusException(incident.getIncidentId(), incident.getStatus(), newStatus);
        }
        IncidentStatus oldStatus = incident.getStatus();
        RescueTeam team = incident.getAssignedTeam();
        incident.setStatus(newStatus);                 // checks the business rules
        if (team != null) {
            if (newStatus == IncidentStatus.COMPLETED) {
                team.completeIncident(incident);       // frees the team's capacity
            } else if (newStatus == IncidentStatus.PENDING_ASSIGNMENT || newStatus == IncidentStatus.CANCELLED) {
                team.withdrawIncident(incident);
            }
        }
        AuditLogger.log("STATUS_CHANGED", incident.getIncidentId(), oldStatus + " -> " + newStatus);
    }

    // Concurrency 1: process several incoming reports at the same time (one thread per report)
    public int processReportsConcurrently(List<RescueIncident> reports) throws InterruptedException {
        AtomicInteger accepted = new AtomicInteger(0);
        List<Thread> threads = new ArrayList<>();
        for (RescueIncident report : reports) {
            Thread t = new Thread(() -> {
                try {
                    PriorityLevel level = reportIncident(report);
                    accepted.incrementAndGet();
                    System.out.println("  [" + Thread.currentThread().getName() + "] "
                            + report.getIncidentId() + " recorded as " + level);
                } catch (DuplicateIncidentException e) {
                    System.out.println("  [" + Thread.currentThread().getName() + "] " + e.getMessage());
                }
            });
            threads.add(t);
            t.start();                                 // runs at the same time as the others
        }
        for (Thread t : threads) {
            t.join();                                  // wait for every report to finish
        }
        return accepted.get();
    }

    // Concurrency 2: calculate the priorities of many incidents at the same time
    public void assessPrioritiesConcurrently(List<RescueIncident> toAssess) throws InterruptedException {
        List<Thread> threads = new ArrayList<>();
        for (RescueIncident incident : toAssess) {
            Thread t = new Thread(() -> priorityCalculator.assess(incident));
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
    }

    // Concurrency 3: search for suitable teams for every pending incident at the same time,
    // then assign them one by one in priority order, so Critical incidents get a team first
    public int autoAssignPending(RescueCoordinator coordinator) throws InterruptedException {
        List<RescueIncident> pending = getPendingIncidents();          // already sorted, Critical first
        List<List<RescueTeam>> searchResults = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) {
            searchResults.add(null);
        }

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) {
            final int index = i;                                       // each thread fills its own slot
            Thread t = new Thread(() -> searchResults.set(index, findSuitableTeams(pending.get(index))));
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }

        int assignedCount = 0;
        for (int i = 0; i < pending.size(); i++) {
            if (tryAssign(pending.get(i), searchResults.get(i), coordinator)) {
                assignedCount++;
            }
        }
        return assignedCount;
    }

    // Tries each suitable team in turn. A team found in the search may have been filled
    // by a higher-priority incident since, so the assignment can still fail.
    private boolean tryAssign(RescueIncident incident, List<RescueTeam> candidates, RescueCoordinator coordinator) {
        for (RescueTeam team : candidates) {
            try {
                assignTeam(incident, team, coordinator);
                System.out.println("  " + incident.getIncidentId() + " (" + incident.getPriorityLevel()
                        + ") -> assigned to " + team.getTeamId());
                return true;
            } catch (TeamUnavailableException | MissingEquipmentException e) {
                // this team is now full: try the next one
            } catch (InvalidStatusException e) {
                return false;
            }
        }
        System.out.println("  " + incident.getIncidentId() + " (" + incident.getPriorityLevel()
                + ") -> no suitable team available, stays Pending Assignment");
        AuditLogger.log("PENDING_ASSIGNMENT", incident.getIncidentId(), "no suitable team available");
        return false;
    }
}
