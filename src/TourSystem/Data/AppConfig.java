package TourSystem.Data;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.google.gson.Gson;

public class AppConfig {
    public static class RefundTier {
        private int minDaysBefore;
        private int refundPercent;
        public RefundTier() { }
        public RefundTier(int minDaysBefore, int refundPercent) {
            this.minDaysBefore = minDaysBefore;
            this.refundPercent = refundPercent;
        }
        public int getMinDaysBefore() { return minDaysBefore; }
        public int getRefundPercent() { return refundPercent; }
    }

    // giá trị mặc định: dùng khi file thiếu khóa hoặc không có file
    private String dataDirectory = "./data";
    private double depositRate = 0.30;
    private int seatHoldMinutes = 30;
    private int guidePerPassengers = 20;
    private int passwordMinLength = 8;
    private int resetCodeLength = 6;
    private int resetCodeMinutes = 10;
    private int maxResetAttempts = 5;
    private String outboxPath = "./outbox";
    private List<RefundTier> refundTiers = new ArrayList<>();

    public static AppConfig load(String path) {
        Path file = Paths.get(path);
        if (!Files.exists(file)) {
            System.out.println("Không thấy " + path + ", dùng cấu hình mặc định");
            return new AppConfig();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            AppConfig cfg = new Gson().fromJson(reader, AppConfig.class);
            if (cfg == null) cfg = new AppConfig();
            cfg.validate();
            return cfg;
        } catch (Exception ex) {
            throw new IllegalStateException("Không đọc được cấu hình " + path, ex);
        }
    }

    private void validate() {
        if (dataDirectory == null || dataDirectory.isBlank()) {
            throw new IllegalStateException("dataDirectory không được để trống");
        }
        if (!Double.isFinite(depositRate) || depositRate <= 0 || depositRate > 1) {
            throw new IllegalStateException("depositRate phải nằm trong khoảng (0, 1]");
        }
        if (seatHoldMinutes <= 0) throw new IllegalStateException("seatHoldMinutes phải lớn hơn 0");
        if (guidePerPassengers <= 0) throw new IllegalStateException("guidePerPassengers phải lớn hơn 0");
        if (passwordMinLength <= 0) throw new IllegalStateException("passwordMinLength phải lớn hơn 0");
        if (resetCodeLength <= 0) throw new IllegalStateException("resetCodeLength phải lớn hơn 0");
        if (resetCodeMinutes <= 0) throw new IllegalStateException("resetCodeMinutes phải lớn hơn 0");
        if (maxResetAttempts <= 0) throw new IllegalStateException("maxResetAttempts phải lớn hơn 0");
        if (outboxPath == null || outboxPath.isBlank()) {
            throw new IllegalStateException("outboxPath không được để trống");
        }
        if (refundTiers == null) throw new IllegalStateException("refundTiers không được null");
        for (int i = 0; i < refundTiers.size(); i++) {
            RefundTier tier = refundTiers.get(i);
            if (tier == null) throw new IllegalStateException("refundTiers có phần tử null tại vị trí " + i);
            if (tier.getMinDaysBefore() < 0) {
                throw new IllegalStateException("refundTiers.minDaysBefore không được âm tại vị trí " + i);
            }
            if (tier.getRefundPercent() < 0 || tier.getRefundPercent() > 100) {
                throw new IllegalStateException("refundTiers.refundPercent phải nằm trong khoảng 0..100 tại vị trí " + i);
            }
        }
    }

    public String getDataDirectory() { return dataDirectory; }
    public double getDepositRate() { return depositRate; }
    public int getSeatHoldMinutes() { return seatHoldMinutes; }
    public int getGuidePerPassengers() { return guidePerPassengers; }
    public int getPasswordMinLength() { return passwordMinLength; }
    public int getResetCodeLength() { return resetCodeLength; }
    public int getResetCodeMinutes() { return resetCodeMinutes; }
    public int getMaxResetAttempts() { return maxResetAttempts; }
    public String getOutboxPath() { return outboxPath; }
    public List<RefundTier> getRefundTiers() {
        return Collections.unmodifiableList(new ArrayList<>(refundTiers));
    }
}
