package TourSystem.Business.ModuleC;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import TourSystem.Data.AppConfig;

public class FileNotificationSender implements INotificationSender {
    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSSSSS");

    private final String outboxPath;

    public FileNotificationSender(String outboxPath) {
        if (outboxPath == null || outboxPath.isBlank()) {
            throw new IllegalArgumentException("outboxPath không được để trống");
        }
        this.outboxPath = outboxPath.trim();
    }

    public FileNotificationSender(AppConfig config) {
        this(config == null ? null : config.getOutboxPath());
    }

    @Override
    public void Send(String recipient, String subject, String message) {
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException("recipient không được để trống");
        }
        if (subject == null) {
            throw new IllegalArgumentException("subject không được null");
        }
        if (message == null) {
            throw new IllegalArgumentException("message không được null");
        }

        Path directory = Paths.get(outboxPath);
        try {
            Files.createDirectories(directory);
            String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP);
            String safeTimestamp = timestamp;
            Path file = directory.resolve("notification-" + safeTimestamp + ".txt");
            int suffix = 0;
            while (Files.exists(file)) {
                suffix++;
                file = directory.resolve("notification-" + safeTimestamp + "-" + suffix + ".txt");
            }

            String content = "To: " + recipient.trim()
                    + System.lineSeparator()
                    + "Subject: " + subject
                    + System.lineSeparator()
                    + "SentAt: " + LocalDateTime.now()
                    + System.lineSeparator()
                    + "Message:" + System.lineSeparator()
                    + message;

            Files.writeString(file, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            throw new UncheckedIOException("Không ghi được thông báo vào outbox: " + outboxPath, ex);
        }
    }
}
