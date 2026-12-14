// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

// Concurrency testing: the result must be the same every time, however the threads are scheduled
class ConcurrencyTest {

    @BeforeEach
    void setUp() {
        TestData.useTestFiles();
    }

    @Test
    void incidentsCreatedOnManyThreadsGetUniqueIds() throws Exception {
        int threadCount = 50;
        String[] ids = new String[threadCount];
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            Thread t = new Thread(() -> {
                try {
                    ids[index] = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", false).getIncidentId();
                } catch (Exception e) {
                    ids[index] = "ERROR";
                }
            });
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        Set<String> unique = new HashSet<>(List.of(ids));
        assertEquals(threadCount, unique.size());
        assertFalse(unique.contains("ERROR"));
    }

    @Test
    void aTeamIsNeverGivenMoreIncidentsThanItsMaximum() throws Exception {
        // repeated, because a race condition might only show up on some runs
        for (int run = 0; run < 20; run++) {
            RescueTeam team = TestData.makeTeam("T01", 2, "Bird", "Bird handling");
            AtomicInteger successes = new AtomicInteger(0);
            List<Thread> threads = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                RescueIncident incident = TestData.makeIncident("Bird", "INJURED", 1, "ROAD", true);
                Thread t = new Thread(() -> {
                    try {
                        team.assignIncident(incident);
                        successes.incrementAndGet();
                    } catch (TeamUnavailableException | MissingEquipmentException e) {
                        // expected for the threads that arrive after the team is full
                    }
                });
                threads.add(t);
                t.start();
            }
            for (Thread t : threads) {
                t.join();
            }
            assertEquals(2, successes.get());
            assertEquals(2, team.getActiveIncidentCount());
        }
    }

    @Test
    void reportsProcessedConcurrentlyAreAllStored() throws Exception {
        IncidentManager manager = new IncidentManager();
        List<RescueIncident> reports = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            reports.add(TestData.makeIncident("Mammal", "TRAPPED", 1, "WATER", false));
        }
        assertEquals(20, manager.processReportsConcurrently(reports));
        assertEquals(20, manager.getIncidents().size());
        for (RescueIncident incident : manager.getIncidents()) {
            assertNotNull(incident.getPriorityLevel());       // every report was assessed
        }
    }

    @Test
    void prioritiesCalculatedConcurrentlyMatchTheSingleThreadedResult() throws Exception {
        IncidentManager manager = new IncidentManager();
        PriorityCalculator calculator = new PriorityCalculator();
        List<RescueIncident> incidents = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            incidents.add(TestData.makeIncident("Bird", (i % 2 == 0) ? "INJURED" : "DISPLACED", i % 6 + 1,
                    "PARK", i % 3 == 0));
        }
        manager.assessPrioritiesConcurrently(incidents);
        for (RescueIncident incident : incidents) {
            assertEquals(calculator.calculateScore(incident), incident.getPriorityScore());
        }
    }
}
