// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuditLoggerTest {

    private Path logPath;

    @BeforeEach
    void setUp() throws IOException {
        TestData.useTestFiles();
        logPath = Path.of(AuditLogger.getLogFile());
        Files.deleteIfExists(logPath);
    }

    @Test
    void appendsAFormattedLine() throws IOException {
        AuditLogger.log("TEST_ACTION", "INC999", "detail text");

        List<String> lines = Files.readAllLines(logPath);
        String lastLine = lines.get(lines.size() - 1);
        assertEquals(1, lines.size());
        assertTrue(lastLine.contains("TEST_ACTION"));
        assertTrue(lastLine.contains("INC999"));
        assertTrue(lastLine.matches("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} \\|.*"));
    }

    @Test
    void neverOverwritesEarlierEntries() throws IOException {
        AuditLogger.log("FIRST", "INC001", "one");
        AuditLogger.log("SECOND", "INC002", "two");
        List<String> lines = Files.readAllLines(logPath);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("FIRST"));
    }
}
