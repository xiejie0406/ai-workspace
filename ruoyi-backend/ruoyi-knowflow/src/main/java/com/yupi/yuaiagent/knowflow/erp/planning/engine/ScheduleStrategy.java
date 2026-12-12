package com.yupi.yuaiagent.knowflow.erp.planning.engine;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public record ScheduleStrategy(
        LocalDate startDate,
        LocalDate endDate,
        String goal,
        List<String> adjustments) {

    public LocalDateTime windowStart() {
        return startDate.atTime(8, 0);
    }

    public LocalDateTime windowEnd() {
        return endDate.atTime(22, 0);
    }

    public int windowDays() {
        return Math.max(1, (int) ChronoUnit.DAYS.between(startDate, endDate) + 1);
    }
}
