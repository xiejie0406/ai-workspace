package com.yupi.yuaiagent.knowflow.erp.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversation;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationMessage;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationParam;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationResult;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalMessageItemImage;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalMessageItemText;
import com.alibaba.dashscope.common.MultiModalMessage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import com.yupi.yuaiagent.constant.FileConstant;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiFile;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiSession;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttachment;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttributeTemplate;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttributeValue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCategory;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCustomerPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductDedupCandidate;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductDedupDecision;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportAuditLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportError;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportMapping;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportRow;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportTask;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductParseLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityIssue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductSupplierPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductUnit;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ErpAiFileMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ErpAiSessionMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAttachmentMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAttributeTemplateMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAttributeValueMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductCategoryMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductCustomerPartMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductDedupCandidateMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductDedupDecisionMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportErrorMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportMappingMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportRowMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductParseLogMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductQualityIssueMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductSupplierPartMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductUnitMapper;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.CategoryTreeNode;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.DedupDecisionSummary;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductAiSuggestion;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductDetailBundle;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductGovernanceSummary;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductImportOverview;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductListResult;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductOptions;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductActionResult;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.SimilarProduct;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.hslf.usermodel.HSLFShape;
import org.apache.poi.hslf.usermodel.HSLFSlide;
import org.apache.poi.hslf.usermodel.HSLFSlideShow;
import org.apache.poi.hslf.usermodel.HSLFTextShape;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextShape;
import cn.knowflow.vendor.springai.chat.client.ChatClient;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.reader.pdf.PagePdfDocumentReader;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductAssistantService {

    private static final String ASSISTANT_TYPE = "item";
    private static final List<String> AI_EXTRACT_FIELDS = List.of(
            "productCode", "productName", "productType", "categoryName", "specModel", "unit",
            "material", "color", "brand", "drawingNo", "version", "customerPartNo",
            "supplierPartNo", "barcode", "purchasePrice", "costPrice", "salePrice",
            "currency", "taxRate", "minOrderQty", "safetyStock", "leadTimeDays"
    );
    private static final Map<String, FieldTarget> FIELD_TARGETS = buildFieldTargets();

    private final ErpAiSessionMapper sessionMapper;
    private final ErpAiFileMapper fileMapper;
    private final ProductImportTaskMapper taskMapper;
    private final ProductImportMappingMapper mappingMapper;
    private final ProductImportRowMapper rowMapper;
    private final ProductImportErrorMapper errorMapper;
    private final ProductDedupCandidateMapper dedupCandidateMapper;
    private final ProductDedupDecisionMapper dedupDecisionMapper;
    private final ProductParseLogMapper parseLogMapper;
    private final ProductImportAuditLogMapper auditLogMapper;
    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;
    private final ProductUnitMapper unitMapper;
    private final ProductAttributeTemplateMapper attributeTemplateMapper;
    private final ProductAttributeValueMapper attributeValueMapper;
    private final ProductCustomerPartMapper customerPartMapper;
    private final ProductSupplierPartMapper supplierPartMapper;
    private final ProductAttachmentMapper attachmentMapper;
    private final ProductQualityIssueMapper qualityIssueMapper;
    private final ObjectMapper objectMapper;
    private final ChatClient extractionChatClient;
    private final JdbcTemplate vectorJdbcTemplate;

    @Value("${knowflow.ai.api-key:}")
    private String dashScopeApiKey;

    public ProductAssistantService(
            ErpAiSessionMapper sessionMapper,
            ErpAiFileMapper fileMapper,
            ProductImportTaskMapper taskMapper,
            ProductImportMappingMapper mappingMapper,
            ProductImportRowMapper rowMapper,
            ProductImportErrorMapper errorMapper,
            ProductDedupCandidateMapper dedupCandidateMapper,
            ProductDedupDecisionMapper dedupDecisionMapper,
            ProductParseLogMapper parseLogMapper,
            ProductImportAuditLogMapper auditLogMapper,
            ProductMapper productMapper,
            ProductCategoryMapper categoryMapper,
            ProductUnitMapper unitMapper,
            ProductAttributeTemplateMapper attributeTemplateMapper,
            ProductAttributeValueMapper attributeValueMapper,
            ProductCustomerPartMapper customerPartMapper,
            ProductSupplierPartMapper supplierPartMapper,
            ProductAttachmentMapper attachmentMapper,
            ProductQualityIssueMapper qualityIssueMapper,
            ChatModel dashscopeChatModel,
            @Qualifier("dataSource") javax.sql.DataSource vectorDataSource,
            ObjectMapper objectMapper) {
        this.sessionMapper = sessionMapper;
        this.fileMapper = fileMapper;
        this.taskMapper = taskMapper;
        this.mappingMapper = mappingMapper;
        this.rowMapper = rowMapper;
        this.errorMapper = errorMapper;
        this.dedupCandidateMapper = dedupCandidateMapper;
        this.dedupDecisionMapper = dedupDecisionMapper;
        this.parseLogMapper = parseLogMapper;
        this.auditLogMapper = auditLogMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.unitMapper = unitMapper;
        this.attributeTemplateMapper = attributeTemplateMapper;
        this.attributeValueMapper = attributeValueMapper;
        this.customerPartMapper = customerPartMapper;
        this.supplierPartMapper = supplierPartMapper;
        this.attachmentMapper = attachmentMapper;
        this.qualityIssueMapper = qualityIssueMapper;
        this.objectMapper = objectMapper;
        this.vectorJdbcTemplate = new JdbcTemplate(vectorDataSource);
        this.extractionChatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem("你是 ERP 商品资料结构化抽取引擎，只输出严格 JSON。")
                .build();
    }

    public List<ErpAiSession> listSessions() {
        return sessionMapper.selectList(new LambdaQueryWrapper<ErpAiSession>()
                .eq(ErpAiSession::getAssistantType, ASSISTANT_TYPE)
                .eq(ErpAiSession::getDeleted, false)
                .orderByDesc(ErpAiSession::getUpdatedAt));
    }

    public ErpAiSession createSession(Map<String, Object> body) {
        ErpAiSession session = new ErpAiSession();
        session.setAssistantType(ASSISTANT_TYPE);
        session.setTitle(text(body.get("title"), "商品资料导入会话"));
        session.setStatus("active");
        session.setDeleted(false);
        sessionMapper.insert(session);
        return session;
    }

    public List<ProductImportTask> listTasks(Long sessionId) {
        LambdaQueryWrapper<ProductImportTask> wrapper = new LambdaQueryWrapper<ProductImportTask>()
                .orderByDesc(ProductImportTask::getUpdatedAt);
        if (sessionId != null) {
            wrapper.eq(ProductImportTask::getSessionId, sessionId);
        }
        return taskMapper.selectList(wrapper);
    }

    public ProductListResult listProducts(Map<String, Object> params) {
        int pageNo = Math.max(toInt(params.get("pageNo"), 1), 1);
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
        int offset = (pageNo - 1) * pageSize;
        LambdaQueryWrapper<Product> countWrapper = buildProductQuery(params);
        Long total = productMapper.selectCount(countWrapper);
        LambdaQueryWrapper<Product> listWrapper = buildProductQuery(params)
                .orderByDesc(Product::getUpdatedAt)
                .last("limit " + offset + ", " + pageSize);
        return new ProductListResult(productMapper.selectList(listWrapper), total, pageNo, pageSize);
    }

    public ProductOptions productOptions() {
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getDeleted, false));
        Set<String> productTypes = new TreeSet<>();
        Set<String> units = new TreeSet<>();
        Set<String> statuses = new TreeSet<>();
        products.forEach(product -> {
            addOption(productTypes, product.getProductType());
            addOption(units, product.getUnit());
            addOption(statuses, product.getStatus());
        });
        // 分类从 product_category 表取
        List<String> categoryNames = categoryMapper.selectList(new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getDeleted, false)
                        .orderByAsc(ProductCategory::getSortOrder))
                .stream()
                .map(ProductCategory::getCategoryName)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        return new ProductOptions(
                new ArrayList<>(productTypes),
                categoryNames,
                new ArrayList<>(units),
                new ArrayList<>(statuses));
    }

    public ProductGovernanceSummary governanceSummary() {
        Long productCount = productMapper.selectCount(new LambdaQueryWrapper<Product>().eq(Product::getDeleted, false));
        Long categoryCount = categoryMapper.selectCount(new LambdaQueryWrapper<ProductCategory>().eq(ProductCategory::getDeleted, false));
        Long unitCount = unitMapper.selectCount(new LambdaQueryWrapper<ProductUnit>().eq(ProductUnit::getDeleted, false));
        Long customerPartCount = customerPartMapper.selectCount(new LambdaQueryWrapper<ProductCustomerPart>().eq(ProductCustomerPart::getDeleted, false));
        Long supplierPartCount = supplierPartMapper.selectCount(new LambdaQueryWrapper<ProductSupplierPart>().eq(ProductSupplierPart::getDeleted, false));
        Long attachmentCount = attachmentMapper.selectCount(new LambdaQueryWrapper<ProductAttachment>().eq(ProductAttachment::getDeleted, false));
        Long openIssueCount = qualityIssueMapper.selectCount(new LambdaQueryWrapper<ProductQualityIssue>().ne(ProductQualityIssue::getStatus, "resolved"));
        int base = 100;
        int qualityScore = Math.max(0, base - Math.min(openIssueCount.intValue() * 3, 70));
        return new ProductGovernanceSummary(
                productCount,
                categoryCount,
                unitCount,
                customerPartCount,
                supplierPartCount,
                attachmentCount,
                openIssueCount,
                qualityScore,
                listCategories(),
                listUnits(),
                listAttributeTemplates(Map.of()),
                listQualityIssues(Map.of("status", "open"))
        );
    }

    public List<CategoryTreeNode> listCategories() {
        List<ProductCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<ProductCategory>()
                .eq(ProductCategory::getDeleted, false)
                .orderByAsc(ProductCategory::getSortOrder)
                .orderByAsc(ProductCategory::getId));
        if (categories.isEmpty()) {
            return List.of();
        }
        // 统计每个分类下的商品数量
        Map<Long, Long> countMap = new HashMap<>();
        for (ProductCategory cat : categories) {
            Long count = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                    .eq(Product::getDeleted, false)
                    .eq(Product::getCategoryId, cat.getId()));
            countMap.put(cat.getId(), count);
        }
        // 构建树形结构
        Map<Long, CategoryTreeNode> nodeMap = new LinkedHashMap<>();
        for (ProductCategory cat : categories) {
            nodeMap.put(cat.getId(), new CategoryTreeNode(
                    cat.getId(), cat.getParentId(), cat.getCategoryCode(),
                    cat.getCategoryName(), cat.getLevel(), cat.getSortOrder(),
                    cat.getStatus(), countMap.getOrDefault(cat.getId(), 0L), new ArrayList<>()
            ));
        }
        List<CategoryTreeNode> roots = new ArrayList<>();
        for (CategoryTreeNode node : nodeMap.values()) {
            if (node.parentId() == null || node.parentId() == 0) {
                roots.add(node);
            } else {
                CategoryTreeNode parent = nodeMap.get(node.parentId());
                if (parent != null) {
                    parent.children().add(node);
                } else {
                    roots.add(node);
                }
            }
        }
        return roots;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductCategory saveCategory(Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        ProductCategory category = id == null ? new ProductCategory() : categoryMapper.selectById(id);
        if (category == null) {
            throw new IllegalArgumentException("商品分类不存在");
        }
        Long parentId = toLong(body.get("parentId"));
        if (parentId == null) {
            parentId = 0L;
        }
        category.setParentId(parentId);
        category.setCategoryCode(text(body.get("categoryCode"), category.getCategoryCode()));
        category.setCategoryName(text(body.get("categoryName"), category.getCategoryName()));
        // 自动计算层级
        if (parentId == 0) {
            category.setLevel(1);
            category.setCategoryPath(category.getCategoryName());
        } else {
            ProductCategory parent = categoryMapper.selectById(parentId);
            if (parent == null) {
                throw new IllegalArgumentException("父分类不存在");
            }
            category.setLevel(parent.getLevel() == null ? 2 : parent.getLevel() + 1);
            String parentPath = StringUtils.hasText(parent.getCategoryPath()) ? parent.getCategoryPath() : parent.getCategoryName();
            category.setCategoryPath(parentPath + " / " + category.getCategoryName());
        }
        category.setSortOrder(toInt(body.get("sortOrder"), category.getSortOrder() == null ? 0 : category.getSortOrder()));
        category.setStatus(text(body.get("status"), "active"));
        category.setDeleted(false);
        if (category.getId() == null) {
            categoryMapper.insert(category);
        } else {
            categoryMapper.updateById(category);
        }
        return category;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void deleteCategory(Long categoryId) {
        ProductCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            return;
        }
        category.setDeleted(true);
        category.setStatus("deleted");
        categoryMapper.updateById(category);
    }

    public List<ProductUnit> listUnits() {
        return unitMapper.selectList(new LambdaQueryWrapper<ProductUnit>()
                .eq(ProductUnit::getDeleted, false)
                .orderByAsc(ProductUnit::getUnitCode));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductUnit saveUnit(Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        ProductUnit unit = id == null ? new ProductUnit() : unitMapper.selectById(id);
        if (unit == null) {
            throw new IllegalArgumentException("计量单位不存在");
        }
        unit.setUnitCode(text(body.get("unitCode"), unit.getUnitCode()));
        unit.setUnitName(text(body.get("unitName"), unit.getUnitName()));
        unit.setUnitSymbol(text(body.get("unitSymbol"), unit.getUnitSymbol()));
        unit.setPrecisionScale(toInt(body.get("precisionScale"), unit.getPrecisionScale() == null ? 0 : unit.getPrecisionScale()));
        unit.setBaseUnit(text(body.get("baseUnit"), unit.getBaseUnit()));
        unit.setConversionRate(toBigDecimal(Objects.toString(body.getOrDefault("conversionRate", ""), "")));
        unit.setStatus(text(body.get("status"), "active"));
        unit.setDeleted(false);
        if (unit.getId() == null) {
            unitMapper.insert(unit);
        } else {
            unitMapper.updateById(unit);
        }
        return unit;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void deleteUnit(Long unitId) {
        ProductUnit unit = unitMapper.selectById(unitId);
        if (unit == null) {
            return;
        }
        unit.setDeleted(true);
        unit.setStatus("deleted");
        unitMapper.updateById(unit);
    }

    public List<ProductAttributeTemplate> listAttributeTemplates(Map<String, Object> params) {
        LambdaQueryWrapper<ProductAttributeTemplate> wrapper = new LambdaQueryWrapper<ProductAttributeTemplate>()
                .eq(ProductAttributeTemplate::getDeleted, false)
                .orderByAsc(ProductAttributeTemplate::getSortOrder)
                .orderByAsc(ProductAttributeTemplate::getId);
        String productType = text(params.get("productType"), null);
        if (StringUtils.hasText(productType)) {
            wrapper.eq(ProductAttributeTemplate::getProductType, productType);
        }
        return attributeTemplateMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductAttributeTemplate saveAttributeTemplate(Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        ProductAttributeTemplate template = id == null ? new ProductAttributeTemplate() : attributeTemplateMapper.selectById(id);
        if (template == null) {
            throw new IllegalArgumentException("属性模板不存在");
        }
        template.setProductType(text(body.get("productType"), template.getProductType()));
        template.setCategoryId(toLong(body.get("categoryId")));
        template.setAttrCode(text(body.get("attrCode"), template.getAttrCode()));
        template.setAttrName(text(body.get("attrName"), template.getAttrName()));
        template.setAttrType(text(body.get("attrType"), "text"));
        template.setAttrUnit(text(body.get("attrUnit"), template.getAttrUnit()));
        template.setRequired(Boolean.TRUE.equals(body.get("required")));
        template.setOptionJson(text(body.get("optionJson"), template.getOptionJson()));
        template.setSortOrder(toInt(body.get("sortOrder"), template.getSortOrder() == null ? 0 : template.getSortOrder()));
        template.setStatus(text(body.get("status"), "active"));
        template.setDeleted(false);
        if (template.getId() == null) {
            attributeTemplateMapper.insert(template);
        } else {
            attributeTemplateMapper.updateById(template);
        }
        return template;
    }

    public ProductDetailBundle getProductDetailBundle(Long productId) {
        Product product = getProduct(productId);
        List<ProductAttributeValue> attributes = attributeValueMapper.selectList(new LambdaQueryWrapper<ProductAttributeValue>()
                .eq(ProductAttributeValue::getProductId, productId)
                .orderByAsc(ProductAttributeValue::getId));
        List<ProductCustomerPart> customerParts = listCustomerParts(productId);
        List<ProductSupplierPart> supplierParts = listSupplierParts(productId);
        List<ProductAttachment> attachments = listAttachments(productId);
        List<ProductQualityIssue> issues = listQualityIssues(Map.of("productId", productId));
        List<ProductImportAuditLog> auditLogs = auditLogMapper.selectList(new LambdaQueryWrapper<ProductImportAuditLog>()
                .eq(ProductImportAuditLog::getProductId, productId)
                .orderByDesc(ProductImportAuditLog::getCreatedAt)
                .orderByDesc(ProductImportAuditLog::getId));
        ProductImportTask sourceTask = product.getSourceTaskId() == null ? null : taskMapper.selectById(product.getSourceTaskId());
        List<ProductImportAuditLog> sourceTaskAuditLogs = sourceTask == null
                ? List.of()
                : auditLogMapper.selectList(new LambdaQueryWrapper<ProductImportAuditLog>()
                .eq(ProductImportAuditLog::getTaskId, product.getSourceTaskId())
                .orderByDesc(ProductImportAuditLog::getCreatedAt)
                .orderByDesc(ProductImportAuditLog::getId));
        return new ProductDetailBundle(product, attributes, customerParts, supplierParts, attachments, issues, auditLogs,
                sourceTask, sourceTaskAuditLogs);
    }

    public List<ProductCustomerPart> listCustomerParts(Long productId) {
        return customerPartMapper.selectList(new LambdaQueryWrapper<ProductCustomerPart>()
                .eq(ProductCustomerPart::getProductId, productId)
                .eq(ProductCustomerPart::getDeleted, false)
                .orderByAsc(ProductCustomerPart::getCustomerName)
                .orderByAsc(ProductCustomerPart::getId));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductCustomerPart saveCustomerPart(Long productId, Map<String, Object> body) {
        getProduct(productId);
        Long id = toLong(body.get("id"));
        ProductCustomerPart part = id == null ? new ProductCustomerPart() : customerPartMapper.selectById(id);
        if (part == null) {
            throw new IllegalArgumentException("客户料号不存在");
        }
        part.setProductId(productId);
        part.setCustomerCode(text(body.get("customerCode"), part.getCustomerCode()));
        part.setCustomerName(text(body.get("customerName"), part.getCustomerName()));
        part.setCustomerPartNo(text(body.get("customerPartNo"), part.getCustomerPartNo()));
        part.setCustomerPartName(text(body.get("customerPartName"), part.getCustomerPartName()));
        part.setStatus(text(body.get("status"), "active"));
        part.setDeleted(false);
        if (part.getId() == null) {
            customerPartMapper.insert(part);
        } else {
            customerPartMapper.updateById(part);
        }
        writeAudit(null, null, productId, "customer_part_save", null, part);
        return part;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void deleteCustomerPart(Long productId, Long partId) {
        ProductCustomerPart part = customerPartMapper.selectById(partId);
        if (part == null || !Objects.equals(part.getProductId(), productId)) {
            return;
        }
        part.setDeleted(true);
        part.setStatus("deleted");
        customerPartMapper.updateById(part);
    }

    public List<ProductSupplierPart> listSupplierParts(Long productId) {
        return supplierPartMapper.selectList(new LambdaQueryWrapper<ProductSupplierPart>()
                .eq(ProductSupplierPart::getProductId, productId)
                .eq(ProductSupplierPart::getDeleted, false)
                .orderByAsc(ProductSupplierPart::getSupplierName)
                .orderByAsc(ProductSupplierPart::getId));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductSupplierPart saveSupplierPart(Long productId, Map<String, Object> body) {
        getProduct(productId);
        Long id = toLong(body.get("id"));
        ProductSupplierPart part = id == null ? new ProductSupplierPart() : supplierPartMapper.selectById(id);
        if (part == null) {
            throw new IllegalArgumentException("供应商料号不存在");
        }
        part.setProductId(productId);
        part.setSupplierCode(text(body.get("supplierCode"), part.getSupplierCode()));
        part.setSupplierName(text(body.get("supplierName"), part.getSupplierName()));
        part.setSupplierPartNo(text(body.get("supplierPartNo"), part.getSupplierPartNo()));
        part.setSupplierPartName(text(body.get("supplierPartName"), part.getSupplierPartName()));
        part.setStatus(text(body.get("status"), "active"));
        part.setDeleted(false);
        if (part.getId() == null) {
            supplierPartMapper.insert(part);
        } else {
            supplierPartMapper.updateById(part);
        }
        writeAudit(null, null, productId, "supplier_part_save", null, part);
        return part;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void deleteSupplierPart(Long productId, Long partId) {
        ProductSupplierPart part = supplierPartMapper.selectById(partId);
        if (part == null || !Objects.equals(part.getProductId(), productId)) {
            return;
        }
        part.setDeleted(true);
        part.setStatus("deleted");
        supplierPartMapper.updateById(part);
    }

    public List<ProductAttachment> listAttachments(Long productId) {
        return attachmentMapper.selectList(new LambdaQueryWrapper<ProductAttachment>()
                .eq(ProductAttachment::getProductId, productId)
                .eq(ProductAttachment::getDeleted, false)
                .orderByDesc(ProductAttachment::getCreatedAt));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductAttachment saveAttachment(Long productId, Map<String, Object> body) {
        getProduct(productId);
        ProductAttachment attachment = new ProductAttachment();
        attachment.setProductId(productId);
        attachment.setTaskId(toLong(body.get("taskId")));
        attachment.setFileId(toLong(body.get("fileId")));
        attachment.setAttachmentType(text(body.get("attachmentType"), "spec"));
        attachment.setOriginalName(text(body.get("originalName"), "未命名附件"));
        attachment.setStoragePath(text(body.get("storagePath"), ""));
        attachment.setMimeType(text(body.get("mimeType"), null));
        attachment.setFileSize(toLong(body.get("fileSize")));
        attachment.setSource(text(body.get("source"), "manual"));
        attachment.setDeleted(false);
        attachmentMapper.insert(attachment);
        writeAudit(attachment.getTaskId(), null, productId, "attachment_save", null, attachment);
        return attachment;
    }

    public List<ProductQualityIssue> listQualityIssues(Map<String, Object> params) {
        LambdaQueryWrapper<ProductQualityIssue> wrapper = new LambdaQueryWrapper<ProductQualityIssue>()
                .orderByDesc(ProductQualityIssue::getCreatedAt)
                .orderByDesc(ProductQualityIssue::getId);
        Long productId = toLong(params.get("productId"));
        if (productId != null) {
            wrapper.eq(ProductQualityIssue::getProductId, productId);
        }
        Long taskId = toLong(params.get("taskId"));
        if (taskId != null) {
            wrapper.eq(ProductQualityIssue::getTaskId, taskId);
        }
        String status = text(params.get("status"), null);
        if (StringUtils.hasText(status) && !"all".equals(status)) {
            if ("open".equals(status)) {
                wrapper.ne(ProductQualityIssue::getStatus, "resolved");
            } else {
                wrapper.eq(ProductQualityIssue::getStatus, status);
            }
        }
        return qualityIssueMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductQualityIssue saveQualityIssue(Map<String, Object> body) {
        ProductQualityIssue issue = new ProductQualityIssue();
        issue.setProductId(toLong(body.get("productId")));
        issue.setTaskId(toLong(body.get("taskId")));
        issue.setRowId(toLong(body.get("rowId")));
        issue.setIssueType(text(body.get("issueType"), "data_quality"));
        issue.setIssueLevel(text(body.get("issueLevel"), "warning"));
        issue.setFieldName(text(body.get("fieldName"), null));
        issue.setIssueMessage(text(body.get("issueMessage"), "商品资料需要人工确认"));
        issue.setSuggestion(text(body.get("suggestion"), null));
        issue.setStatus(text(body.get("status"), "open"));
        qualityIssueMapper.insert(issue);
        return issue;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductQualityIssue resolveQualityIssue(Long issueId) {
        ProductQualityIssue issue = qualityIssueMapper.selectById(issueId);
        if (issue == null) {
            throw new IllegalArgumentException("质量问题不存在");
        }
        issue.setStatus("resolved");
        qualityIssueMapper.updateById(issue);
        return issue;
    }

    public Product getProduct(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new IllegalArgumentException("商品不存在");
        }
        return product;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Product updateProduct(Long productId, Map<String, Object> body) {
        Product product = getProduct(productId);
        Object before = copy(product);
        patchProduct(product, body);
        productMapper.updateById(product);
        upsertProductVector(product);
        writeAudit(product.getSourceTaskId(), null, product.getId(), "product_update", before, product);
        return getProduct(productId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void deleteProduct(Long productId) {
        Product product = getProduct(productId);
        Object before = copy(product);
        product.setDeleted(true);
        product.setStatus("deleted");
        productMapper.updateById(product);
        deleteProductVector(productId);
        writeAudit(product.getSourceTaskId(), null, product.getId(), "product_delete", before, product);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview createTask(Map<String, Object> body) {
        Long sessionId = toLong(body.get("sessionId"));
        if (sessionId == null) {
            sessionId = createSession(Map.of("title", text(body.get("taskName"), "商品资料导入"))).getId();
        }

        ProductImportTask task = new ProductImportTask();
        task.setSessionId(sessionId);
        task.setTaskNo("PI" + IdWorker.getIdStr());
        task.setTaskName(text(body.get("taskName"), "商品资料导入任务"));
        task.setCurrentStep("upload");
        task.setStatus("draft");
        zeroStats(task);
        taskMapper.insert(task);
        writeAudit(task.getId(), null, null, "create_task", null, task);
        return getTaskOverview(task.getId());
    }

    public ProductImportOverview getTaskOverview(Long taskId) {
        ProductImportTask task = requireTask(taskId);
        List<ErpAiFile> files = fileMapper.selectList(new LambdaQueryWrapper<ErpAiFile>()
                .eq(ErpAiFile::getTaskId, taskId)
                .orderByDesc(ErpAiFile::getCreatedAt));
        List<ProductImportMapping> mappings = mappingMapper.selectList(new LambdaQueryWrapper<ProductImportMapping>()
                .eq(ProductImportMapping::getTaskId, taskId)
                .orderByAsc(ProductImportMapping::getSourceColumnIndex));
        List<ProductImportRow> rows = rowMapper.selectList(new LambdaQueryWrapper<ProductImportRow>()
                .eq(ProductImportRow::getTaskId, taskId)
                .orderByAsc(ProductImportRow::getRowIndex));
        List<ProductImportError> errors = errorMapper.selectList(new LambdaQueryWrapper<ProductImportError>()
                .eq(ProductImportError::getTaskId, taskId)
                .orderByAsc(ProductImportError::getRowId));
        List<ProductDedupCandidate> dedupCandidates = listDedupCandidates(taskId);
        List<ProductDedupDecision> dedupDecisions = listDedupDecisions(taskId);
        List<ProductImportAuditLog> auditLogs = listTaskAuditLogs(taskId);
        return new ProductImportOverview(task, files, mappings, rows, errors, dedupCandidates, dedupDecisions, auditLogs,
                buildDedupSummary(taskId, dedupCandidates));
    }

    public List<ProductImportError> listTaskErrors(Long taskId) {
        requireTask(taskId);
        return errorMapper.selectList(new LambdaQueryWrapper<ProductImportError>()
                .eq(ProductImportError::getTaskId, taskId)
                .orderByAsc(ProductImportError::getResolved)
                .orderByAsc(ProductImportError::getRowId)
                .orderByDesc(ProductImportError::getCreatedAt));
    }

    public List<ProductImportAuditLog> listTaskAuditLogs(Long taskId) {
        requireTask(taskId);
        return auditLogMapper.selectList(new LambdaQueryWrapper<ProductImportAuditLog>()
                .eq(ProductImportAuditLog::getTaskId, taskId)
                .orderByDesc(ProductImportAuditLog::getCreatedAt)
                .orderByDesc(ProductImportAuditLog::getId));
    }

    public List<ProductDedupCandidate> listDedupCandidates(Long taskId) {
        requireTask(taskId);
        return dedupCandidateMapper.selectList(new LambdaQueryWrapper<ProductDedupCandidate>()
                .eq(ProductDedupCandidate::getTaskId, taskId)
                .orderByDesc(ProductDedupCandidate::getTotalScore)
                .orderByAsc(ProductDedupCandidate::getRowId)
                .orderByAsc(ProductDedupCandidate::getId));
    }

    public List<ProductDedupDecision> listDedupDecisions(Long taskId) {
        requireTask(taskId);
        return dedupDecisionMapper.selectList(new LambdaQueryWrapper<ProductDedupDecision>()
                .eq(ProductDedupDecision::getTaskId, taskId)
                .orderByDesc(ProductDedupDecision::getCreatedAt)
                .orderByDesc(ProductDedupDecision::getId));
    }

    private DedupDecisionSummary buildDedupSummary(Long taskId, List<ProductDedupCandidate> candidates) {
        long total = candidates.size();
        long pending = candidates.stream()
                .filter(this::isPendingCandidate)
                .count();
        long highRiskPending = candidates.stream()
                .filter(this::isPendingCandidate)
                .filter(this::isHighRiskCandidate)
                .count();
        Map<Long, ProductDedupDecision> decisions = latestDedupDecisionByRow(taskId);
        long supervisorRequired = decisions.values().stream()
                .filter(this::requiresSupervisorApproval)
                .count();
        long supervisorApproved = decisions.values().stream()
                .filter(this::requiresSupervisorApproval)
                .filter(decision -> Boolean.TRUE.equals(decision.getSupervisorApproved()))
                .count();
        return new DedupDecisionSummary(total, pending, highRiskPending, supervisorRequired, supervisorApproved);
    }

    public List<ProductParseLog> listFileParseLogs(Long fileId) {
        ErpAiFile file = fileMapper.selectById(fileId);
        if (file == null) {
            throw new IllegalArgumentException("文件不存在");
        }
        return parseLogMapper.selectList(new LambdaQueryWrapper<ProductParseLog>()
                .eq(ProductParseLog::getFileId, fileId)
                .orderByDesc(ProductParseLog::getCreatedAt)
                .orderByDesc(ProductParseLog::getId));
    }

    public List<ErpAiFile> listTaskFiles(Long taskId) {
        requireTask(taskId);
        return fileMapper.selectList(new LambdaQueryWrapper<ErpAiFile>()
                .eq(ErpAiFile::getTaskId, taskId)
                .orderByDesc(ErpAiFile::getCreatedAt));
    }

    public List<ProductAiSuggestion> suggestFieldMapping(Long taskId) {
        requireTask(taskId);
        List<ProductImportMapping> unmapped = mappings(taskId).stream()
                .filter(mapping -> !StringUtils.hasText(mapping.getTargetField()))
                .toList();
        if (unmapped.isEmpty()) {
            return List.of(new ProductAiSuggestion(
                    "field_mapping", "映射完成", "success",
                    "所有列已完成映射，无需 AI 建议。", "none", Map.of("taskId", taskId)
            ));
        }
        try {
            return aiSuggestFieldMapping(taskId, unmapped);
        } catch (Exception e) {
            log.warn("AI 字段映射建议失败, taskId={}, fallback to list", taskId, e);
            return unmapped.stream()
                    .map(mapping -> new ProductAiSuggestion(
                            "field_mapping", "字段映射建议", "info",
                            "列「" + mapping.getSourceColumn() + "」暂未映射，可根据样例值人工选择 ERP 字段。",
                            "open_mapping_editor",
                            Map.of("mappingId", mapping.getId(), "sourceColumn", mapping.getSourceColumn(),
                                    "sampleValue", Objects.toString(mapping.getSampleValue(), ""))
                    ))
                    .toList();
        }
    }

    public List<ProductAiSuggestion> suggestRowFix(Long taskId) {
        requireTask(taskId);
        List<ProductImportError> errors = listTaskErrors(taskId);
        if (errors.isEmpty()) {
            return List.of(new ProductAiSuggestion(
                    "row_fix", "校验通过", "success",
                    "当前任务没有阻断错误，可以进入人工确认或写入步骤。", "confirm_import", Map.of("taskId", taskId)
            ));
        }
        try {
            return aiSuggestRowFix(taskId, errors);
        } catch (Exception e) {
            log.warn("AI 错误修复建议失败, taskId={}, fallback to list", taskId, e);
            return errors.stream()
                    .limit(20)
                    .map(error -> new ProductAiSuggestion(
                            "row_fix",
                            error.getFieldName() == null ? "导入错误" : error.getFieldName(),
                            "error".equals(error.getErrorLevel()) ? "danger" : "warning",
                            error.getErrorMessage(),
                            "open_row_editor",
                            Map.of("taskId", taskId,
                                    "rowId", error.getRowId() == null ? 0 : error.getRowId(),
                                    "suggestion", Objects.toString(error.getSuggestion(), ""))
                    ))
                    .toList();
        }
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview dedupCheck(Long taskId) {
        requireTask(taskId);
        List<ProductImportRow> rows = rows(taskId);
        applySemanticDedup(taskId, rows);
        writeAudit(taskId, null, null, "ai_dedup_check", null,
                Map.of("taskId", taskId, "rows", rows.size()));
        return validateTask(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview decideDedupCandidate(Long taskId, Map<String, Object> body) {
        requireTask(taskId);
        Long candidateId = toLong(body.get("candidateId"));
        Long rowId = toLong(body.get("rowId"));
        ProductDedupCandidate candidate = null;
        if (candidateId != null) {
            candidate = dedupCandidateMapper.selectById(candidateId);
            if (candidate == null || !Objects.equals(candidate.getTaskId(), taskId)) {
                throw new IllegalArgumentException("判重候选不存在");
            }
            rowId = candidate.getRowId();
        }
        ProductImportRow row = rowMapper.selectById(rowId);
        if (row == null || !Objects.equals(row.getTaskId(), taskId)) {
            throw new IllegalArgumentException("草稿行不存在");
        }

        String decisionType = text(body.get("decisionType"), "not_duplicate");
        Long targetProductId = toLong(body.get("targetProductId"));
        Long targetRowId = toLong(body.get("targetRowId"));
        if (candidate != null) {
            targetProductId = targetProductId == null ? candidate.getCandidateProductId() : targetProductId;
            targetRowId = targetRowId == null ? candidate.getCandidateRowId() : targetRowId;
        }

        validateDedupDecisionRequest(candidate, decisionType, targetProductId, targetRowId, body);

        ProductDedupDecision decision = new ProductDedupDecision();
        decision.setTaskId(taskId);
        decision.setRowId(rowId);
        decision.setCandidateId(candidateId);
        decision.setDecisionType(decisionType);
        decision.setTargetProductId(targetProductId);
        decision.setTargetRowId(targetRowId);
        decision.setReason(text(body.get("reason"), null));
        decision.setOperatorId(toLong(body.get("operatorId")));
        decision.setOperatorName(text(body.get("operatorName"), "商品主管"));
        decision.setSupervisorApproved(Boolean.TRUE.equals(body.get("supervisorApproved")));
        decision.setSupervisorId(toLong(body.get("supervisorId")));
        decision.setSupervisorName(text(body.get("supervisorName"), null));
        decision.setSupervisorReason(text(body.get("supervisorReason"), null));
        dedupDecisionMapper.insert(decision);

        if (candidate != null) {
            candidate.setDecisionStatus(decisionStatus(decisionType));
            candidate.setDecidedBy(decision.getOperatorId());
            candidate.setDecidedByName(decision.getOperatorName());
            candidate.setDecisionReason(decision.getReason());
            candidate.setDecidedAt(LocalDateTime.now());
            dedupCandidateMapper.updateById(candidate);
        }

        applyDedupDecisionToRow(row, decision);
        rowMapper.updateById(row);
        writeAudit(taskId, rowId, targetProductId, "dedup_decision", candidate,
                Map.of("decision", decision, "row", row), decision.getOperatorId(), decision.getOperatorName());
        return validateTaskInternal(taskId, false);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview retryParseFile(Long fileId) {
        ErpAiFile file = fileMapper.selectById(fileId);
        if (file == null || !StringUtils.hasText(file.getStoragePath())) {
            throw new IllegalArgumentException("文件不存在或缺少存储路径");
        }
        requireTask(file.getTaskId());
        long started = System.currentTimeMillis();
        file.setParseStatus("parsing");
        fileMapper.updateById(file);
        try {
            ParsedTable parsedTable = parseTable(Path.of(file.getStoragePath()), file.getFileType());
            replaceParsedData(file.getTaskId(), parsedTable);
            file.setParseStatus("parsed");
            fileMapper.updateById(file);
            writeParseLog(file, "parsed", null, null, parsedTable.rows().size(), started);
            updateTaskStep(file.getTaskId(), "mapping", "parsing", null);
            writeAudit(file.getTaskId(), null, null, "retry_parse_file", null,
                    Map.of("fileId", fileId, "rows", parsedTable.rows().size()));
            return validateTask(file.getTaskId());
        } catch (RuntimeException e) {
            file.setParseStatus("parse_failed");
            fileMapper.updateById(file);
            writeParseLog(file, "parse_failed", e.getClass().getSimpleName(), e.getMessage(), 0, started);
            throw e;
        }
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview markFileManualReview(Long fileId, Map<String, Object> body) {
        ErpAiFile file = fileMapper.selectById(fileId);
        if (file == null) {
            throw new IllegalArgumentException("文件不存在");
        }
        file.setParseStatus("needs_manual_review");
        fileMapper.updateById(file);
        writeParseLog(file, "needs_manual_review", null, text(body.get("reason"), "人工标记需复核"), 0,
                System.currentTimeMillis());
        writeAudit(file.getTaskId(), null, null, "mark_file_manual_review", null,
                Map.of("fileId", fileId, "reason", text(body.get("reason"), "")));
        return getTaskOverview(file.getTaskId());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Product rebuildProductSemanticVector(Long productId) {
        Product product = getProduct(productId);
        upsertProductVector(product);
        return product;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> rebuildAllProductSemanticVectors() {
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getDeleted, false));
        int rebuilt = 0;
        for (Product product : products) {
            upsertProductVector(product);
            rebuilt++;
        }
        return Map.of("rebuilt", rebuilt);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview applyErrorFix(Long taskId, Long errorId) {
        ProductImportError error = errorMapper.selectById(errorId);
        if (error == null || !Objects.equals(error.getTaskId(), taskId)) {
            throw new IllegalArgumentException("AI 修复建议不存在");
        }
        if (!StringUtils.hasText(error.getFixActionType()) || !StringUtils.hasText(error.getFixActionPayloadJson())) {
            throw new IllegalStateException("该错误还没有可执行的 AI 修复方案，请先生成 AI 修复建议");
        }
        ProductImportRow row = rowMapper.selectById(error.getRowId());
        if (row == null || !Objects.equals(row.getTaskId(), taskId)) {
            throw new IllegalArgumentException("待修复草稿行不存在");
        }
        Object before = copy(row);
        Map<String, Object> payload = fromJson(error.getFixActionPayloadJson());
        applyFixPayload(row, error.getFixActionType(), payload);
        rowMapper.updateById(row);
        error.setResolved(true);
        errorMapper.updateById(error);
        writeAudit(taskId, row.getId(), null, "apply_ai_fix", before,
                Map.of("row", row, "errorId", errorId, "fixActionType", error.getFixActionType()));
        return validateTask(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview aiCleanup(Long taskId) {
        requireTask(taskId);
        for (ProductImportRow row : rows(taskId)) {
            applyRowCleanup(row);
            rowMapper.updateById(row);
        }
        writeAudit(taskId, null, null, "ai_cleanup", null, Map.of("taskId", taskId));
        return validateTask(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview restoreCleanup(Long taskId, Long rowId, String fieldName) {
        ProductImportRow row = rowMapper.selectById(rowId);
        if (row == null || !Objects.equals(row.getTaskId(), taskId)) {
            throw new IllegalArgumentException("草稿行不存在");
        }
        Map<String, Object> normalized = fromJson(row.getAiNormalizedJson());
        if (StringUtils.hasText(fieldName)) {
            restoreOneCleanupField(row, normalized, fieldName);
            normalized.remove(fieldName);
        } else {
            for (String field : new ArrayList<>(normalized.keySet())) {
                restoreOneCleanupField(row, normalized, field);
            }
            normalized.clear();
        }
        row.setAiNormalizedJson(normalized.isEmpty() ? null : toJson(normalized));
        rowMapper.updateById(row);
        writeAudit(taskId, rowId, null, "restore_ai_cleanup", null,
                Map.of("fieldName", Objects.toString(fieldName, "all")));
        return validateTaskInternal(taskId, false);
    }

    public List<SimilarProduct> listSimilarProducts(Long productId) {
        Product product = getProduct(productId);
        ProductImportRow sourceRow = productToRow(product);
        return productMapper.selectList(new LambdaQueryWrapper<Product>()
                        .eq(Product::getDeleted, false)
                        .ne(Product::getId, productId)
                        .last("limit 5000"))
                .stream()
                .map(candidate -> {
                    BigDecimal score = scoreProductSimilarity(sourceRow, candidate);
                    return new SimilarProduct(candidate, score, buildProductDedupReason(sourceRow, candidate, score));
                })
                .filter(item -> item.score().compareTo(BigDecimal.valueOf(60)) >= 0)
                .sorted((a, b) -> b.score().compareTo(a.score()))
                .limit(20)
                .toList();
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductActionResult executeProductMasterAction(Map<String, Object> body) {
        String action = text(body.get("action"), "");
        return switch (action) {
            case "query" -> new ProductActionResult(action, "success", "已查询商品资料",
                    null, listProducts(body));
            case "create" -> {
                Product product = new Product();
                patchProduct(product, body);
                product.setStatus(text(body.get("status"), "active"));
                product.setDeleted(false);
                productMapper.insert(product);
                upsertProductVector(product);
                yield new ProductActionResult(action, "success", "商品已创建", product, null);
            }
            case "update" -> {
                Long productId = toLong(body.get("productId"));
                Product product = getProduct(productId);
                patchProduct(product, body);
                productMapper.updateById(product);
                upsertProductVector(product);
                yield new ProductActionResult(action, "success", "商品已更新", product, null);
            }
            case "change_status" -> {
                Long productId = toLong(body.get("productId"));
                Product product = getProduct(productId);
                product.setStatus(text(body.get("status"), product.getStatus()));
                productMapper.updateById(product);
                yield new ProductActionResult(action, "success", "商品状态已更新", product, null);
            }
            case "delete" -> {
                Long productId = toLong(body.get("productId"));
                Product product = getProduct(productId);
                product.setDeleted(true);
                productMapper.updateById(product);
                deleteProductVector(productId);
                yield new ProductActionResult(action, "success", "商品已逻辑删除", product, null);
            }
            default -> throw new IllegalArgumentException("不支持的商品资料页 Action: " + action);
        };
    }

    public List<ProductAiSuggestion> chatAssist(Map<String, Object> body) {
        String message = text(body.get("message"), "");
        Long taskId = toLong(body.get("taskId"));
        List<ProductAiSuggestion> suggestions = new ArrayList<>();
        if (taskId != null && (message.contains("错误") || message.contains("修正") || message.contains("不能导入"))) {
            suggestions.addAll(suggestRowFix(taskId));
        } else if (taskId != null && (message.contains("映射") || message.contains("字段"))) {
            suggestions.addAll(suggestFieldMapping(taskId));
        } else {
            suggestions.add(new ProductAiSuggestion(
                    "chat",
                    "商品助手可执行的动作",
                    "info",
                    "可以让我检查字段映射、解释错误行、生成修正建议、查看导入审计或跳转商品资料。",
                    "show_capabilities",
                    Map.of("taskId", taskId == null ? 0 : taskId)
            ));
        }
        return suggestions;
    }

    // ---------- AI 增强辅助方法 ----------

    @SuppressWarnings("unchecked")
    private List<ProductAiSuggestion> aiSuggestFieldMapping(Long taskId, List<ProductImportMapping> unmapped) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("请为以下未映射的 Excel 列推荐 ERP 商品资料字段映射。\n");
        prompt.append("可选目标字段: ").append(String.join(", ", AI_EXTRACT_FIELDS)).append("\n\n");
        prompt.append("未映射列:\n");
        for (ProductImportMapping m : unmapped) {
            prompt.append("- mappingId=").append(m.getId())
                    .append(", sourceColumn=").append(m.getSourceColumn())
                    .append(", sampleValue=").append(Objects.toString(m.getSampleValue(), ""))
                    .append("\n");
        }
        prompt.append("\n请返回严格 JSON 数组，每项包含: mappingId, targetField, targetFieldName, confidence(0-100), reason, alternatives(数组)。");

        String aiJson = extractionChatClient.prompt()
                .system("你是 ERP 字段映射专家，只输出严格 JSON 数组。")
                .user(prompt.toString())
                .call()
                .content();

        String json = extractJson(aiJson);
        List<Map<String, Object>> suggestions;
        try {
            suggestions = objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("AI 映射解析失败", e);
        }

        List<ProductAiSuggestion> result = new ArrayList<>();
        for (Map<String, Object> s : suggestions) {
            Long mappingId = toLong(s.get("mappingId"));
            String targetField = (String) s.get("targetField");
            String targetFieldName = (String) s.get("targetFieldName");
            BigDecimal confidence = toBigDecimalObj(s.get("confidence"));
            String reason = (String) s.get("reason");

            if (mappingId != null) {
                ProductImportMapping mapping = mappingMapper.selectById(mappingId);
                if (mapping != null) {
                    mapping.setAiConfidence(confidence);
                    mapping.setAiReason(reason);
                    try {
                        mapping.setAiAlternativesJson(objectMapper.writeValueAsString(s.get("alternatives")));
                    } catch (JsonProcessingException e) {
                        mapping.setAiAlternativesJson("[]");
                    }
                    mapping.setAiGeneratedAt(LocalDateTime.now());
                    mappingMapper.updateById(mapping);
                }
            }

            String severity = confidence != null && confidence.compareTo(BigDecimal.valueOf(85)) >= 0 ? "success"
                    : confidence != null && confidence.compareTo(BigDecimal.valueOf(60)) >= 0 ? "warning" : "info";
            String msg = String.format("列「%s」建议映射到「%s」(置信度 %.1f%%)%s",
                    s.getOrDefault("sourceColumn", ""), targetFieldName, displayConfidence(confidence),
                    StringUtils.hasText(reason) ? "，" + reason : "");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("mappingId", mappingId);
            payload.put("targetField", targetField);
            payload.put("targetFieldName", targetFieldName);
            payload.put("confidence", confidence);
            result.add(new ProductAiSuggestion("field_mapping", targetFieldName != null ? targetFieldName : "映射建议",
                    severity, msg, "apply_mapping",
                    payload));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<ProductAiSuggestion> aiSuggestRowFix(Long taskId, List<ProductImportError> errors) {
        List<ProductImportRow> rows = rows(taskId);
        Map<Long, ProductImportRow> rowMap = rows.stream().collect(Collectors.toMap(ProductImportRow::getId, r -> r));

        StringBuilder prompt = new StringBuilder();
        prompt.append("请为以下导入错误推荐修复方案。\n\n");
        prompt.append("错误列表:\n");
        for (ProductImportError err : errors) {
            ProductImportRow row = rowMap.get(err.getRowId());
            prompt.append("- errorId=").append(err.getId())
                    .append(", rowId=").append(err.getRowId())
                    .append(", rowIndex=").append(row != null ? row.getRowIndex() : "?")
                    .append(", fieldName=").append(Objects.toString(err.getFieldName(), ""))
                    .append(", errorType=").append(Objects.toString(err.getErrorType(), ""))
                    .append(", errorMessage=").append(err.getErrorMessage())
                    .append(", currentValue=").append(row != null ? getFieldValue(row, err.getFieldName()) : "")
                    .append("\n");
        }
        prompt.append("\n请返回严格 JSON 数组，每项包含: errorId, rowId, fixActionType(set_value/delete_char/fill_default/trim/normalize_case), fixActionPayload({field,newValue}), confidence(0-100), explanation, autoFixable(boolean)。");

        String aiJson = extractionChatClient.prompt()
                .system("你是 ERP 数据清洗专家，只输出严格 JSON 数组。")
                .user(prompt.toString())
                .call()
                .content();

        String json = extractJson(aiJson);
        List<Map<String, Object>> suggestions;
        try {
            suggestions = objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("AI 修复建议解析失败", e);
        }

        List<ProductAiSuggestion> result = new ArrayList<>();
        for (Map<String, Object> s : suggestions) {
            Long errorId = toLong(s.get("errorId"));
            Long rowId = toLong(s.get("rowId"));
            String fixActionType = (String) s.get("fixActionType");
            Map<String, Object> fixPayload = (Map<String, Object>) s.getOrDefault("fixActionPayload", Map.of());
            BigDecimal confidence = toBigDecimalObj(s.get("confidence"));
            String explanation = (String) s.get("explanation");
            Boolean autoFixable = Boolean.TRUE.equals(s.get("autoFixable"));

            if (errorId != null) {
                ProductImportError error = errorMapper.selectById(errorId);
                if (error != null) {
                    error.setFixActionType(fixActionType);
                    try {
                        error.setFixActionPayloadJson(objectMapper.writeValueAsString(fixPayload));
                    } catch (JsonProcessingException e) {
                        error.setFixActionPayloadJson("{}");
                    }
                    error.setFixExplanation(explanation);
                    error.setAutoFixable(autoFixable);
                    errorMapper.updateById(error);
                }
            }

            String severity = confidence != null && confidence.compareTo(BigDecimal.valueOf(85)) >= 0 ? "success"
                    : confidence != null && confidence.compareTo(BigDecimal.valueOf(60)) >= 0 ? "warning" : "info";
            ProductImportRow row = rowMap.get(rowId);
            String msg = String.format("第 %s 行 %s：%s (置信度 %.1f%%)",
                    row != null ? row.getRowIndex() : "?",
                    Objects.toString(s.getOrDefault("fieldName", ""), ""), explanation, displayConfidence(confidence));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("errorId", errorId);
            payload.put("rowId", rowId);
            payload.put("fixActionType", fixActionType);
            payload.put("fixPayload", fixPayload);
            payload.put("confidence", confidence);
            payload.put("autoFixable", autoFixable);
            result.add(new ProductAiSuggestion("row_fix", fixActionType != null ? fixActionType : "修复建议",
                    severity, msg, "apply_fix", payload));
        }
        return result;
    }

    private String getFieldValue(ProductImportRow row, String fieldName) {
        if (row == null || fieldName == null) {
            return "";
        }
        return switch (fieldName) {
            case "productCode" -> Objects.toString(row.getProductCode(), "");
            case "productName" -> Objects.toString(row.getProductName(), "");
            case "productType" -> Objects.toString(row.getProductType(), "");
            case "categoryName" -> Objects.toString(row.getCategoryName(), "");
            case "specModel" -> Objects.toString(row.getSpecModel(), "");
            case "unit" -> Objects.toString(row.getUnit(), "");
            case "material" -> Objects.toString(row.getMaterial(), "");
            case "color" -> Objects.toString(row.getColor(), "");
            case "brand" -> Objects.toString(row.getBrand(), "");
            case "drawingNo" -> Objects.toString(row.getDrawingNo(), "");
            case "version" -> Objects.toString(row.getVersion(), "");
            case "customerPartNo" -> Objects.toString(row.getCustomerPartNo(), "");
            case "supplierPartNo" -> Objects.toString(row.getSupplierPartNo(), "");
            case "barcode" -> Objects.toString(row.getBarcode(), "");
            case "currency" -> Objects.toString(row.getCurrency(), "");
            default -> "";
        };
    }

    private String extractJson(String raw) {
        if (raw == null) {
            return "{}";
        }
        String trimmed = raw.trim();
        int start = trimmed.indexOf('[');
        int end = trimmed.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        start = trimmed.indexOf('{');
        end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private static BigDecimal toBigDecimalObj(Object value) {
        if (value instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static double displayConfidence(BigDecimal confidence) {
        return confidence == null ? 0 : confidence.doubleValue();
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview uploadAndParse(Long taskId, MultipartFile file) {
        ProductImportTask task = requireTask(taskId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        if (!FileConstant.isFileSizeAllowed(file.getSize())) {
            throw new IllegalArgumentException("文件大小必须在 10MB 以内");
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String ext = extension(originalName);
        String fileType = resolveFileType(ext);
        Path savedPath = saveFile(taskId, originalName, file);

        ErpAiFile aiFile = new ErpAiFile();
        aiFile.setSessionId(task.getSessionId());
        aiFile.setTaskId(taskId);
        aiFile.setOriginalName(originalName);
        aiFile.setStoragePath(savedPath.toString());
        aiFile.setFileType(fileType);
        aiFile.setFileSize(file.getSize());
        aiFile.setMimeType(file.getContentType());
        aiFile.setUploadStatus("uploaded");
        aiFile.setParseStatus("pending");
        fileMapper.insert(aiFile);

        long started = System.currentTimeMillis();
        aiFile.setParseStatus("parsing");
        fileMapper.updateById(aiFile);
        try {
            ParsedTable parsedTable = parseTable(savedPath, fileType);
            replaceParsedData(taskId, parsedTable);
            aiFile.setParseStatus("parsed");
            fileMapper.updateById(aiFile);
            writeParseLog(aiFile, "parsed", null, null, parsedTable.rows().size(), started);
            updateTaskStep(taskId, "mapping", "parsing", null);
            validateTask(taskId);
            writeAudit(taskId, null, null, "parse_file", null, Map.of("file", originalName, "rows", parsedTable.rows().size()));
            return getTaskOverview(taskId);
        } catch (RuntimeException e) {
            aiFile.setParseStatus("parse_failed");
            fileMapper.updateById(aiFile);
            writeParseLog(aiFile, "parse_failed", e.getClass().getSimpleName(), e.getMessage(), 0, started);
            updateTaskStep(taskId, "upload", "parse_failed", e.getMessage());
            throw e;
        }
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview updateMapping(Long taskId, Long mappingId, Map<String, Object> body) {
        ProductImportMapping mapping = mappingMapper.selectById(mappingId);
        if (mapping == null || !Objects.equals(mapping.getTaskId(), taskId)) {
            throw new IllegalArgumentException("字段映射不存在");
        }
        Object before = copy(mapping);
        if (body.containsKey("targetField")) {
            mapping.setTargetField(text(body.get("targetField"), null));
            FieldTarget target = FIELD_TARGETS.get(mapping.getTargetField());
            mapping.setTargetFieldName(target == null ? text(body.get("targetFieldName"), mapping.getTargetField()) : target.name());
        }
        if (body.containsKey("mappingStatus")) {
            mapping.setMappingStatus(text(body.get("mappingStatus"), "manual"));
        } else {
            mapping.setMappingStatus("manual");
        }
        if (body.containsKey("transformRule")) {
            mapping.setTransformRule(text(body.get("transformRule"), null));
        }
        mappingMapper.updateById(mapping);
        remapRows(taskId);
        validateTask(taskId);
        writeAudit(taskId, null, null, "update_mapping", before, mapping);
        return getTaskOverview(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview updateRow(Long taskId, Long rowId, Map<String, Object> body) {
        ProductImportRow row = rowMapper.selectById(rowId);
        if (row == null || !Objects.equals(row.getTaskId(), taskId)) {
            throw new IllegalArgumentException("草稿行不存在");
        }
        Object before = copy(row);
        applyRowPatch(row, body);
        rowMapper.updateById(row);
        validateTask(taskId);
        writeAudit(taskId, rowId, null, "update_row", before, row);
        return getTaskOverview(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview validateTask(Long taskId) {
        return validateTaskInternal(taskId, true);
    }

    private ProductImportOverview validateTaskInternal(Long taskId, boolean applyAiCleanup) {
        requireTask(taskId);
        errorMapper.delete(new LambdaQueryWrapper<ProductImportError>().eq(ProductImportError::getTaskId, taskId));
        List<ProductImportRow> rows = rows(taskId);
        if (applyAiCleanup) {
            for (ProductImportRow row : rows) {
                applyRowCleanup(row);
            }
        }
        applySemanticDedup(taskId, rows);
        Map<Long, ProductDedupDecision> dedupDecisions = latestDedupDecisionByRow(taskId);
        Set<String> seenCodes = new HashSet<>();
        int valid = 0;
        int warning = 0;
        int error = 0;
        int create = 0;
        int update = 0;
        int skip = 0;

        for (ProductImportRow row : rows) {
            List<String> summaries = new ArrayList<>();
            boolean hasError = false;
            boolean hasWarning = false;
            ProductDedupDecision dedupDecision = dedupDecisions.get(row.getId());

            if (dedupDecision != null) {
                applyDedupDecisionToRow(row, dedupDecision);
            }
            if ("skip".equals(row.getImportAction())) {
                row.setRowStatus("skipped");
                row.setErrorSummary("人工判重决策：跳过该行");
                rowMapper.updateById(row);
                skip++;
                continue;
            }

            if (!StringUtils.hasText(row.getProductCode())) {
                addError(taskId, row.getId(), "productCode", "required", "error", "商品编码不能为空", "请补充商品编码或让 AI 生成编码");
                summaries.add("缺商品编码");
                hasError = true;
            } else if (!seenCodes.add(row.getProductCode())) {
                addError(taskId, row.getId(), "productCode", "duplicate_in_file", "error", "导入文件内商品编码重复", "请合并或修改编码");
                summaries.add("文件内编码重复");
                hasError = true;
            }

            if (!StringUtils.hasText(row.getProductName())) {
                addError(taskId, row.getId(), "productName", "required", "error", "商品名称不能为空", "请补充商品名称");
                summaries.add("缺商品名称");
                hasError = true;
            }
            if (!StringUtils.hasText(row.getUnit())) {
                addError(taskId, row.getId(), "unit", "required", "warning", "单位为空", "建议补充 PCS/KG/SET 等标准单位");
                summaries.add("缺单位");
                hasWarning = true;
            }

            Product matched = findProductByCode(row.getProductCode());
            if (row.getMatchedProductId() == null) {
                row.setMatchedProductId(matched == null ? null : matched.getId());
            }
            if (!"update".equals(row.getImportAction())) {
                row.setImportAction(matched == null ? "create" : "update");
            }
            if ("suspect".equals(row.getAiDedupStatus())) {
                BigDecimal dedupScore = row.getAiDedupScore() == null ? BigDecimal.ZERO : row.getAiDedupScore();
                boolean blocker = dedupScore.compareTo(BigDecimal.valueOf(85)) >= 0 && hasPendingHighRiskCandidate(taskId, row.getId());
                addError(taskId, row.getId(), "aiDedupStatus",
                        blocker ? "high_semantic_duplicate" : "semantic_duplicate",
                        blocker ? "error" : "warning",
                        blocker ? "高风险重复商品未处理" : "AI 语义判重发现疑似重复商品",
                        StringUtils.hasText(row.getAiDedupReason()) ? row.getAiDedupReason() : "请先在判重候选中选择新建、更新、合并、跳过或非重复");
                summaries.add(blocker ? "高风险重复未处理" : "疑似重复");
                if (blocker) {
                    hasError = true;
                } else {
                    hasWarning = true;
                }
            }

            if (hasError) {
                row.setRowStatus("error");
                error++;
                skip++;
            } else if (hasWarning) {
                row.setRowStatus("warning");
                warning++;
                if (matched == null) {
                    create++;
                } else {
                    update++;
                }
            } else {
                row.setRowStatus("valid");
                valid++;
                if (matched == null) {
                    create++;
                } else {
                    update++;
                }
            }
            row.setErrorSummary(String.join("；", summaries));
            rowMapper.updateById(row);
        }

        ProductImportTask task = requireTask(taskId);
        task.setCurrentStep(error > 0 ? "validate" : "confirm");
        task.setStatus(error > 0 ? "validating" : "validated");
        task.setTotalRows(rows.size());
        task.setValidRows(valid);
        task.setWarningRows(warning);
        task.setErrorRows(error);
        task.setNewCount(create);
        task.setUpdateCount(update);
        task.setSkipCount(skip);
        task.setErrorMessage(error > 0 ? "存在 " + error + " 行错误，需修正后再导入" : null);
        taskMapper.updateById(task);
        enrichErrorFixActions(taskId);
        return getTaskOverview(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview confirmTask(Long taskId) {
        ProductImportTask task = requireTask(taskId);
        assertDedupGateClear(taskId);
        if (task.getErrorRows() != null && task.getErrorRows() > 0) {
            throw new IllegalStateException("存在错误行，不能确认导入");
        }
        task.setStatus("confirmed");
        task.setCurrentStep("import");
        task.setConfirmedAt(LocalDateTime.now());
        taskMapper.updateById(task);
        writeAudit(taskId, null, null, "confirm", null, task);
        return getTaskOverview(taskId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview importTask(Long taskId) {
        ProductImportTask task = requireTask(taskId);
        if (!"confirmed".equals(task.getStatus()) && !"validated".equals(task.getStatus())) {
            throw new IllegalStateException("请先完成校验和人工确认");
        }

        assertDedupGateClear(taskId);

        int imported = 0;
        int failed = 0;
        for (ProductImportRow row : rows(taskId)) {
            if ("error".equals(row.getRowStatus())) {
                failed++;
                continue;
            }
            if ("skip".equals(row.getImportAction()) || "skipped".equals(row.getRowStatus())) {
                row.setRowStatus("skipped");
                rowMapper.updateById(row);
                continue;
            }
            Product before = null;
            if ("update".equals(row.getImportAction()) && row.getMatchedProductId() != null) {
                before = productMapper.selectById(row.getMatchedProductId());
                if (before != null && Boolean.TRUE.equals(before.getDeleted())) {
                    before = null;
                }
            }
            if (before == null) {
                before = findProductByCode(row.getProductCode());
            }
            Product product = before == null ? new Product() : before;
            fillProduct(product, row, taskId);
            if (before == null) {
                productMapper.insert(product);
            } else {
                productMapper.updateById(product);
            }
            upsertProductVector(product);
            row.setImportedProductId(product.getId());
            row.setRowStatus("imported");
            rowMapper.updateById(row);
            writeAudit(taskId, row.getId(), product.getId(), before == null ? "import_create" : "import_update", before, product);
            imported++;
        }

        task.setStatus("imported");
        task.setCurrentStep("import");
        task.setImportedCount(imported);
        task.setFailedCount(failed);
        task.setImportedAt(LocalDateTime.now());
        taskMapper.updateById(task);
        writeAudit(taskId, null, null, "import_task", null,
                Map.of("importedCount", imported, "failedCount", failed, "sourceTaskId", taskId));
        return getTaskOverview(taskId);
    }

    private void replaceParsedData(Long taskId, ParsedTable table) {
        mappingMapper.delete(new LambdaQueryWrapper<ProductImportMapping>().eq(ProductImportMapping::getTaskId, taskId));
        rowMapper.delete(new LambdaQueryWrapper<ProductImportRow>().eq(ProductImportRow::getTaskId, taskId));
        errorMapper.delete(new LambdaQueryWrapper<ProductImportError>().eq(ProductImportError::getTaskId, taskId));
        dedupCandidateMapper.delete(new LambdaQueryWrapper<ProductDedupCandidate>().eq(ProductDedupCandidate::getTaskId, taskId));
        dedupDecisionMapper.delete(new LambdaQueryWrapper<ProductDedupDecision>().eq(ProductDedupDecision::getTaskId, taskId));

        List<ProductImportMapping> mappings = new ArrayList<>();
        for (int i = 0; i < table.headers().size(); i++) {
            String header = table.headers().get(i);
            FieldTarget target = inferTarget(header);
            ProductImportMapping mapping = new ProductImportMapping();
            mapping.setTaskId(taskId);
            mapping.setSourceSheet(table.sheetName());
            mapping.setSourceColumn(header);
            mapping.setSourceColumnIndex(i);
            mapping.setTargetField(target == null ? null : target.field());
            mapping.setTargetFieldName(target == null ? null : target.name());
            mapping.setConfidence(target == null ? BigDecimal.valueOf(35) : BigDecimal.valueOf(92));
            mapping.setMappingStatus(target == null ? "ignored" : "auto");
            mapping.setSampleValue(sampleValue(table.rows(), i));
            mappingMapper.insert(mapping);
            mappings.add(mapping);
        }

        int rowIndex = 2;
        for (List<String> sourceRow : table.rows()) {
            ProductImportRow importRow = new ProductImportRow();
            importRow.setTaskId(taskId);
            importRow.setRowIndex(rowIndex++);
            importRow.setImportAction("create");
            importRow.setRowStatus("valid");
            importRow.setCurrency("CNY");
            importRow.setSourceRawJson(toJson(rowToMap(table.headers(), sourceRow)));
            applyMappedValues(importRow, mappings, sourceRow);
            importRow.setNormalizedJson(toJson(importRow));
            rowMapper.insert(importRow);
        }
    }

    private void remapRows(Long taskId) {
        List<ProductImportMapping> mappings = mappings(taskId);
        for (ProductImportRow row : rows(taskId)) {
            Map<String, Object> raw = fromJson(row.getSourceRawJson());
            List<String> values = mappings.stream()
                    .map(mapping -> Objects.toString(raw.get(mapping.getSourceColumn()), ""))
                    .toList();
            clearMappedFields(row);
            applyMappedValues(row, mappings, values);
            row.setNormalizedJson(toJson(row));
            rowMapper.updateById(row);
        }
    }

    private void applyMappedValues(ProductImportRow row, List<ProductImportMapping> mappings, List<String> values) {
        for (ProductImportMapping mapping : mappings) {
            String target = mapping.getTargetField();
            if (!StringUtils.hasText(target) || mapping.getSourceColumnIndex() >= values.size()) {
                continue;
            }
            String value = values.get(mapping.getSourceColumnIndex()).trim();
            if (!StringUtils.hasText(value)) {
                continue;
            }
            setRowField(row, target, value);
        }
    }

    private ParsedTable parseTable(Path savedPath, String fileType) {
        try {
            if ("csv".equals(fileType)) {
                return parseCsv(savedPath);
            }
            if ("excel".equals(fileType)) {
                return parseWorkbook(savedPath);
            }
            String extractedText = switch (fileType) {
                case "pdf" -> extractPdfText(savedPath);
                case "ppt" -> extractPptText(savedPath);
                case "image" -> extractImageText(savedPath);
                default -> throw new IllegalArgumentException("不支持的商品资料文件类型：" + fileType);
            };
            return parseAiExtractedProducts(extractedText, fileType);
        } catch (IOException e) {
            throw new IllegalStateException("解析商品文件失败", e);
        }
    }

    private String extractPdfText(Path savedPath) {
        PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(savedPath));
        String text = reader.get().stream()
                .map(Document::getText)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining("\n\n"));
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("PDF 未识别到可抽取文本，请使用带文字层 PDF 或图片 OCR");
        }
        return text;
    }

    private String extractPptText(Path savedPath) throws IOException {
        if ("ppt".equals(extension(savedPath.getFileName().toString()))) {
            return extractBinaryPptText(savedPath);
        }
        List<String> parts = new ArrayList<>();
        try (XMLSlideShow slideShow = new XMLSlideShow(Files.newInputStream(savedPath))) {
            int slideNo = 1;
            for (XSLFSlide slide : slideShow.getSlides()) {
                parts.add("第 " + slideNo++ + " 页");
                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape textShape && StringUtils.hasText(textShape.getText())) {
                        parts.add(textShape.getText());
                    }
                }
            }
        }
        String text = String.join("\n", parts);
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("PPT 未识别到可抽取文本");
        }
        return text;
    }

    private String extractBinaryPptText(Path savedPath) throws IOException {
        List<String> parts = new ArrayList<>();
        try (HSLFSlideShow slideShow = new HSLFSlideShow(Files.newInputStream(savedPath))) {
            int slideNo = 1;
            for (HSLFSlide slide : slideShow.getSlides()) {
                parts.add("第 " + slideNo++ + " 页");
                for (HSLFShape shape : slide.getShapes()) {
                    if (shape instanceof HSLFTextShape textShape && StringUtils.hasText(textShape.getText())) {
                        parts.add(textShape.getText());
                    }
                }
            }
        }
        String text = String.join("\n", parts);
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("PPT 未识别到可抽取文本");
        }
        return text;
    }

    private String extractImageText(Path savedPath) {
        if (!StringUtils.hasText(dashScopeApiKey)) {
            throw new IllegalStateException("图片 OCR 需要配置 knowflow.ai.api-key");
        }
        try {
            MultiModalConversationMessage message = MultiModalConversationMessage.builder()
                    .role("user")
                    .content(List.of(
                            new MultiModalMessageItemImage(savedPath.toUri().toString()),
                            new MultiModalMessageItemText("请对图片做 OCR，保留表格结构、商品编码、名称、规格、单位、材质、颜色、价格、客户料号、供应商料号等信息。只返回识别到的文字。")
                    ))
                    .build();
            MultiModalConversationParam param = MultiModalConversationParam.builder()
                    .apiKey(dashScopeApiKey)
                    .model("qwen-vl-ocr")
                    .message(message)
                    .build();
            MultiModalConversationResult result = new MultiModalConversation().call(param);
            String text = extractMultiModalText(result);
            if (!StringUtils.hasText(text)) {
                throw new IllegalArgumentException("图片 OCR 未返回文本");
            }
            return text;
        } catch (Exception e) {
            throw new IllegalStateException("图片 OCR 识别失败：" + e.getMessage(), e);
        }
    }

    private String extractMultiModalText(MultiModalConversationResult result) {
        if (result == null || result.getOutput() == null || result.getOutput().getChoices() == null || result.getOutput().getChoices().isEmpty()) {
            return "";
        }
        MultiModalMessage message = result.getOutput().getChoices().get(0).getMessage();
        if (message == null || message.getContent() == null) {
            return "";
        }
        return message.getContent().stream()
                .map(item -> Objects.toString(item.getOrDefault("text", item.getOrDefault("content", "")), ""))
                .filter(StringUtils::hasText)
                .collect(Collectors.joining("\n"));
    }

    private ParsedTable parseAiExtractedProducts(String extractedText, String sourceType) {
        String prompt = """
                请从下面的%s商品资料文本中抽取商品资料。
                只输出严格 JSON，不要 Markdown，不要解释。JSON 格式：
                {"rows":[{"productCode":"","productName":"","productType":"","categoryName":"","specModel":"","unit":"","material":"","color":"","brand":"","drawingNo":"","version":"","customerPartNo":"","supplierPartNo":"","barcode":"","purchasePrice":"","costPrice":"","salePrice":"","currency":"CNY","taxRate":"","minOrderQty":"","safetyStock":"","leadTimeDays":""}]}
                规则：
                1. 没有的字段输出空字符串。
                2. 一行代表一个商品或物料。
                3. 商品编码、商品名称、规格型号、单位优先从表格和标题附近抽取。
                4. 不要编造不存在的数据。
                
                商品资料文本：
                %s
                """.formatted(sourceType, limitText(extractedText, 18000));
        try {
            String content = extractionChatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
            return aiRowsToParsedTable(parseAiRows(content));
        } catch (Exception e) {
            ParsedTable fallback = parseLooseTextTable(extractedText);
            if (!fallback.rows().isEmpty()) {
                return fallback;
            }
            throw new IllegalStateException("LLM 商品资料抽取失败：" + e.getMessage(), e);
        }
    }

    private List<Map<String, Object>> parseAiRows(String content) throws JsonProcessingException {
        String json = extractJsonObject(content);
        Map<String, Object> payload = objectMapper.readValue(json, new TypeReference<>() {
        });
        Object rows = payload.get("rows");
        if (rows == null) {
            return List.of();
        }
        return objectMapper.convertValue(rows, new TypeReference<>() {
        });
    }

    private ParsedTable aiRowsToParsedTable(List<Map<String, Object>> rows) {
        List<List<String>> values = rows.stream()
                .map(row -> AI_EXTRACT_FIELDS.stream()
                        .map(field -> Objects.toString(row.get(field), ""))
                        .toList())
                .filter(row -> row.stream().anyMatch(StringUtils::hasText))
                .toList();
        if (values.isEmpty()) {
            throw new IllegalArgumentException("AI 未抽取到商品行");
        }
        return new ParsedTable("AI抽取", AI_EXTRACT_FIELDS, values);
    }

    private ParsedTable parseLooseTextTable(String text) {
        List<String> lines = text.lines()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
        if (lines.size() < 2) {
            return new ParsedTable("文本兜底", List.of(), List.of());
        }
        List<String> headers = splitLooseLine(lines.get(0));
        List<List<String>> rows = lines.stream()
                .skip(1)
                .map(this::splitLooseLine)
                .filter(row -> row.size() > 1)
                .map(row -> pad(row, headers.size()))
                .toList();
        return new ParsedTable("文本兜底", headers, rows);
    }

    private ParsedTable parseWorkbook(Path savedPath) throws IOException {
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(savedPath.toFile())) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new IllegalArgumentException("Excel 缺少表头");
            }
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                headers.add(defaultHeader(formatter.formatCellValue(headerRow.getCell(i)), i));
            }
            List<List<String>> rows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                List<String> values = new ArrayList<>();
                boolean hasText = false;
                for (int j = 0; j < headers.size(); j++) {
                    Cell cell = row.getCell(j);
                    String value = formatter.formatCellValue(cell).trim();
                    values.add(value);
                    hasText = hasText || StringUtils.hasText(value);
                }
                if (hasText) {
                    rows.add(values);
                }
            }
            return new ParsedTable(sheet.getSheetName(), headers, rows);
        }
    }

    private ParsedTable parseCsv(Path savedPath) throws IOException {
        Charset charset = detectCsvCharset(savedPath);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(savedPath), charset))) {
            String headerLine = reader.readLine();
            if (!StringUtils.hasText(headerLine)) {
                throw new IllegalArgumentException("CSV 缺少表头");
            }
            List<String> headers = splitCsv(headerLine).stream().map(String::trim).toList();
            List<List<String>> rows = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> values = splitCsv(line);
                if (values.stream().anyMatch(StringUtils::hasText)) {
                    rows.add(pad(values, headers.size()));
                }
            }
            return new ParsedTable("CSV", headers, rows);
        }
    }

    /**
     * 自动检测 CSV 文件编码：优先 UTF-8（含 BOM），出现乱码则回退 GBK。
     */
    private Charset detectCsvCharset(Path savedPath) throws IOException {
        byte[] bytes = Files.readAllBytes(savedPath);

        // 检测 UTF-8 BOM
        if (bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF) {
            return StandardCharsets.UTF_8;
        }

        // 尝试 UTF-8 解码，若出现替换字符则不是 UTF-8
        String utf8 = new String(bytes, StandardCharsets.UTF_8);
        if (!utf8.contains("�")) {
            return StandardCharsets.UTF_8;
        }

        // 回退到 GBK/GB18030
        try {
            String gbk = new String(bytes, Charset.forName("GB18030"));
            if (!gbk.contains("�")) {
                return Charset.forName("GB18030");
            }
        } catch (Exception ignored) {
        }

        return StandardCharsets.UTF_8;
    }

    private Path saveFile(Long taskId, String originalName, MultipartFile file) {
        try {
            Path uploadDir = Path.of(FileConstant.FILE_SAVE_DIR, "erp-product", String.valueOf(taskId));
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(System.currentTimeMillis() + "-" + originalName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("保存商品资料文件失败", e);
        }
    }

    private ProductImportTask requireTask(Long taskId) {
        ProductImportTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("商品导入任务不存在");
        }
        return task;
    }

    private void updateTaskStep(Long taskId, String currentStep, String status, String errorMessage) {
        taskMapper.update(null, new LambdaUpdateWrapper<ProductImportTask>()
                .eq(ProductImportTask::getId, taskId)
                .set(ProductImportTask::getCurrentStep, currentStep)
                .set(ProductImportTask::getStatus, status)
                .set(ProductImportTask::getErrorMessage, errorMessage));
    }

    private List<ProductImportRow> rows(Long taskId) {
        return rowMapper.selectList(new LambdaQueryWrapper<ProductImportRow>()
                .eq(ProductImportRow::getTaskId, taskId)
                .orderByAsc(ProductImportRow::getRowIndex));
    }

    private List<ProductImportMapping> mappings(Long taskId) {
        return mappingMapper.selectList(new LambdaQueryWrapper<ProductImportMapping>()
                .eq(ProductImportMapping::getTaskId, taskId)
                .orderByAsc(ProductImportMapping::getSourceColumnIndex));
    }

    private Product findProductByCode(String productCode) {
        if (!StringUtils.hasText(productCode)) {
            return null;
        }
        return productMapper.selectOne(new LambdaQueryWrapper<Product>()
                .eq(Product::getProductCode, productCode)
                .eq(Product::getDeleted, false)
                .last("limit 1"));
    }

    private void addError(Long taskId, Long rowId, String fieldName, String type, String level, String message, String suggestion) {
        ProductImportError error = new ProductImportError();
        error.setTaskId(taskId);
        error.setRowId(rowId);
        error.setFieldName(fieldName);
        error.setErrorType(type);
        error.setErrorLevel(level);
        error.setErrorMessage(message);
        error.setSuggestion(suggestion);
        error.setResolved(false);
        errorMapper.insert(error);
    }

    private void enrichErrorFixActions(Long taskId) {
        List<ProductImportError> errors = errorMapper.selectList(new LambdaQueryWrapper<ProductImportError>()
                .eq(ProductImportError::getTaskId, taskId)
                .eq(ProductImportError::getResolved, false));
        Map<Long, ProductImportRow> rowMap = rows(taskId).stream()
                .collect(Collectors.toMap(ProductImportRow::getId, row -> row));
        for (ProductImportError error : errors) {
            if (StringUtils.hasText(error.getFixActionType())) {
                continue;
            }
            ProductImportRow row = rowMap.get(error.getRowId());
            Map<String, Object> payload = new LinkedHashMap<>();
            String fixType = null;
            String explanation = null;
            boolean autoFixable = false;

            if ("unit".equals(error.getFieldName()) && row != null) {
                fixType = "fill_default";
                payload.put("field", "unit");
                payload.put("defaultValue", "PCS");
                explanation = "单位为空，按制造业常用默认单位 PCS 补齐；执行前仍建议人工确认。";
                autoFixable = true;
            } else if ("productCode".equals(error.getFieldName()) && row != null
                    && "required".equals(error.getErrorType())) {
                fixType = "set_value";
                payload.put("field", "productCode");
                payload.put("newValue", generateDraftProductCode(taskId, row));
                explanation = "商品编码为空，可按任务号和源文件行号生成临时编码，后续可人工改成正式编码。";
            } else if ("productCode".equals(error.getFieldName()) && row != null
                    && "duplicate_in_file".equals(error.getErrorType())) {
                fixType = "set_value";
                payload.put("field", "productCode");
                payload.put("newValue", Objects.toString(row.getProductCode(), "SKU") + "-" + row.getRowIndex());
                explanation = "导入文件内编码重复，可在原编码后追加行号形成临时唯一编码。";
            } else if ("aiDedupStatus".equals(error.getFieldName())) {
                fixType = "set_value";
                payload.put("field", "importAction");
                payload.put("newValue", "update");
                explanation = "疑似重复商品默认建议人工确认后按更新处理；也可以保持新建。";
            }

            if (fixType != null) {
                error.setFixActionType(fixType);
                error.setFixActionPayloadJson(toJson(payload));
                error.setFixExplanation(explanation);
                error.setAutoFixable(autoFixable);
                errorMapper.updateById(error);
            }
        }
    }

    private void applyRowCleanup(ProductImportRow row) {
        Map<String, Object> changes = new LinkedHashMap<>();
        cleanupField(row, changes, "unit", row.getUnit(), normalizeUnitValue(row.getUnit()));
        cleanupField(row, changes, "currency", row.getCurrency(), normalizeCurrency(row.getCurrency()));
        cleanupField(row, changes, "specModel", row.getSpecModel(), normalizeSpecModel(row.getSpecModel()));
        cleanupField(row, changes, "productType", row.getProductType(), normalizeProductType(row.getProductType(), row.getProductName()));
        cleanupField(row, changes, "categoryName", row.getCategoryName(), normalizeCategoryName(row.getCategoryName(), row.getProductType(), row.getProductName()));
        if (!changes.isEmpty()) {
            row.setAiNormalizedJson(toJson(changes));
        }
    }

    private void cleanupField(ProductImportRow row, Map<String, Object> changes, String field, String raw, String normalized) {
        if (!StringUtils.hasText(raw) || !StringUtils.hasText(normalized) || raw.equals(normalized)) {
            return;
        }
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("raw", raw);
        change.put("normalized", normalized);
        changes.put(field, change);
        setRowField(row, field, normalized);
    }

    @SuppressWarnings("unchecked")
    private void restoreOneCleanupField(ProductImportRow row, Map<String, Object> normalized, String fieldName) {
        Object value = normalized.get(fieldName);
        if (!(value instanceof Map<?, ?> rawMap)) {
            return;
        }
        Object rawValue = rawMap.get("raw");
        if (rawValue != null) {
            setRowField(row, fieldName, Objects.toString(rawValue, ""));
        }
    }

    private String normalizeUnitValue(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        String text = value.trim().toUpperCase();
        return switch (text) {
            case "个", "件", "PCS", "PC", "PIECE", "PIECES" -> "PCS";
            case "千克", "公斤", "KG", "KGS" -> "KG";
            case "克", "G" -> "G";
            case "套", "SET", "SETS" -> "SET";
            case "米", "M" -> "M";
            default -> text;
        };
    }

    private String normalizeCurrency(String value) {
        if (!StringUtils.hasText(value)) {
            return "CNY";
        }
        String text = value.trim().toUpperCase();
        return switch (text) {
            case "￥", "RMB", "人民币", "CN¥" -> "CNY";
            case "$", "US$", "美元" -> "USD";
            case "HK$", "港币" -> "HKD";
            default -> text;
        };
    }

    private String normalizeSpecModel(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        return value.trim()
                .replace('＊', '*')
                .replace('×', '*')
                .replace('X', '*')
                .replace("Φ", "D")
                .replace("φ", "D")
                .replaceAll("\\s+", "");
    }

    private String normalizeProductType(String productType, String productName) {
        if (StringUtils.hasText(productType)) {
            String text = productType.trim();
            if (text.contains("原料") || text.contains("原材料")) return "原材料";
            if (text.contains("半成品")) return "半成品";
            if (text.contains("成品")) return "成品";
            if (text.contains("包材")) return "包材";
            return text;
        }
        String name = Objects.toString(productName, "");
        if (name.contains("包装") || name.contains("纸箱")) return "包材";
        if (name.contains("胶") || name.contains("料")) return "原材料";
        return productType;
    }

    private String normalizeCategoryName(String categoryName, String productType, String productName) {
        if (StringUtils.hasText(categoryName)) {
            return categoryName.trim();
        }
        String type = normalizeProductType(productType, productName);
        return StringUtils.hasText(type) ? type : categoryName;
    }

    private void upsertProductVector(Product product) {
        try {
            initProductVectorTable();
            String text = productVectorText(product);
            String vectorJson = toJson(semanticTokens(text));
            vectorJdbcTemplate.update("""
                    insert into product_vector(product_id, product_code, combined_text, combined_vector_json, embedding_model, updated_at)
                    values (?, ?, ?, ?, ?, now())
                    on conflict (product_id) do update set
                      product_code = excluded.product_code,
                      combined_text = excluded.combined_text,
                      combined_vector_json = excluded.combined_vector_json,
                      embedding_model = excluded.embedding_model,
                      updated_at = now()
                    """,
                    product.getId(), product.getProductCode(), text, vectorJson, "knowflow-token-vector-v1");
        } catch (Exception e) {
            log.warn("商品向量写入失败，已保留业务写入: productId={}, reason={}", product.getId(), e.getMessage());
        }
    }

    private void deleteProductVector(Long productId) {
        try {
            initProductVectorTable();
            vectorJdbcTemplate.update("delete from product_vector where product_id = ?", productId);
        } catch (Exception e) {
            log.warn("商品向量删除失败: productId={}, reason={}", productId, e.getMessage());
        }
    }

    private void initProductVectorTable() {
        vectorJdbcTemplate.execute("""
                create table if not exists product_vector (
                  product_id bigint primary key,
                  product_code varchar(80),
                  combined_text text,
                  combined_vector_json text,
                  embedding_model varchar(80),
                  created_at timestamp not null default now(),
                  updated_at timestamp not null default now()
                )
                """);
    }

    private String productVectorText(Product product) {
        return String.join(" ",
                Objects.toString(product.getProductCode(), ""),
                Objects.toString(product.getProductName(), ""),
                Objects.toString(product.getSpecModel(), ""),
                Objects.toString(product.getBrand(), ""),
                Objects.toString(product.getMaterial(), ""),
                Objects.toString(product.getCustomerPartNo(), ""),
                Objects.toString(product.getSupplierPartNo(), ""));
    }

    private ProductImportRow productToRow(Product product) {
        ProductImportRow row = new ProductImportRow();
        row.setProductCode(product.getProductCode());
        row.setProductName(product.getProductName());
        row.setProductType(product.getProductType());
        row.setCategoryId(product.getCategoryId());
        row.setCategoryName(product.getCategoryName());
        row.setSpecModel(product.getSpecModel());
        row.setUnit(product.getUnit());
        row.setMaterial(product.getMaterial());
        row.setColor(product.getColor());
        row.setBrand(product.getBrand());
        row.setCustomerPartNo(product.getCustomerPartNo());
        row.setSupplierPartNo(product.getSupplierPartNo());
        row.setBarcode(product.getBarcode());
        return row;
    }

    private void applyFixPayload(ProductImportRow row, String fixActionType, Map<String, Object> payload) {
        String field = text(payload.get("field"), null);
        if (!StringUtils.hasText(field)) {
            return;
        }
        switch (Objects.toString(fixActionType, "")) {
            case "fill_default" -> setRowField(row, field, Objects.toString(payload.get("defaultValue"), ""));
            case "set_value" -> setRowField(row, field, Objects.toString(payload.get("newValue"), ""));
            case "trim" -> setRowField(row, field, getFieldValue(row, field).trim());
            case "normalize_case" -> {
                String current = getFieldValue(row, field);
                String targetCase = text(payload.get("targetCase"), "upper");
                setRowField(row, field, "upper".equals(targetCase) ? current.toUpperCase() : current.toLowerCase());
            }
            case "delete_char" -> {
                String current = getFieldValue(row, field);
                String chars = text(payload.get("chars"), "");
                setRowField(row, field, current.replace(chars, ""));
            }
            default -> setRowField(row, field, Objects.toString(payload.getOrDefault("newValue", payload.get("value")), ""));
        }
    }

    private String generateDraftProductCode(Long taskId, ProductImportRow row) {
        return "SKU-" + taskId + "-" + String.format("%04d", row.getRowIndex() == null ? row.getId() : row.getRowIndex());
    }

    private void applySemanticDedup(Long taskId, List<ProductImportRow> rows) {
        dedupCandidateMapper.delete(new LambdaQueryWrapper<ProductDedupCandidate>()
                .eq(ProductDedupCandidate::getTaskId, taskId)
                .eq(ProductDedupCandidate::getDecisionStatus, "pending"));
        Map<Long, ProductDedupDecision> decisions = latestDedupDecisionByRow(taskId);
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getDeleted, false)
                .last("limit 5000"));
        for (ProductImportRow row : rows) {
            ProductDedupDecision decision = decisions.get(row.getId());
            if (decision != null) {
                applyDedupDecisionToRow(row, decision);
                rowMapper.updateById(row);
                continue;
            }
            List<ProductDedupCandidate> candidates = buildDedupCandidates(taskId, row, rows, products);
            candidates.stream()
                    .sorted((left, right) -> right.getTotalScore().compareTo(left.getTotalScore()))
                    .limit(5)
                    .forEach(dedupCandidateMapper::insert);
            ProductDedupCandidate best = candidates.stream()
                    .max((left, right) -> left.getTotalScore().compareTo(right.getTotalScore()))
                    .orElse(null);
            if (best != null && best.getTotalScore().compareTo(BigDecimal.valueOf(70)) >= 0) {
                row.setAiDedupStatus("suspect");
                row.setAiDedupTargetId(best.getCandidateProductId());
                row.setAiDedupScore(best.getTotalScore());
                row.setAiDedupReason(best.getAiReason());
            } else {
                row.setAiDedupStatus("none");
                row.setAiDedupTargetId(null);
                row.setAiDedupScore(best == null ? BigDecimal.ZERO : best.getTotalScore());
                row.setAiDedupReason(null);
            }
            rowMapper.updateById(row);
        }
    }

    private List<ProductDedupCandidate> buildDedupCandidates(Long taskId, ProductImportRow row,
                                                             List<ProductImportRow> taskRows,
                                                             List<Product> products) {
        if (!hasDedupSignal(row)) {
            return List.of();
        }
        List<ProductDedupCandidate> candidates = new ArrayList<>();
        for (Product product : products) {
            BigDecimal score = scoreProductSimilarity(row, product);
            if (score.compareTo(BigDecimal.valueOf(50)) >= 0) {
                ProductDedupCandidate candidate = baseDedupCandidate(taskId, row, score);
                candidate.setCandidateType("existing_product");
                candidate.setCandidateProductId(product.getId());
                candidate.setCandidateProductCode(product.getProductCode());
                candidate.setCandidateProductName(product.getProductName());
                candidate.setRuleScore(ruleDedupScore(row, product));
                candidate.setVectorScore(score);
                candidate.setRerankScore(score);
                candidate.setMatchedFieldsJson(toJson(productMatchedFields(row, product)));
                candidate.setCandidateSnapshotJson(toJson(dedupProductSnapshot(product)));
                candidate.setAiReason(buildProductDedupReason(row, product, score));
                fillCandidateRisk(candidate);
                candidates.add(candidate);
            }
        }
        for (ProductImportRow other : taskRows) {
            if (Objects.equals(row.getId(), other.getId()) || row.getRowIndex() == null || other.getRowIndex() == null
                    || row.getRowIndex() > other.getRowIndex()) {
                continue;
            }
            BigDecimal score = scoreRowSimilarity(row, other);
            if (score.compareTo(BigDecimal.valueOf(50)) >= 0) {
                ProductDedupCandidate candidate = baseDedupCandidate(taskId, row, score);
                candidate.setCandidateType("same_batch");
                candidate.setCandidateRowId(other.getId());
                candidate.setCandidateProductCode(other.getProductCode());
                candidate.setCandidateProductName(other.getProductName());
                candidate.setRuleScore(rowRuleDedupScore(row, other));
                candidate.setVectorScore(score);
                candidate.setRerankScore(score);
                candidate.setMatchedFieldsJson(toJson(rowMatchedFields(row, other)));
                candidate.setCandidateSnapshotJson(toJson(dedupRowSnapshot(other)));
                candidate.setAiReason("与本次导入第 " + other.getRowIndex() + " 行语义相似度 " + score + "%，请确认是否为重复商品。");
                fillCandidateRisk(candidate);
                candidates.add(candidate);
            }
        }
        return candidates;
    }

    private ProductDedupCandidate baseDedupCandidate(Long taskId, ProductImportRow row, BigDecimal score) {
        ProductDedupCandidate candidate = new ProductDedupCandidate();
        candidate.setTaskId(taskId);
        candidate.setRowId(row.getId());
        candidate.setTotalScore(score);
        candidate.setDecisionStatus("pending");
        candidate.setRowSnapshotJson(toJson(dedupRowSnapshot(row)));
        return candidate;
    }

    private void fillCandidateRisk(ProductDedupCandidate candidate) {
        BigDecimal score = candidate.getTotalScore() == null ? BigDecimal.ZERO : candidate.getTotalScore();
        if (score.compareTo(BigDecimal.valueOf(95)) >= 0) {
            candidate.setRiskLevel("blocker");
            candidate.setRecommendation("update_existing");
        } else if (score.compareTo(BigDecimal.valueOf(85)) >= 0) {
            candidate.setRiskLevel("high");
            candidate.setRecommendation("confirm_duplicate");
        } else if (score.compareTo(BigDecimal.valueOf(70)) >= 0) {
            candidate.setRiskLevel("medium");
            candidate.setRecommendation("manual_review");
        } else {
            candidate.setRiskLevel("low");
            candidate.setRecommendation("keep_new");
        }
    }

    private Map<String, Object> dedupRowSnapshot(ProductImportRow row) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rowId", row.getId());
        result.put("rowIndex", row.getRowIndex());
        result.put("productCode", row.getProductCode());
        result.put("productName", row.getProductName());
        result.put("specModel", row.getSpecModel());
        result.put("unit", row.getUnit());
        result.put("material", row.getMaterial());
        result.put("brand", row.getBrand());
        result.put("customerPartNo", row.getCustomerPartNo());
        result.put("supplierPartNo", row.getSupplierPartNo());
        result.put("barcode", row.getBarcode());
        result.put("importAction", row.getImportAction());
        return result;
    }

    private Map<String, Object> dedupProductSnapshot(Product product) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productId", product.getId());
        result.put("productCode", product.getProductCode());
        result.put("productName", product.getProductName());
        result.put("specModel", product.getSpecModel());
        result.put("unit", product.getUnit());
        result.put("material", product.getMaterial());
        result.put("brand", product.getBrand());
        result.put("customerPartNo", product.getCustomerPartNo());
        result.put("supplierPartNo", product.getSupplierPartNo());
        result.put("barcode", product.getBarcode());
        result.put("status", product.getStatus());
        return result;
    }

    private DedupCandidate findBestDedupCandidate(ProductImportRow row, List<ProductImportRow> taskRows, List<Product> products) {
        DedupCandidate best = new DedupCandidate(null, BigDecimal.ZERO, "");
        if (!hasDedupSignal(row)) {
            return best;
        }
        for (Product product : products) {
            BigDecimal score = scoreProductSimilarity(row, product);
            if (score.compareTo(best.score()) > 0) {
                best = new DedupCandidate(product.getId(), score, buildProductDedupReason(row, product, score));
            }
        }
        for (ProductImportRow other : taskRows) {
            if (Objects.equals(row.getId(), other.getId()) || row.getRowIndex() == null || other.getRowIndex() == null
                    || row.getRowIndex() > other.getRowIndex()) {
                continue;
            }
            BigDecimal score = scoreRowSimilarity(row, other);
            if (score.compareTo(best.score()) > 0) {
                best = new DedupCandidate(null, score,
                        "与本次导入第 " + other.getRowIndex() + " 行语义相似度 " + score + "%，请确认是否为重复商品。");
            }
        }
        return best;
    }

    private boolean hasDedupSignal(ProductImportRow row) {
        return StringUtils.hasText(row.getProductCode())
                || StringUtils.hasText(row.getProductName())
                || StringUtils.hasText(row.getSpecModel())
                || StringUtils.hasText(row.getCustomerPartNo())
                || StringUtils.hasText(row.getSupplierPartNo());
    }

    private BigDecimal scoreProductSimilarity(ProductImportRow row, Product product) {
        if (StringUtils.hasText(row.getProductCode())
                && row.getProductCode().equalsIgnoreCase(Objects.toString(product.getProductCode(), ""))) {
            return BigDecimal.valueOf(100);
        }
        if (StringUtils.hasText(row.getCustomerPartNo())
                && row.getCustomerPartNo().equalsIgnoreCase(Objects.toString(product.getCustomerPartNo(), ""))) {
            return BigDecimal.valueOf(96);
        }
        if (StringUtils.hasText(row.getSupplierPartNo())
                && row.getSupplierPartNo().equalsIgnoreCase(Objects.toString(product.getSupplierPartNo(), ""))) {
            return BigDecimal.valueOf(94);
        }
        double nameScore = textSimilarity(row.getProductName(), product.getProductName());
        double specScore = textSimilarity(row.getSpecModel(), product.getSpecModel());
        double brandScore = textSimilarity(row.getBrand(), product.getBrand());
        double materialScore = textSimilarity(row.getMaterial(), product.getMaterial());
        double numericScore = numericTokenSimilarity(row.getSpecModel(), product.getSpecModel());
        double score = nameScore * 48 + specScore * 28 + numericScore * 12 + brandScore * 6 + materialScore * 6;
        return BigDecimal.valueOf(Math.min(99, Math.round(score * 10.0) / 10.0));
    }

    private BigDecimal scoreRowSimilarity(ProductImportRow row, ProductImportRow other) {
        if (StringUtils.hasText(row.getProductCode())
                && row.getProductCode().equalsIgnoreCase(Objects.toString(other.getProductCode(), ""))) {
            return BigDecimal.valueOf(100);
        }
        double nameScore = textSimilarity(row.getProductName(), other.getProductName());
        double specScore = textSimilarity(row.getSpecModel(), other.getSpecModel());
        double numericScore = numericTokenSimilarity(row.getSpecModel(), other.getSpecModel());
        double materialScore = textSimilarity(row.getMaterial(), other.getMaterial());
        double score = nameScore * 52 + specScore * 30 + numericScore * 12 + materialScore * 6;
        return BigDecimal.valueOf(Math.min(99, Math.round(score * 10.0) / 10.0));
    }

    private String buildProductDedupReason(ProductImportRow row, Product product, BigDecimal score) {
        if (StringUtils.hasText(row.getProductCode())
                && row.getProductCode().equalsIgnoreCase(Objects.toString(product.getProductCode(), ""))) {
            return "商品编码已存在，将按已有商品「" + product.getProductCode() + "」更新。";
        }
        return "与已有商品「" + Objects.toString(product.getProductCode(), "-") + " / "
                + Objects.toString(product.getProductName(), "-") + "」语义相似度 " + score
                + "%，相似维度包含名称、规格、材质、品牌或料号。";
    }

    private BigDecimal ruleDedupScore(ProductImportRow row, Product product) {
        if (sameText(row.getProductCode(), product.getProductCode())) return BigDecimal.valueOf(100);
        if (sameText(row.getBarcode(), product.getBarcode())) return BigDecimal.valueOf(98);
        if (sameText(row.getCustomerPartNo(), product.getCustomerPartNo())) return BigDecimal.valueOf(96);
        if (sameText(row.getSupplierPartNo(), product.getSupplierPartNo())) return BigDecimal.valueOf(94);
        return BigDecimal.ZERO;
    }

    private BigDecimal rowRuleDedupScore(ProductImportRow row, ProductImportRow other) {
        if (sameText(row.getProductCode(), other.getProductCode())) return BigDecimal.valueOf(100);
        if (sameText(row.getBarcode(), other.getBarcode())) return BigDecimal.valueOf(98);
        if (sameText(row.getCustomerPartNo(), other.getCustomerPartNo())) return BigDecimal.valueOf(96);
        if (sameText(row.getSupplierPartNo(), other.getSupplierPartNo())) return BigDecimal.valueOf(94);
        return BigDecimal.ZERO;
    }

    private Map<String, Object> productMatchedFields(ProductImportRow row, Product product) {
        Map<String, Object> result = new LinkedHashMap<>();
        putMatch(result, "productCode", row.getProductCode(), product.getProductCode(), sameText(row.getProductCode(), product.getProductCode()));
        putMatch(result, "barcode", row.getBarcode(), product.getBarcode(), sameText(row.getBarcode(), product.getBarcode()));
        putMatch(result, "customerPartNo", row.getCustomerPartNo(), product.getCustomerPartNo(), sameText(row.getCustomerPartNo(), product.getCustomerPartNo()));
        putMatch(result, "supplierPartNo", row.getSupplierPartNo(), product.getSupplierPartNo(), sameText(row.getSupplierPartNo(), product.getSupplierPartNo()));
        putSimilarity(result, "productName", row.getProductName(), product.getProductName());
        putSimilarity(result, "specModel", row.getSpecModel(), product.getSpecModel());
        putSimilarity(result, "material", row.getMaterial(), product.getMaterial());
        putSimilarity(result, "brand", row.getBrand(), product.getBrand());
        return result;
    }

    private Map<String, Object> rowMatchedFields(ProductImportRow row, ProductImportRow other) {
        Map<String, Object> result = new LinkedHashMap<>();
        putMatch(result, "productCode", row.getProductCode(), other.getProductCode(), sameText(row.getProductCode(), other.getProductCode()));
        putMatch(result, "barcode", row.getBarcode(), other.getBarcode(), sameText(row.getBarcode(), other.getBarcode()));
        putMatch(result, "customerPartNo", row.getCustomerPartNo(), other.getCustomerPartNo(), sameText(row.getCustomerPartNo(), other.getCustomerPartNo()));
        putMatch(result, "supplierPartNo", row.getSupplierPartNo(), other.getSupplierPartNo(), sameText(row.getSupplierPartNo(), other.getSupplierPartNo()));
        putSimilarity(result, "productName", row.getProductName(), other.getProductName());
        putSimilarity(result, "specModel", row.getSpecModel(), other.getSpecModel());
        putSimilarity(result, "material", row.getMaterial(), other.getMaterial());
        return result;
    }

    private void validateDedupDecisionRequest(ProductDedupCandidate candidate, String decisionType,
                                              Long targetProductId, Long targetRowId, Map<String, Object> body) {
        if ("update_existing".equals(decisionType) && targetProductId == null) {
            throw new IllegalArgumentException("更新已有商品必须指定目标商品");
        }
        if ("merge_batch".equals(decisionType) && targetRowId == null) {
            throw new IllegalArgumentException("合并本批重复行必须指定目标草稿行");
        }
        if (candidate != null && isHighRiskCandidate(candidate)
                && ("create_new".equals(decisionType) || "not_duplicate".equals(decisionType))) {
            boolean approved = Boolean.TRUE.equals(body.get("supervisorApproved"));
            String supervisorName = text(body.get("supervisorName"), null);
            String supervisorReason = text(body.get("supervisorReason"), null);
            if (!approved || !StringUtils.hasText(supervisorName) || !StringUtils.hasText(supervisorReason)) {
                throw new IllegalStateException("高风险重复候选改判为新建/非重复时，必须填写主管放行人和放行原因");
            }
        }
    }

    private boolean isPendingCandidate(ProductDedupCandidate candidate) {
        return "pending".equals(candidate.getDecisionStatus());
    }

    private boolean isHighRiskCandidate(ProductDedupCandidate candidate) {
        return candidate != null && ("high".equals(candidate.getRiskLevel()) || "blocker".equals(candidate.getRiskLevel())
                || (candidate.getTotalScore() != null && candidate.getTotalScore().compareTo(BigDecimal.valueOf(85)) >= 0));
    }

    private boolean requiresSupervisorApproval(ProductDedupDecision decision) {
        if (decision == null || (!"create_new".equals(decision.getDecisionType()) && !"not_duplicate".equals(decision.getDecisionType()))) {
            return false;
        }
        ProductDedupCandidate candidate = decision.getCandidateId() == null ? null : dedupCandidateMapper.selectById(decision.getCandidateId());
        return isHighRiskCandidate(candidate);
    }

    private boolean hasBlockingDedupRisk(Long taskId) {
        return dedupCandidateMapper.selectCount(new LambdaQueryWrapper<ProductDedupCandidate>()
                .eq(ProductDedupCandidate::getTaskId, taskId)
                .eq(ProductDedupCandidate::getDecisionStatus, "pending")
                .in(ProductDedupCandidate::getRiskLevel, List.of("high", "blocker"))) > 0;
    }

    private boolean hasPendingHighRiskCandidate(Long taskId, Long rowId) {
        return dedupCandidateMapper.selectCount(new LambdaQueryWrapper<ProductDedupCandidate>()
                .eq(ProductDedupCandidate::getTaskId, taskId)
                .eq(ProductDedupCandidate::getRowId, rowId)
                .eq(ProductDedupCandidate::getDecisionStatus, "pending")
                .in(ProductDedupCandidate::getRiskLevel, List.of("high", "blocker"))) > 0;
    }

    private void assertDedupGateClear(Long taskId) {
        if (hasBlockingDedupRisk(taskId)) {
            throw new IllegalStateException("存在高风险重复候选未决策，需在判重决策工作台处理后再继续导入");
        }
        for (ProductDedupDecision decision : listDedupDecisions(taskId)) {
            if (requiresSupervisorApproval(decision) && !Boolean.TRUE.equals(decision.getSupervisorApproved())) {
                throw new IllegalStateException("存在高风险重复放行未获得主管确认，不能继续导入");
            }
        }
    }

    private void putMatch(Map<String, Object> result, String field, String left, String right, boolean matched) {
        if (matched) {
            result.put(field, Map.of("type", "exact", "left", left, "right", right, "score", 100));
        }
    }

    private void putSimilarity(Map<String, Object> result, String field, String left, String right) {
        double score = textSimilarity(left, right);
        if (score >= 0.45) {
            result.put(field, Map.of("type", "semantic", "left", Objects.toString(left, ""),
                    "right", Objects.toString(right, ""), "score", Math.round(score * 1000.0) / 10.0));
        }
    }

    private boolean sameText(String left, String right) {
        return StringUtils.hasText(left) && StringUtils.hasText(right)
                && left.trim().equalsIgnoreCase(right.trim());
    }

    private Map<Long, ProductDedupDecision> latestDedupDecisionByRow(Long taskId) {
        List<ProductDedupDecision> decisions = dedupDecisionMapper.selectList(new LambdaQueryWrapper<ProductDedupDecision>()
                .eq(ProductDedupDecision::getTaskId, taskId)
                .orderByDesc(ProductDedupDecision::getCreatedAt)
                .orderByDesc(ProductDedupDecision::getId));
        Map<Long, ProductDedupDecision> result = new HashMap<>();
        for (ProductDedupDecision decision : decisions) {
            result.putIfAbsent(decision.getRowId(), decision);
        }
        return result;
    }

    private void applyDedupDecisionToRow(ProductImportRow row, ProductDedupDecision decision) {
        switch (decision.getDecisionType()) {
            case "update_existing" -> {
                Product product = decision.getTargetProductId() == null ? null : productMapper.selectById(decision.getTargetProductId());
                row.setAiDedupStatus("confirmed_duplicate");
                row.setAiDedupTargetId(decision.getTargetProductId());
                row.setMatchedProductId(decision.getTargetProductId());
                row.setImportAction("update");
                if (product != null && StringUtils.hasText(product.getProductCode())) {
                    row.setProductCode(product.getProductCode());
                }
                row.setAiDedupReason("人工确认重复，将更新已有商品。");
            }
            case "merge_batch" -> {
                row.setAiDedupStatus("merged");
                row.setImportAction("skip");
                row.setAiDedupReason("人工确认与本批其他行重复，当前行跳过。");
            }
            case "skip" -> {
                row.setAiDedupStatus("ignored");
                row.setImportAction("skip");
                row.setAiDedupReason("人工判重决策：跳过该行。");
            }
            case "create_new", "not_duplicate" -> {
                row.setAiDedupStatus("kept_new");
                row.setAiDedupTargetId(null);
                row.setMatchedProductId(null);
                row.setImportAction("create");
                row.setAiDedupReason("人工确认非重复，允许作为新商品导入。");
            }
            default -> {
            }
        }
    }

    private String decisionStatus(String decisionType) {
        return switch (decisionType) {
            case "update_existing", "merge_batch" -> "accepted_duplicate";
            case "create_new", "not_duplicate" -> "rejected_duplicate";
            case "skip" -> "ignored";
            default -> "pending";
        };
    }

    private double textSimilarity(String left, String right) {
        String a = normalizeSemanticText(left);
        String b = normalizeSemanticText(right);
        if (!StringUtils.hasText(a) || !StringUtils.hasText(b)) {
            return 0;
        }
        if (a.equals(b)) {
            return 1;
        }
        Set<String> leftTokens = semanticTokens(a);
        Set<String> rightTokens = semanticTokens(b);
        if (leftTokens.isEmpty() || rightTokens.isEmpty()) {
            return 0;
        }
        Set<String> union = new HashSet<>(leftTokens);
        union.addAll(rightTokens);
        Set<String> intersection = new HashSet<>(leftTokens);
        intersection.retainAll(rightTokens);
        double jaccard = (double) intersection.size() / union.size();
        double containsBonus = a.contains(b) || b.contains(a) ? 0.18 : 0;
        return Math.min(1, jaccard + containsBonus);
    }

    private double numericTokenSimilarity(String left, String right) {
        Set<String> leftNums = numericTokens(left);
        Set<String> rightNums = numericTokens(right);
        if (leftNums.isEmpty() || rightNums.isEmpty()) {
            return 0;
        }
        Set<String> union = new HashSet<>(leftNums);
        union.addAll(rightNums);
        Set<String> intersection = new HashSet<>(leftNums);
        intersection.retainAll(rightNums);
        return (double) intersection.size() / union.size();
    }

    private Set<String> semanticTokens(String value) {
        Set<String> tokens = new HashSet<>();
        String text = normalizeSemanticText(value);
        if (!StringUtils.hasText(text)) {
            return tokens;
        }
        for (String part : text.split("[^\\p{IsHan}a-z0-9]+")) {
            if (!StringUtils.hasText(part)) {
                continue;
            }
            tokens.add(part);
            if (part.length() > 1) {
                for (int i = 0; i < part.length() - 1; i++) {
                    tokens.add(part.substring(i, i + 2));
                }
            }
        }
        return tokens;
    }

    private Set<String> numericTokens(String value) {
        Set<String> tokens = new HashSet<>();
        String text = normalizeSemanticText(value);
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)?").matcher(text);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private String normalizeSemanticText(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase()
                .replace("毫米", "mm")
                .replace("厘米", "cm")
                .replace("千克", "kg")
                .replace("公斤", "kg")
                .replace("件", "pcs")
                .replace("个", "pcs")
                .replaceAll("[\\s_\\-/（）()：:*×x]+", "")
                .trim();
    }

    private void fillProduct(Product product, ProductImportRow row, Long taskId) {
        product.setProductCode(row.getProductCode());
        product.setProductName(row.getProductName());
        product.setProductType(row.getProductType());
        // 根据 categoryName 查找或创建分类
        String categoryName = row.getCategoryName();
        if (StringUtils.hasText(categoryName)) {
            ProductCategory cat = categoryMapper.selectOne(new LambdaQueryWrapper<ProductCategory>()
                    .eq(ProductCategory::getCategoryName, categoryName)
                    .eq(ProductCategory::getDeleted, false)
                    .last("limit 1"));
            if (cat != null) {
                product.setCategoryId(cat.getId());
                product.setCategoryName(cat.getCategoryName());
            } else {
                product.setCategoryName(categoryName);
            }
        }
        product.setSpecModel(row.getSpecModel());
        product.setUnit(row.getUnit());
        product.setMaterial(row.getMaterial());
        product.setColor(row.getColor());
        product.setBrand(row.getBrand());
        product.setDrawingNo(row.getDrawingNo());
        product.setVersion(row.getVersion());
        product.setCustomerPartNo(row.getCustomerPartNo());
        product.setSupplierPartNo(row.getSupplierPartNo());
        product.setBarcode(row.getBarcode());
        product.setPurchasePrice(row.getPurchasePrice());
        product.setCostPrice(row.getCostPrice());
        product.setSalePrice(row.getSalePrice());
        product.setCurrency(StringUtils.hasText(row.getCurrency()) ? row.getCurrency() : "CNY");
        product.setTaxRate(row.getTaxRate());
        product.setMinOrderQty(row.getMinOrderQty());
        product.setSafetyStock(row.getSafetyStock());
        product.setLeadTimeDays(row.getLeadTimeDays());
        product.setStatus("active");
        product.setSourceTaskId(taskId);
        product.setDeleted(false);
    }

    private LambdaQueryWrapper<Product> buildProductQuery(Map<String, Object> params) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getDeleted, false);
        String keyword = text(params.get("keyword"), null);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(query -> query
                    .like(Product::getProductCode, keyword)
                    .or().like(Product::getProductName, keyword)
                    .or().like(Product::getSpecModel, keyword)
                    .or().like(Product::getCustomerPartNo, keyword)
                    .or().like(Product::getSupplierPartNo, keyword)
                    .or().like(Product::getBarcode, keyword));
        }
        String productType = text(params.get("productType"), null);
        if (StringUtils.hasText(productType)) {
            wrapper.eq(Product::getProductType, productType);
        }
        // 支持 categoryId 筛选（含子分类）
        Long categoryId = toLong(params.get("categoryId"));
        if (categoryId != null) {
            List<Long> categoryIds = collectCategoryIds(categoryId);
            wrapper.in(Product::getCategoryId, categoryIds);
        }
        String status = text(params.get("status"), null);
        if (StringUtils.hasText(status)) {
            wrapper.eq(Product::getStatus, status);
        }
        Long sourceTaskId = toLong(params.get("sourceTaskId"));
        if (sourceTaskId != null) {
            wrapper.eq(Product::getSourceTaskId, sourceTaskId);
        }
        return wrapper;
    }

    private List<Long> collectCategoryIds(Long rootId) {
        List<Long> result = new ArrayList<>();
        result.add(rootId);
        List<ProductCategory> children = categoryMapper.selectList(
                new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getDeleted, false)
                        .eq(ProductCategory::getParentId, rootId));
        for (ProductCategory child : children) {
            result.addAll(collectCategoryIds(child.getId()));
        }
        return result;
    }

    private void patchProduct(Product product, Map<String, Object> body) {
        if (body.containsKey("productCode")) product.setProductCode(text(body.get("productCode"), product.getProductCode()));
        if (body.containsKey("productName")) product.setProductName(text(body.get("productName"), product.getProductName()));
        if (body.containsKey("productType")) product.setProductType(text(body.get("productType"), null));
        if (body.containsKey("categoryId")) {
            Long categoryId = toLong(body.get("categoryId"));
            product.setCategoryId(categoryId);
            if (categoryId != null) {
                ProductCategory cat = categoryMapper.selectById(categoryId);
                product.setCategoryName(cat == null ? null : cat.getCategoryName());
            } else {
                product.setCategoryName(null);
            }
        }
        if (body.containsKey("specModel")) product.setSpecModel(text(body.get("specModel"), null));
        if (body.containsKey("unit")) product.setUnit(text(body.get("unit"), null));
        if (body.containsKey("material")) product.setMaterial(text(body.get("material"), null));
        if (body.containsKey("color")) product.setColor(text(body.get("color"), null));
        if (body.containsKey("brand")) product.setBrand(text(body.get("brand"), null));
        if (body.containsKey("drawingNo")) product.setDrawingNo(text(body.get("drawingNo"), null));
        if (body.containsKey("version")) product.setVersion(text(body.get("version"), null));
        if (body.containsKey("customerPartNo")) product.setCustomerPartNo(text(body.get("customerPartNo"), null));
        if (body.containsKey("supplierPartNo")) product.setSupplierPartNo(text(body.get("supplierPartNo"), null));
        if (body.containsKey("barcode")) product.setBarcode(text(body.get("barcode"), null));
        if (body.containsKey("purchasePrice")) product.setPurchasePrice(toBigDecimal(Objects.toString(body.get("purchasePrice"), "")));
        if (body.containsKey("costPrice")) product.setCostPrice(toBigDecimal(Objects.toString(body.get("costPrice"), "")));
        if (body.containsKey("salePrice")) product.setSalePrice(toBigDecimal(Objects.toString(body.get("salePrice"), "")));
        if (body.containsKey("currency")) product.setCurrency(text(body.get("currency"), "CNY"));
        if (body.containsKey("taxRate")) product.setTaxRate(toBigDecimal(Objects.toString(body.get("taxRate"), "")));
        if (body.containsKey("minOrderQty")) product.setMinOrderQty(toBigDecimal(Objects.toString(body.get("minOrderQty"), "")));
        if (body.containsKey("safetyStock")) product.setSafetyStock(toBigDecimal(Objects.toString(body.get("safetyStock"), "")));
        if (body.containsKey("leadTimeDays")) product.setLeadTimeDays(toInteger(Objects.toString(body.get("leadTimeDays"), "")));
        if (body.containsKey("status")) product.setStatus(text(body.get("status"), "active"));
    }

    private static void addOption(Set<String> options, String value) {
        if (StringUtils.hasText(value)) {
            options.add(value);
        }
    }

    private void applyRowPatch(ProductImportRow row, Map<String, Object> body) {
        body.forEach((key, value) -> setRowField(row, key, Objects.toString(value, "")));
    }

    private void setRowField(ProductImportRow row, String field, String value) {
        switch (field) {
            case "productCode" -> row.setProductCode(value);
            case "productName" -> row.setProductName(value);
            case "productType" -> row.setProductType(value);
            case "categoryName" -> row.setCategoryName(value);
            case "specModel" -> row.setSpecModel(value);
            case "unit" -> row.setUnit(normalizeUnit(value));
            case "material" -> row.setMaterial(value);
            case "color" -> row.setColor(value);
            case "brand" -> row.setBrand(value);
            case "drawingNo" -> row.setDrawingNo(value);
            case "version" -> row.setVersion(value);
            case "customerPartNo" -> row.setCustomerPartNo(value);
            case "supplierPartNo" -> row.setSupplierPartNo(value);
            case "barcode" -> row.setBarcode(value);
            case "purchasePrice" -> row.setPurchasePrice(toBigDecimal(value));
            case "costPrice" -> row.setCostPrice(toBigDecimal(value));
            case "salePrice" -> row.setSalePrice(toBigDecimal(value));
            case "currency" -> row.setCurrency(value);
            case "taxRate" -> row.setTaxRate(toBigDecimal(value));
            case "minOrderQty" -> row.setMinOrderQty(toBigDecimal(value));
            case "safetyStock" -> row.setSafetyStock(toBigDecimal(value));
            case "leadTimeDays" -> row.setLeadTimeDays(toInteger(value));
            case "importAction" -> row.setImportAction(value);
            default -> {
            }
        }
    }

    private void clearMappedFields(ProductImportRow row) {
        row.setProductCode(null);
        row.setProductName(null);
        row.setProductType(null);
        row.setCategoryName(null);
        row.setSpecModel(null);
        row.setUnit(null);
        row.setMaterial(null);
        row.setColor(null);
        row.setBrand(null);
        row.setDrawingNo(null);
        row.setVersion(null);
        row.setCustomerPartNo(null);
        row.setSupplierPartNo(null);
        row.setBarcode(null);
        row.setPurchasePrice(null);
        row.setCostPrice(null);
        row.setSalePrice(null);
        row.setCurrency("CNY");
        row.setTaxRate(null);
        row.setMinOrderQty(null);
        row.setSafetyStock(null);
        row.setLeadTimeDays(null);
    }

    private void writeAudit(Long taskId, Long rowId, Long productId, String action, Object before, Object after) {
        ProductImportAuditLog log = new ProductImportAuditLog();
        log.setTaskId(taskId);
        log.setRowId(rowId);
        log.setProductId(productId);
        log.setAction(action);
        log.setBeforeJson(before == null ? null : toJson(before));
        log.setAfterJson(after == null ? null : toJson(after));
        log.setOperatorName("系统");
        auditLogMapper.insert(log);
    }

    private void writeAudit(Long taskId, Long rowId, Long productId, String action, Object before, Object after,
                            Long operatorId, String operatorName) {
        ProductImportAuditLog log = new ProductImportAuditLog();
        log.setTaskId(taskId);
        log.setRowId(rowId);
        log.setProductId(productId);
        log.setAction(action);
        log.setBeforeJson(before == null ? null : toJson(before));
        log.setAfterJson(after == null ? null : toJson(after));
        log.setOperatorId(operatorId);
        log.setOperatorName(text(operatorName, "绯荤粺"));
        auditLogMapper.insert(log);
    }

    private void writeParseLog(ErpAiFile file, String status, String errorCode, String errorMessage,
                               int extractedRows, long startedAtMillis) {
        ProductParseLog log = new ProductParseLog();
        log.setFileId(file.getId());
        log.setTaskId(file.getTaskId());
        log.setParserType(file.getFileType());
        log.setParserVersion("product-parser-v3");
        log.setModelName("dashscope-or-rule");
        log.setPromptVersion("product-extract-v1");
        log.setStatus(status);
        log.setErrorCode(errorCode);
        log.setErrorMessage(limitText(errorMessage, 1000));
        log.setRawExcerpt(StringUtils.hasText(errorMessage) ? limitText(errorMessage, 500) : null);
        log.setExtractedRows(extractedRows);
        log.setDurationMs(Math.max(0, System.currentTimeMillis() - startedAtMillis));
        log.setOperatorName("系统");
        parseLogMapper.insert(log);
    }

    private static Map<String, FieldTarget> buildFieldTargets() {
        Map<String, FieldTarget> result = new LinkedHashMap<>();
        addTarget(result, "productCode", "商品编码", "商品编码", "编码", "物料编码", "产品编码", "item no", "item code", "sku");
        addTarget(result, "productName", "商品名称", "商品名称", "名称", "品名", "物料名称", "产品名称", "description", "name");
        addTarget(result, "productType", "商品类型", "类型", "商品类型", "物料类型", "类别");
        addTarget(result, "categoryName", "商品分类", "分类", "商品分类", "category");
        addTarget(result, "specModel", "规格型号", "规格", "型号", "规格型号", "spec", "model");
        addTarget(result, "unit", "单位", "单位", "u/m", "unit");
        addTarget(result, "material", "材质", "材质", "material");
        addTarget(result, "color", "颜色", "颜色", "color");
        addTarget(result, "brand", "品牌", "品牌", "brand");
        addTarget(result, "drawingNo", "图号", "图号", "drawing", "drawing no");
        addTarget(result, "version", "版本", "版本", "version");
        addTarget(result, "customerPartNo", "客户料号", "客户料号", "客户编码", "customer part no");
        addTarget(result, "supplierPartNo", "供应商料号", "供应商料号", "supplier part no");
        addTarget(result, "barcode", "条码", "条码", "barcode");
        addTarget(result, "purchasePrice", "采购价", "采购价", "进价", "purchase price");
        addTarget(result, "costPrice", "成本价", "成本", "成本价", "cost");
        addTarget(result, "salePrice", "销售价", "销售价", "售价", "sale price");
        addTarget(result, "currency", "币种", "币种", "currency");
        addTarget(result, "taxRate", "税率", "税率", "tax");
        addTarget(result, "minOrderQty", "最小起订量", "最小起订量", "moq");
        addTarget(result, "safetyStock", "安全库存", "安全库存", "safety stock");
        addTarget(result, "leadTimeDays", "交期天数", "交期", "lead time");
        return result;
    }

    private static void addTarget(Map<String, FieldTarget> result, String field, String name, String... aliases) {
        FieldTarget target = new FieldTarget(field, name);
        result.put(normalizeHeader(field), target);
        result.put(normalizeHeader(toSnakeCase(field)), target);
        for (String alias : aliases) {
            result.put(normalizeHeader(alias), target);
        }
    }

    private static FieldTarget inferTarget(String header) {
        String normalized = normalizeHeader(header);
        FieldTarget exact = FIELD_TARGETS.get(normalized);
        if (exact != null) {
            return exact;
        }
        return FIELD_TARGETS.entrySet().stream()
                .filter(entry -> entry.getKey().length() >= 5)
                .filter(entry -> normalized.contains(entry.getKey()))
                .sorted((left, right) -> Integer.compare(right.getKey().length(), left.getKey().length()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private static String toSnakeCase(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.replaceAll("([a-z])([A-Z])", "$1_$2");
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fromJson(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    private Object copy(Object value) {
        return fromJson(toJson(value));
    }

    private static void zeroStats(ProductImportTask task) {
        task.setTotalRows(0);
        task.setValidRows(0);
        task.setWarningRows(0);
        task.setErrorRows(0);
        task.setNewCount(0);
        task.setUpdateCount(0);
        task.setSkipCount(0);
        task.setImportedCount(0);
        task.setFailedCount(0);
    }

    private static String text(Object value, String defaultValue) {
        String text = value == null ? null : value.toString().trim();
        return StringUtils.hasText(text) ? text : defaultValue;
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int toInt(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static Integer toInteger(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.replace(",", "")).intValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal toBigDecimal(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new BigDecimal(value.replace(",", "").replace("%", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String normalizeUnit(String value) {
        String normalized = value.trim().toUpperCase();
        if ("PCS".equals(normalized) || "PC".equals(normalized) || "PIECE".equals(normalized)) {
            return "PCS";
        }
        return normalized;
    }

    private static String sanitizeFilename(String filename) {
        String safeName = StringUtils.hasText(filename) ? filename.trim() : "upload.xlsx";
        safeName = safeName.replaceAll("[\\\\/:*?\"<>|]", "_");
        return StringUtils.hasText(safeName) ? safeName : "upload.xlsx";
    }

    private static String extension(String filename) {
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase();
    }

    private static String resolveFileType(String ext) {
        return switch (ext) {
            case "xls", "xlsx" -> "excel";
            case "csv" -> "csv";
            case "pdf" -> "pdf";
            case "ppt", "pptx" -> "ppt";
            case "jpg", "jpeg", "png", "webp" -> "image";
            default -> "file";
        };
    }

    private static String defaultHeader(String value, int index) {
        String normalized = value == null ? "" : value.replace("\uFEFF", "").trim();
        return StringUtils.hasText(normalized) ? normalized : "未命名列" + (index + 1);
    }

    private static String normalizeHeader(String value) {
        return value == null ? "" : value.replace("\uFEFF", "").toLowerCase().replaceAll("[\\s_\\-/（）()：:]+", "");
    }

    private static String sampleValue(List<List<String>> rows, int index) {
        return rows.stream()
                .filter(row -> index < row.size() && StringUtils.hasText(row.get(index)))
                .map(row -> row.get(index))
                .findFirst()
                .orElse("");
    }

    private static Map<String, Object> rowToMap(List<String> headers, List<String> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            result.put(headers.get(i), i < row.size() ? row.get(i) : "");
        }
        return result;
    }

    private static String limitText(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "\n...（后续内容已截断）";
    }

    private static String extractJsonObject(String content) {
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("AI 未返回内容");
        }
        String text = content.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("AI 返回内容不是 JSON：" + limitText(text, 200));
        }
        return text.substring(start, end + 1);
    }

    private List<String> splitLooseLine(String line) {
        String normalized = line.replace('|', '\t').trim();
        if (normalized.contains("\t")) {
            return List.of(normalized.split("\\t+")).stream().map(String::trim).toList();
        }
        return List.of(normalized.split("\\s{2,}|，|,")).stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private static List<String> splitCsv(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                values.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString().trim());
        return values;
    }

    private static List<String> pad(List<String> values, int size) {
        List<String> result = new ArrayList<>(values);
        while (result.size() < size) {
            result.add("");
        }
        return result;
    }

    private record FieldTarget(String field, String name) {
    }

    private record DedupCandidate(Long productId, BigDecimal score, String reason) {
    }

    private record ParsedTable(String sheetName, List<String> headers, List<List<String>> rows) {
    }
}
