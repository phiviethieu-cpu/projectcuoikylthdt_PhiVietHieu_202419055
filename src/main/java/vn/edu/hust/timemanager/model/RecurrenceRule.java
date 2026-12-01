package vn.edu.hust.timemanager.model;

import java.time.LocalDateTime;

public enum RecurrenceRule {
    DAILY("hằng ngày"),
    WEEKLY("hằng tuần"),
    MONTHLY("hằng tháng");

    private final String label;

    RecurrenceRule(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public LocalDateTime next(LocalDateTime from) {
        return switch (this) {
            case DAILY -> from.plusDays(1);
            case WEEKLY -> from.plusWeeks(1);
            // plusMonths tự lùi về ngày cuối tháng, vd 31/01 -> 28/02
            case MONTHLY -> from.plusMonths(1);
        };
    }
}
