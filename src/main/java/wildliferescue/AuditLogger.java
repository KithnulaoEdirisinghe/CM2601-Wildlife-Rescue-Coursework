// Urban Wildlife Rescue Coordination System
// E. A. K. R. Edirisinghe | RGU ID: 2609865 | IIT ID: 20251248
package wildliferescue;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Logging: an append-only audit trail of every data-changing action
public class AuditLogger {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static String logFile = "logs/audit_log.txt";

    // package-private: lets the tests write to a test file instead of the real log
    static void setLogFile(String path) {
        logFile = path;
    }

    static String getLogFile() {
        return logFile;
    }

    // synchronized: several threads may write to the log at the same moment
    public static synchronized void log(String action, String id, String detail) {
        String line = LocalDateTime.now().format(TIMESTAMP_FORMAT) + " | " + action + " | " + id + " | " + detail;
        File parent = new File(logFile).getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (PrintWriter writer = new PrintWriter(new FileWriter(logFile, true))) {   // true = append
            writer.println(line);
        } catch (IOException e) {
            System.out.println("Failed to write to the audit log: " + e.getMessage());
        }
    }
}
