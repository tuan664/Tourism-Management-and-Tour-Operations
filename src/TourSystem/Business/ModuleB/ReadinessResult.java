package TourSystem.Business.ModuleB;

import java.util.List;

public class ReadinessResult {
    private final boolean Ready;
    private final List<String> Issues;
    public ReadinessResult(List<String> issues) { Issues = List.copyOf(issues); Ready = Issues.isEmpty(); }
    public boolean isReady() { return Ready; }
    public List<String> getIssues() { return Issues; }
    public String summary() { return Ready ? "Đủ điều kiện READY" : String.join("; ", Issues); }
}
