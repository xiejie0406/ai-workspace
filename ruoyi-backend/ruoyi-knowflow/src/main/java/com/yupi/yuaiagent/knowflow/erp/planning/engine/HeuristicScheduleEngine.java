package com.yupi.yuaiagent.knowflow.erp.planning.engine;

import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningResource;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.MaterialReadinessItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OperationStep;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OrderPoolItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ScheduleTaskRow;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class HeuristicScheduleEngine implements ScheduleEngine {

    private static final String BLOCKED = "阻塞";
    private static final String WARNING = "有风险";

    @Override
    public List<ScheduleTaskRow> generate(ScheduleContext context) {
        if (context.orders() == null || context.orders().isEmpty()) {
            return List.of();
        }
        LocalDateTime base = context.strategy().windowStart();
        LocalDateTime windowEnd = context.strategy().windowEnd();
        Map<String, LocalDateTime> resourceCursor = new HashMap<>();
        Set<String> shortageOrders = shortageOrders(context);
        List<OrderPoolItem> sorted = context.orders().stream()
                .sorted(Comparator.comparingInt(this::priorityRank).thenComparing(OrderPoolItem::dueDate))
                .toList();
        List<ScheduleTaskRow> rows = new ArrayList<>();
        for (OrderPoolItem order : sorted) {
            LocalDateTime orderCursor = base.plusHours(rows.size());
            List<OperationStep> operations = context.operationsFor(order);
            if (operations.isEmpty()) {
                operations = List.of(new OperationStep("010", "资料补齐", order.workshop(), "-", "4h", "-", "待确认"));
            }
            for (OperationStep operation : operations) {
                PlanningResource resource = resolveResource(context, operation, order);
                String resourceCode = resource == null ? "UNASSIGNED" : resource.getResourceCode();
                String resourceName = resource == null ? "未分配资源" : resource.getName();
                LocalDateTime available = resourceCursor.getOrDefault(resourceCode, base);
                LocalDateTime start = nextWorkingStart(max(orderCursor, available), context.strategy());
                double hours = Math.max(0.5, parseHours(operation.hours())
                        * quantityFactor(order)
                        * resourceParallelFactor(resource));
                LocalDateTime end = start.plusMinutes(Math.max(30, Math.round(hours * 60)));
                resourceCursor.put(resourceCode, nextWorkingStart(end.plusMinutes(parseChangeoverMinutes(operation.changeover())), context.strategy()));
                orderCursor = end;
                boolean materialBlocked = shortageOrders.contains(order.orderNo());
                boolean bottleneck = isBottleneck(resource);
                String level = taskLevel(order, materialBlocked, bottleneck, end, windowEnd);
                String taskId = context.planId() + "-" + order.orderNo() + "-" + operation.no();
                rows.add(new ScheduleTaskRow(
                        null,
                        taskId,
                        order.orderNo(),
                        order.productCode(),
                        order.productName(),
                        operation.no(),
                        operation.name(),
                        resourceCode,
                        resourceName,
                        formatDateTime(start),
                        formatDateTime(end),
                        hours,
                        level,
                        "急单".equals(order.priority()),
                        riskText(order, materialBlocked, bottleneck, end, windowEnd)
                ));
            }
        }
        return rows;
    }

    private PlanningResource resolveResource(ScheduleContext context, OperationStep operation, OrderPoolItem order) {
        for (ResourceMatchRule rule : context.resourceRules()) {
            if (matches(rule.operationKeyword(), operation.name())
                    && matches(rule.workCenterKeyword(), operation.workCenter())
                    && matches(rule.equipmentKeyword(), operation.equipment())) {
                PlanningResource resource = context.resourcesByCode().get(rule.resourceCode());
                if (resource != null) {
                    return resource;
                }
            }
        }
        String operationText = text(operation.name()) + text(operation.workCenter()) + text(operation.equipment());
        return context.resourcesByCode().values().stream()
                .filter(resource -> containsToken(operationText, resource.getName())
                        || containsToken(operationText, resource.getWorkshop()))
                .findFirst()
                .or(() -> context.resourcesByCode().values().stream()
                        .filter(resource -> Objects.equals(resource.getWorkshop(), order.workshop()))
                        .findFirst())
                .or(() -> context.resourcesByCode().values().stream().findFirst())
                .orElse(null);
    }

    private boolean matches(String keyword, String value) {
        return !StringUtils.hasText(keyword) || text(value).contains(keyword.trim());
    }

    private boolean containsToken(String haystack, String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String normalized = value.replace("/", " ").replace("／", " ");
        for (String token : normalized.split("\\s+")) {
            if (StringUtils.hasText(token) && haystack.contains(token.trim())) {
                return true;
            }
        }
        return false;
    }

    private Set<String> shortageOrders(ScheduleContext context) {
        if (context.readiness() == null || context.readiness().materialItems() == null) {
            return Set.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (MaterialReadinessItem item : context.readiness().materialItems()) {
            if (item.shortageQty() > 0 || "BOM用量缺失".equals(item.status()) || "BOM缺失".equals(item.status())) {
                result.add(item.orderNo());
            }
        }
        return result;
    }

    private int priorityRank(OrderPoolItem order) {
        if ("急单".equals(order.priority())) {
            return 0;
        }
        if ("高".equals(order.priority())) {
            return 1;
        }
        return 2;
    }

    private String taskLevel(OrderPoolItem order, boolean materialBlocked, boolean bottleneck, LocalDateTime end, LocalDateTime windowEnd) {
        if (materialBlocked || BLOCKED.equals(order.readiness())) {
            return "blocked";
        }
        if ("急单".equals(order.priority())) {
            return "locked";
        }
        if (bottleneck) {
            return "bottleneck";
        }
        if (end.isAfter(windowEnd) || WARNING.equals(order.readiness())) {
            return "warning";
        }
        return "normal";
    }

    private String riskText(OrderPoolItem order, boolean materialBlocked, boolean bottleneck, LocalDateTime end, LocalDateTime windowEnd) {
        if (materialBlocked || BLOCKED.equals(order.readiness())) {
            return StringUtils.hasText(order.risk()) ? order.risk() : "存在物料或资料阻塞，发布前必须人工确认。";
        }
        if (bottleneck) {
            return "资源处于高负荷或瓶颈状态，建议检查加班、外协或后置策略。";
        }
        if (end.isAfter(windowEnd)) {
            return "预计超出当前排产窗口。";
        }
        return order.risk();
    }

    private boolean isBottleneck(PlanningResource resource) {
        if (resource == null) {
            return false;
        }
        String text = text(resource.getStatus()) + text(resource.getLoadText());
        if (text.contains("瓶颈") || text.contains("高负荷")) {
            return true;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(text);
        return matcher.find() && Integer.parseInt(matcher.group(1)) >= 90;
    }

    private double parseHours(String value) {
        if (!StringUtils.hasText(value)) {
            return 3;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(value);
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : 3;
    }

    private double quantityFactor(OrderPoolItem order) {
        double qty = parseQty(order.qty());
        if (qty <= 0) {
            return 1.0;
        }
        if (qty <= 1500) {
            return 0.75;
        }
        if (qty <= 3000) {
            return 1.0;
        }
        if (qty <= 5000) {
            return 1.2;
        }
        return 1.5;
    }

    private double resourceParallelFactor(PlanningResource resource) {
        if (resource == null || resource.getEquipmentCount() == null) {
            return 1.0;
        }
        int count = resource.getEquipmentCount();
        if (count >= 8) {
            return 0.75;
        }
        if (count >= 4) {
            return 0.85;
        }
        if (count <= 1) {
            return 1.2;
        }
        return 1.0;
    }

    private long parseChangeoverMinutes(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(value);
        if (!matcher.find()) {
            return 0;
        }
        long number = Long.parseLong(matcher.group(1));
        return value.toLowerCase().contains("h") ? number * 60 : number;
    }

    private LocalDateTime nextWorkingStart(LocalDateTime value, ScheduleStrategy strategy) {
        LocalDateTime result = value;
        if (result.isBefore(strategy.windowStart())) {
            result = strategy.windowStart();
        }
        if (result.getHour() < 8) {
            result = result.withHour(8).withMinute(0);
        }
        if (result.getHour() >= 22) {
            result = result.plusDays(1).withHour(8).withMinute(0);
        }
        return result;
    }

    private LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private double parseQty(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(value.replace(",", ""));
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : 0;
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "待定" : value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private String text(String value) {
        return value == null ? "" : value;
    }
}
