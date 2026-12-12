package com.yupi.yuaiagent.knowflow.erp.planning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningBom;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningCalendar;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningResource;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningRouting;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningBomMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningCalendarMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningResourceMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningRoutingMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.Bom;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.CalendarLine;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.CalendarSlot;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ManufacturingOverview;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OperationStep;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ResourceLine;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.Routing;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.SummaryCard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class ManufacturingDataService {

    private final PlanningBomMapper bomMapper;
    private final PlanningRoutingMapper routingMapper;
    private final PlanningResourceMapper resourceMapper;
    private final PlanningCalendarMapper calendarMapper;
    private final ObjectMapper objectMapper;

    public ManufacturingOverview overview() {
        List<Bom> boms = listBoms();
        List<Routing> routings = listRoutings();
        List<ResourceLine> resources = listResources();
        List<CalendarLine> calendars = listCalendars();
        long riskCount = boms.stream().filter(item -> !"有效".equals(item.status())).count()
                + routings.stream().filter(item -> !"有效".equals(item.status())).count()
                + resources.stream().filter(item -> !"可用".equals(item.status())).count()
                + calendars.stream().filter(item -> !"可用".equals(item.status())).count();
        return new ManufacturingOverview(
                List.of(
                        new SummaryCard("有效 BOM", String.valueOf(boms.stream().filter(item -> "有效".equals(item.status())).count()), "从 MySQL 读取，可参与齐套检查"),
                        new SummaryCard("工艺路线", String.valueOf(routings.size()), "维护工序、标准工时与工作中心"),
                        new SummaryCard("工作中心", String.valueOf(resources.size()), "车间、产线与关键设备资源"),
                        new SummaryCard("风险资料", String.valueOf(riskCount), "BOM、工艺、设备日历中需要确认的项")
                ),
                boms,
                routings,
                resources,
                calendars
        );
    }

    public List<Bom> listBoms() {
        return bomMapper.selectList(new LambdaQueryWrapper<PlanningBom>()
                        .orderByAsc(PlanningBom::getProductCode)
                        .orderByDesc(PlanningBom::getVersion))
                .stream()
                .map(this::toBom)
                .toList();
    }

    public Bom createBom(Bom request) {
        PlanningBom entity = new PlanningBom();
        applyBom(entity, request, null);
        bomMapper.insert(entity);
        return toBom(entity);
    }

    public Bom updateBom(String id, Bom request) {
        PlanningBom entity = findBom(id);
        applyBom(entity, request, entity.getBomCode());
        bomMapper.updateById(entity);
        return toBom(entity);
    }

    public Bom publishBom(String id) {
        PlanningBom entity = findBom(id);
        if (StringUtils.hasText(entity.getProductCode())) {
            List<PlanningBom> sameProduct = bomMapper.selectList(new LambdaQueryWrapper<PlanningBom>()
                    .eq(PlanningBom::getProductCode, entity.getProductCode()));
            for (PlanningBom item : sameProduct) {
                if (!item.getId().equals(entity.getId()) && "有效".equals(item.getStatus())) {
                    item.setStatus("草稿");
                    item.setRisk("已有新版本发布，当前版本转为草稿。");
                    bomMapper.updateById(item);
                }
            }
        }
        entity.setStatus("有效");
        entity.setRisk(StringUtils.hasText(entity.getRisk()) ? entity.getRisk() : "可参与订单池齐套检查。");
        bomMapper.updateById(entity);
        return toBom(entity);
    }

    public List<Routing> listRoutings() {
        return routingMapper.selectList(new LambdaQueryWrapper<PlanningRouting>()
                        .orderByAsc(PlanningRouting::getProductCode)
                        .orderByDesc(PlanningRouting::getVersion))
                .stream()
                .map(this::toRouting)
                .toList();
    }

    public Routing createRouting(Routing request) {
        PlanningRouting entity = new PlanningRouting();
        applyRouting(entity, request, null);
        routingMapper.insert(entity);
        return toRouting(entity);
    }

    public Routing updateRouting(String id, Routing request) {
        PlanningRouting entity = findRouting(id);
        applyRouting(entity, request, entity.getRoutingCode());
        routingMapper.updateById(entity);
        return toRouting(entity);
    }

    public List<ResourceLine> listResources() {
        return resourceMapper.selectList(new LambdaQueryWrapper<PlanningResource>()
                        .orderByAsc(PlanningResource::getWorkshop)
                        .orderByAsc(PlanningResource::getResourceCode))
                .stream()
                .map(item -> new ResourceLine(
                        item.getResourceCode(),
                        item.getWorkshop(),
                        item.getName(),
                        item.getStatus(),
                        item.getEquipmentCount() == null ? 0 : item.getEquipmentCount(),
                        item.getLoadText(),
                        item.getShiftText(),
                        item.getNote()
                ))
                .toList();
    }

    public ResourceLine createResource(ResourceLine request) {
        PlanningResource entity = new PlanningResource();
        applyResource(entity, request, null);
        resourceMapper.insert(entity);
        return toResourceLine(entity);
    }

    public ResourceLine updateResource(String id, ResourceLine request) {
        PlanningResource entity = findResource(id);
        applyResource(entity, request, entity.getResourceCode());
        resourceMapper.updateById(entity);
        return toResourceLine(entity);
    }

    public List<CalendarLine> listCalendars() {
        return calendarMapper.selectList(new LambdaQueryWrapper<PlanningCalendar>()
                        .orderByAsc(PlanningCalendar::getLineCode))
                .stream()
                .map(this::toCalendarLine)
                .toList();
    }

    public CalendarLine createCalendar(CalendarLine request) {
        PlanningCalendar entity = new PlanningCalendar();
        applyCalendar(entity, request, null);
        calendarMapper.insert(entity);
        return toCalendarLine(entity);
    }

    public CalendarLine updateCalendar(String id, CalendarLine request) {
        PlanningCalendar entity = findCalendar(id);
        applyCalendar(entity, request, entity.getLineCode());
        calendarMapper.updateById(entity);
        return toCalendarLine(entity);
    }

    private Bom toBom(PlanningBom item) {
        return new Bom(
                item.getBomCode(),
                item.getProductCode(),
                item.getProductName(),
                item.getVersion(),
                item.getMaterialCount() == null ? 0 : item.getMaterialCount(),
                item.getKeyMaterials(),
                item.getLossRate(),
                item.getStatus(),
                item.getRisk(),
                readJson(item.getItemsJson(), new TypeReference<List<BomItem>>() {
                }, List.of())
        );
    }

    private Routing toRouting(PlanningRouting item) {
        return new Routing(
                item.getRoutingCode(),
                item.getProductCode(),
                item.getProductName(),
                item.getVersion(),
                item.getStatus(),
                item.getTotalHours(),
                readJson(item.getOperationsJson(), new TypeReference<List<OperationStep>>() {
                }, List.of())
        );
    }

    private ResourceLine toResourceLine(PlanningResource item) {
        return new ResourceLine(
                item.getResourceCode(),
                item.getWorkshop(),
                item.getName(),
                item.getStatus(),
                item.getEquipmentCount() == null ? 0 : item.getEquipmentCount(),
                item.getLoadText(),
                item.getShiftText(),
                item.getNote()
        );
    }

    private CalendarLine toCalendarLine(PlanningCalendar item) {
        return new CalendarLine(
                item.getLineCode(),
                item.getLineName(),
                item.getStatus(),
                item.getLoadText(),
                item.getImpact(),
                readJson(item.getSlotsJson(), new TypeReference<List<CalendarSlot>>() {
                }, List.of())
        );
    }

    private void applyBom(PlanningBom entity, Bom request, String fallbackCode) {
        requireText(request.productCode(), "商品编码不能为空");
        requireText(request.productName(), "商品名称不能为空");
        requireText(request.version(), "BOM 版本不能为空");
        List<BomItem> items = request.items() == null ? List.of() : request.items();
        entity.setBomCode(codeOrDefault(request.id(), fallbackCode, "BOM", request.productCode(), request.version()));
        entity.setProductCode(request.productCode().trim());
        entity.setProductName(request.productName().trim());
        entity.setVersion(request.version().trim());
        entity.setMaterialCount(items.isEmpty() ? Math.max(0, request.materialCount()) : items.size());
        entity.setKeyMaterials(StringUtils.hasText(request.keyMaterials()) ? request.keyMaterials().trim() : keyMaterials(items));
        entity.setLossRate(StringUtils.hasText(request.lossRate()) ? request.lossRate().trim() : "0%");
        entity.setStatus(StringUtils.hasText(request.status()) ? request.status().trim() : "草稿");
        entity.setRisk(request.risk());
        entity.setItemsJson(writeJson(items));
    }

    private void applyRouting(PlanningRouting entity, Routing request, String fallbackCode) {
        requireText(request.productCode(), "商品编码不能为空");
        requireText(request.productName(), "商品名称不能为空");
        requireText(request.version(), "工艺版本不能为空");
        List<OperationStep> operations = request.operations() == null ? List.of() : request.operations();
        entity.setRoutingCode(codeOrDefault(request.id(), fallbackCode, "ROUTE", request.productCode(), request.version()));
        entity.setProductCode(request.productCode().trim());
        entity.setProductName(request.productName().trim());
        entity.setVersion(request.version().trim());
        entity.setStatus(StringUtils.hasText(request.status()) ? request.status().trim() : "草稿");
        entity.setTotalHours(StringUtils.hasText(request.totalHours()) ? request.totalHours().trim() : totalHours(operations));
        entity.setOperationsJson(writeJson(operations));
    }

    private void applyResource(PlanningResource entity, ResourceLine request, String fallbackCode) {
        requireText(request.workshop(), "车间不能为空");
        requireText(request.name(), "资源名称不能为空");
        entity.setResourceCode(codeOrDefault(request.id(), fallbackCode, "RES", request.workshop(), request.name()));
        entity.setWorkshop(request.workshop().trim());
        entity.setName(request.name().trim());
        entity.setStatus(StringUtils.hasText(request.status()) ? request.status().trim() : "可用");
        entity.setEquipmentCount(Math.max(0, request.equipmentCount()));
        entity.setLoadText(StringUtils.hasText(request.load()) ? request.load().trim() : "0%");
        entity.setShiftText(StringUtils.hasText(request.shift()) ? request.shift().trim() : "默认班次");
        entity.setNote(request.note());
    }

    private void applyCalendar(PlanningCalendar entity, CalendarLine request, String fallbackCode) {
        requireText(request.name(), "设备或产线名称不能为空");
        List<CalendarSlot> slots = request.slots() == null ? List.of() : request.slots();
        entity.setLineCode(codeOrDefault(request.id(), fallbackCode, "LINE", request.name(), ""));
        entity.setLineName(request.name().trim());
        entity.setStatus(StringUtils.hasText(request.status()) ? request.status().trim() : "可用");
        entity.setLoadText(StringUtils.hasText(request.load()) ? request.load().trim() : "0%");
        entity.setImpact(request.impact());
        entity.setSlotsJson(writeJson(slots));
    }

    private PlanningBom findBom(String id) {
        PlanningBom entity = bomMapper.selectOne(new LambdaQueryWrapper<PlanningBom>()
                .eq(PlanningBom::getBomCode, id)
                .last("limit 1"));
        if (entity == null && isNumeric(id)) {
            entity = bomMapper.selectById(Long.valueOf(id));
        }
        if (entity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "BOM 不存在：" + id);
        }
        return entity;
    }

    private PlanningRouting findRouting(String id) {
        PlanningRouting entity = routingMapper.selectOne(new LambdaQueryWrapper<PlanningRouting>()
                .eq(PlanningRouting::getRoutingCode, id)
                .last("limit 1"));
        if (entity == null && isNumeric(id)) {
            entity = routingMapper.selectById(Long.valueOf(id));
        }
        if (entity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "工艺路线不存在：" + id);
        }
        return entity;
    }

    private PlanningResource findResource(String id) {
        PlanningResource entity = resourceMapper.selectOne(new LambdaQueryWrapper<PlanningResource>()
                .eq(PlanningResource::getResourceCode, id)
                .last("limit 1"));
        if (entity == null && isNumeric(id)) {
            entity = resourceMapper.selectById(Long.valueOf(id));
        }
        if (entity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "资源设备不存在：" + id);
        }
        return entity;
    }

    private PlanningCalendar findCalendar(String id) {
        PlanningCalendar entity = calendarMapper.selectOne(new LambdaQueryWrapper<PlanningCalendar>()
                .eq(PlanningCalendar::getLineCode, id)
                .last("limit 1"));
        if (entity == null && isNumeric(id)) {
            entity = calendarMapper.selectById(Long.valueOf(id));
        }
        if (entity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "设备日历不存在：" + id);
        }
        return entity;
    }

    private void requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private String codeOrDefault(String requestCode, String fallbackCode, String prefix, String partA, String partB) {
        if (StringUtils.hasText(requestCode) && !isNumeric(requestCode)) {
            return requestCode.trim();
        }
        if (StringUtils.hasText(fallbackCode)) {
            return fallbackCode;
        }
        String raw = (partA + "-" + partB).replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}]+", "-");
        String normalized = raw.replaceAll("^-+|-+$", "").toUpperCase(Locale.ROOT);
        return prefix + "-" + (StringUtils.hasText(normalized) ? normalized : System.currentTimeMillis());
    }

    private String keyMaterials(List<BomItem> items) {
        String value = items.stream()
                .map(BomItem::materialName)
                .filter(StringUtils::hasText)
                .limit(5)
                .reduce((left, right) -> left + "、" + right)
                .orElse("");
        return StringUtils.hasText(value) ? value : null;
    }

    private String totalHours(List<OperationStep> operations) {
        return operations.isEmpty() ? "待确认" : operations.size() + " 道工序";
    }

    private boolean isNumeric(String value) {
        return StringUtils.hasText(value) && value.chars().allMatch(Character::isDigit);
    }

    private <T> T readJson(String json, TypeReference<T> typeReference, T fallback) {
        if (!StringUtils.hasText(json)) {
            return fallback;
        }
        try {
            return objectMapper.readValue(json, typeReference);
        } catch (Exception e) {
            log.warn("ERP planning manufacturing JSON parse failed: {}", e.getMessage());
            return fallback;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("ERP manufacturing JSON serialize failed", e);
        }
    }
}
