package com.yupi.yuaiagent.knowflow.erp.quote.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.yupi.yuaiagent.constant.FileConstant;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomer;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerContact;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerQuoteProfile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpProformaInvoice;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpProformaInvoiceLine;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAcceptance;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAcceptanceAttachment;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAiAction;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteApprovalPolicy;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteCustomerAction;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteEsignCallback;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteEsignRequest;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteExtractedField;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteFieldCorrection;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteApproval;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAuditLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteFile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteLine;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteMatchCandidate;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteParseJob;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuotePriceCalcLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuotePriceSnapshot;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteReviewTask;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteShareLink;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteSourceDocument;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategy;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategyRule;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategyVersion;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteTemplate;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteTemplateBlock;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrder;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrderLine;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerContactMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerQuoteProfileMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpProformaInvoiceLineMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpProformaInvoiceMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAcceptanceAttachmentMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAcceptanceMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAiActionMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteApprovalMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteApprovalPolicyMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteCustomerActionMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteEsignCallbackMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteEsignRequestMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteExtractedFieldMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteFieldCorrectionMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteFileMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteLineMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteMatchCandidateMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteParseJobMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuotePriceCalcLogMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuotePriceSnapshotMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteReviewTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteShareLinkMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteSourceDocumentMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteStrategyMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteStrategyRuleMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteStrategyVersionMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteTemplateBlockMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteTemplateMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpSalesOrderLineMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpSalesOrderMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.CustomerOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.ProformaInvoiceOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteAiChatResult;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteCustomerPortalView;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuotePhase4Dashboard;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuotePhase4Metrics;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteStageChecklist;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteStrategySimulationLine;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteStrategySimulationResult;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.SalesOrderOverview;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFGroupShape;
import org.apache.poi.xslf.usermodel.XSLFPictureShape;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTable;
import org.apache.poi.xslf.usermodel.XSLFTableCell;
import org.apache.poi.xslf.usermodel.XSLFTableRow;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xslf.usermodel.XSLFTextShape;
import org.apache.poi.xslf.usermodel.XSLFTextRun;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.awt.Rectangle;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Comparator;
import java.util.UUID;

@Service
public class QuoteAssistantService {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final ErpCustomerMapper customerMapper;
    private final ErpCustomerContactMapper contactMapper;
    private final ErpCustomerQuoteProfileMapper profileMapper;
    private final ErpQuoteMapper quoteMapper;
    private final ErpQuoteLineMapper lineMapper;
    private final ErpQuoteFileMapper fileMapper;
    private final ErpQuoteStrategyMapper strategyMapper;
    private final ErpQuotePriceCalcLogMapper priceCalcLogMapper;
    private final ErpQuoteApprovalMapper approvalMapper;
    private final ErpQuoteAuditLogMapper auditLogMapper;
    private final ErpProformaInvoiceMapper invoiceMapper;
    private final ErpProformaInvoiceLineMapper invoiceLineMapper;
    private final ErpQuoteAcceptanceMapper acceptanceMapper;
    private final ErpSalesOrderMapper salesOrderMapper;
    private final ErpSalesOrderLineMapper salesOrderLineMapper;
    private final ErpQuoteTemplateMapper templateMapper;
    private final ErpQuoteAiActionMapper aiActionMapper;
    private final ErpQuoteSourceDocumentMapper sourceDocumentMapper;
    private final ErpQuoteMatchCandidateMapper matchCandidateMapper;
    private final ErpQuoteStrategyRuleMapper strategyRuleMapper;
    private final ErpQuoteTemplateBlockMapper templateBlockMapper;
    private final ErpQuoteAcceptanceAttachmentMapper acceptanceAttachmentMapper;
    private final ErpQuoteParseJobMapper parseJobMapper;
    private final ErpQuoteExtractedFieldMapper extractedFieldMapper;
    private final ErpQuoteReviewTaskMapper reviewTaskMapper;
    private final ErpQuoteFieldCorrectionMapper fieldCorrectionMapper;
    private final ErpQuoteStrategyVersionMapper strategyVersionMapper;
    private final ErpQuotePriceSnapshotMapper priceSnapshotMapper;
    private final ErpQuoteApprovalPolicyMapper approvalPolicyMapper;
    private final ErpQuoteShareLinkMapper shareLinkMapper;
    private final ErpQuoteCustomerActionMapper customerActionMapper;
    private final ErpQuoteEsignRequestMapper esignRequestMapper;
    private final ErpQuoteEsignCallbackMapper esignCallbackMapper;
    private final ProductMapper productMapper;
    private final ObjectMapper objectMapper;

    @Value("${erp.quote.ocr.command:}")
    private String ocrCommand;

    public QuoteAssistantService(
            ErpCustomerMapper customerMapper,
            ErpCustomerContactMapper contactMapper,
            ErpCustomerQuoteProfileMapper profileMapper,
            ErpQuoteMapper quoteMapper,
            ErpQuoteLineMapper lineMapper,
            ErpQuoteFileMapper fileMapper,
            ErpQuoteStrategyMapper strategyMapper,
            ErpQuotePriceCalcLogMapper priceCalcLogMapper,
            ErpQuoteApprovalMapper approvalMapper,
            ErpQuoteAuditLogMapper auditLogMapper,
            ErpProformaInvoiceMapper invoiceMapper,
            ErpProformaInvoiceLineMapper invoiceLineMapper,
            ErpQuoteAcceptanceMapper acceptanceMapper,
            ErpSalesOrderMapper salesOrderMapper,
            ErpSalesOrderLineMapper salesOrderLineMapper,
            ErpQuoteTemplateMapper templateMapper,
            ErpQuoteAiActionMapper aiActionMapper,
            ErpQuoteSourceDocumentMapper sourceDocumentMapper,
            ErpQuoteMatchCandidateMapper matchCandidateMapper,
            ErpQuoteStrategyRuleMapper strategyRuleMapper,
            ErpQuoteTemplateBlockMapper templateBlockMapper,
            ErpQuoteAcceptanceAttachmentMapper acceptanceAttachmentMapper,
            ErpQuoteParseJobMapper parseJobMapper,
            ErpQuoteExtractedFieldMapper extractedFieldMapper,
            ErpQuoteReviewTaskMapper reviewTaskMapper,
            ErpQuoteFieldCorrectionMapper fieldCorrectionMapper,
            ErpQuoteStrategyVersionMapper strategyVersionMapper,
            ErpQuotePriceSnapshotMapper priceSnapshotMapper,
            ErpQuoteApprovalPolicyMapper approvalPolicyMapper,
            ErpQuoteShareLinkMapper shareLinkMapper,
            ErpQuoteCustomerActionMapper customerActionMapper,
            ErpQuoteEsignRequestMapper esignRequestMapper,
            ErpQuoteEsignCallbackMapper esignCallbackMapper,
            ProductMapper productMapper,
            ObjectMapper objectMapper) {
        this.customerMapper = customerMapper;
        this.contactMapper = contactMapper;
        this.profileMapper = profileMapper;
        this.quoteMapper = quoteMapper;
        this.lineMapper = lineMapper;
        this.fileMapper = fileMapper;
        this.strategyMapper = strategyMapper;
        this.priceCalcLogMapper = priceCalcLogMapper;
        this.approvalMapper = approvalMapper;
        this.auditLogMapper = auditLogMapper;
        this.invoiceMapper = invoiceMapper;
        this.invoiceLineMapper = invoiceLineMapper;
        this.acceptanceMapper = acceptanceMapper;
        this.salesOrderMapper = salesOrderMapper;
        this.salesOrderLineMapper = salesOrderLineMapper;
        this.templateMapper = templateMapper;
        this.aiActionMapper = aiActionMapper;
        this.sourceDocumentMapper = sourceDocumentMapper;
        this.matchCandidateMapper = matchCandidateMapper;
        this.strategyRuleMapper = strategyRuleMapper;
        this.templateBlockMapper = templateBlockMapper;
        this.acceptanceAttachmentMapper = acceptanceAttachmentMapper;
        this.parseJobMapper = parseJobMapper;
        this.extractedFieldMapper = extractedFieldMapper;
        this.reviewTaskMapper = reviewTaskMapper;
        this.fieldCorrectionMapper = fieldCorrectionMapper;
        this.strategyVersionMapper = strategyVersionMapper;
        this.priceSnapshotMapper = priceSnapshotMapper;
        this.approvalPolicyMapper = approvalPolicyMapper;
        this.shareLinkMapper = shareLinkMapper;
        this.customerActionMapper = customerActionMapper;
        this.esignRequestMapper = esignRequestMapper;
        this.esignCallbackMapper = esignCallbackMapper;
        this.productMapper = productMapper;
        this.objectMapper = objectMapper;
    }

    public List<QuoteStageChecklist> implementationChecklist() {
        return List.of(
                new QuoteStageChecklist("Batch 1", "Real quote workbench", "done", "Quote list, quote detail, manual line edit, status persistence"),
                new QuoteStageChecklist("Batch 2", "RFQ parsing", "enhanced", "Excel/CSV/pasted text plus PDFBox text extraction, PPT text/table extraction and OCR adapter status"),
                new QuoteStageChecklist("Batch 3", "Matching and pricing", "enhanced", "Match candidates, manual selection and strategy rule table are persisted"),
                new QuoteStageChecklist("Batch 4", "Output, approval and acceptance", "enhanced", "Template management APIs, download API and acceptance attachment traceability"),
                new QuoteStageChecklist("Batch 5", "Sales order draft and AI actions", "enhanced", "Sales order draft, quote version lock/copy and confirmed AI action cards"),
                new QuoteStageChecklist("Batch 6", "Phase 4 review governance", "implemented", "Parse jobs, extracted fields, review tasks and correction logs are persisted"),
                new QuoteStageChecklist("Batch 7", "Phase 4 strategy governance", "implemented", "Strategy versions, simulation, price snapshots and approval policies are available"),
                new QuoteStageChecklist("Batch 8", "Phase 4 customer collaboration", "implemented", "Share links, customer actions and e-sign callback adapters are implemented; external OCR/e-sign providers still need configuration")
        );
    }

    public List<ErpCustomer> listCustomers(String keyword) {
        LambdaQueryWrapper<ErpCustomer> wrapper = new LambdaQueryWrapper<ErpCustomer>()
                .eq(ErpCustomer::getDeleted, false)
                .orderByDesc(ErpCustomer::getUpdatedAt);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ErpCustomer::getCustomerName, keyword).or().like(ErpCustomer::getCustomerCode, keyword));
        }
        return customerMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview createCustomer(Map<String, Object> body) {
        ErpCustomer customer = new ErpCustomer();
        customer.setCustomerCode(text(body.get("customerCode"), "CUST" + nowNo()));
        customer.setCustomerName(text(body.get("customerName"), "Unnamed Customer"));
        customer.setCustomerLevel(text(body.get("customerLevel"), "B"));
        customer.setRegion(text(body.get("region"), null));
        customer.setIndustry(text(body.get("industry"), null));
        customer.setOwnerName(text(body.get("ownerName"), text(body.get("operatorName"), "sales")));
        customer.setCreditLimit(decimal(body.get("creditLimit"), new BigDecimal("100000")));
        customer.setOverdueAmount(decimal(body.get("overdueAmount"), BigDecimal.ZERO));
        customer.setStatus("active");
        customer.setDeleted(false);
        customerMapper.insert(customer);
        profileMapper.insert(defaultProfile(customer.getId(), body));
        return getCustomerOverview(customer.getId());
    }

    public CustomerOverview getCustomerOverview(Long customerId) {
        ErpCustomer customer = requireCustomer(customerId);
        List<ErpCustomerContact> contacts = contactMapper.selectList(new LambdaQueryWrapper<ErpCustomerContact>()
                .eq(ErpCustomerContact::getCustomerId, customerId)
                .orderByDesc(ErpCustomerContact::getPrimaryContact));
        ErpCustomerQuoteProfile profile = quoteProfile(customerId);
        List<ErpQuote> recentQuotes = quoteMapper.selectList(new LambdaQueryWrapper<ErpQuote>()
                .eq(ErpQuote::getCustomerId, customerId)
                .eq(ErpQuote::getDeleted, false)
                .orderByDesc(ErpQuote::getUpdatedAt)
                .last("limit 10"));
        return new CustomerOverview(customer, contacts, profile, recentQuotes);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpCustomerQuoteProfile updateQuoteProfile(Long customerId, Map<String, Object> body) {
        requireCustomer(customerId);
        ErpCustomerQuoteProfile profile = quoteProfile(customerId);
        profile.setDefaultCurrency(text(body.get("defaultCurrency"), profile.getDefaultCurrency()));
        profile.setDefaultTaxRate(decimal(body.get("defaultTaxRate"), profile.getDefaultTaxRate()));
        profile.setDefaultPaymentTerms(text(body.get("defaultPaymentTerms"), profile.getDefaultPaymentTerms()));
        profile.setDefaultDeliveryTerms(text(body.get("defaultDeliveryTerms"), profile.getDefaultDeliveryTerms()));
        profile.setDefaultValidDays(integer(body.get("defaultValidDays"), profile.getDefaultValidDays()));
        profile.setDefaultTargetMargin(decimal(body.get("defaultTargetMargin"), profile.getDefaultTargetMargin()));
        profile.setPriceLevel(text(body.get("priceLevel"), profile.getPriceLevel()));
        profile.setRiskNote(text(body.get("riskNote"), profile.getRiskNote()));
        profileMapper.updateById(profile);
        return profile;
    }

    public List<ErpQuoteStrategy> listStrategies() {
        ensureDefaultStrategies();
        return strategyMapper.selectList(new LambdaQueryWrapper<ErpQuoteStrategy>()
                .eq(ErpQuoteStrategy::getEnabled, true)
                .orderByAsc(ErpQuoteStrategy::getPriority));
    }

    public List<ErpQuoteTemplate> listTemplates(String type) {
        ensureDefaultTemplates();
        LambdaQueryWrapper<ErpQuoteTemplate> wrapper = new LambdaQueryWrapper<ErpQuoteTemplate>()
                .eq(ErpQuoteTemplate::getEnabled, true)
                .orderByAsc(ErpQuoteTemplate::getPriority);
        if (StringUtils.hasText(type)) {
            wrapper.eq(ErpQuoteTemplate::getTemplateType, type);
        }
        return templateMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteTemplate saveTemplate(Map<String, Object> body) {
        Long templateId = toLong(body.get("id"));
        ErpQuoteTemplate template = templateId == null ? new ErpQuoteTemplate() : templateMapper.selectById(templateId);
        if (template == null) throw new IllegalArgumentException("Template not found");
        template.setTemplateCode(text(body.get("templateCode"), template.getTemplateCode()));
        template.setTemplateName(text(body.get("templateName"), template.getTemplateName()));
        template.setTemplateType(text(body.get("templateType"), template.getTemplateType() == null ? "pdf" : template.getTemplateType()));
        template.setCustomerLevel(text(body.get("customerLevel"), template.getCustomerLevel()));
        template.setLanguage(text(body.get("language"), template.getLanguage() == null ? "zh-CN" : template.getLanguage()));
        template.setTemplateVersion(integer(body.get("templateVersion"), template.getTemplateVersion() == null ? 1 : template.getTemplateVersion()));
        template.setPublishStatus(text(body.get("publishStatus"), template.getPublishStatus() == null ? "draft" : template.getPublishStatus()));
        template.setVariableSchema(text(body.get("variableSchema"), template.getVariableSchema()));
        template.setEnabled(bool(body.get("enabled"), template.getEnabled() == null || template.getEnabled()));
        template.setPriority(integer(body.get("priority"), template.getPriority() == null ? 100 : template.getPriority()));
        template.setDescription(text(body.get("description"), template.getDescription()));
        if (!StringUtils.hasText(template.getTemplateCode()) || !StringUtils.hasText(template.getTemplateName())) {
            throw new IllegalArgumentException("Template code and name are required");
        }
        if (templateId == null) {
            templateMapper.insert(template);
        } else {
            templateMapper.updateById(template);
        }
        return template;
    }

    public List<ErpQuoteTemplateBlock> listTemplateBlocks(Long templateId) {
        return templateBlockMapper.selectList(new LambdaQueryWrapper<ErpQuoteTemplateBlock>()
                .eq(ErpQuoteTemplateBlock::getTemplateId, templateId)
                .orderByAsc(ErpQuoteTemplateBlock::getSortOrder));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteTemplateBlock saveTemplateBlock(Long templateId, Map<String, Object> body) {
        if (templateMapper.selectById(templateId) == null) throw new IllegalArgumentException("Template not found");
        Long blockId = toLong(body.get("id"));
        ErpQuoteTemplateBlock block = blockId == null ? new ErpQuoteTemplateBlock() : templateBlockMapper.selectById(blockId);
        if (block == null || (block.getTemplateId() != null && !Objects.equals(block.getTemplateId(), templateId))) {
            throw new IllegalArgumentException("Template block not found");
        }
        block.setTemplateId(templateId);
        block.setBlockCode(text(body.get("blockCode"), block.getBlockCode()));
        block.setBlockTitle(text(body.get("blockTitle"), block.getBlockTitle()));
        block.setBlockType(text(body.get("blockType"), block.getBlockType() == null ? "text" : block.getBlockType()));
        block.setContent(text(body.get("content"), block.getContent()));
        block.setSortOrder(integer(body.get("sortOrder"), block.getSortOrder() == null ? 100 : block.getSortOrder()));
        block.setEnabled(bool(body.get("enabled"), block.getEnabled() == null || block.getEnabled()));
        if (!StringUtils.hasText(block.getBlockCode()) || !StringUtils.hasText(block.getBlockTitle())) {
            throw new IllegalArgumentException("Block code and title are required");
        }
        if (blockId == null) {
            templateBlockMapper.insert(block);
        } else {
            templateBlockMapper.updateById(block);
        }
        return block;
    }

    public List<ErpQuoteStrategyRule> listStrategyRules(String strategyCode) {
        ensureDefaultStrategyRules();
        LambdaQueryWrapper<ErpQuoteStrategyRule> wrapper = new LambdaQueryWrapper<ErpQuoteStrategyRule>()
                .orderByAsc(ErpQuoteStrategyRule::getPriority);
        if (StringUtils.hasText(strategyCode)) wrapper.eq(ErpQuoteStrategyRule::getStrategyCode, normalizeStrategy(strategyCode));
        return strategyRuleMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteStrategyRule saveStrategyRule(Map<String, Object> body) {
        Long ruleId = toLong(body.get("id"));
        ErpQuoteStrategyRule rule = ruleId == null ? new ErpQuoteStrategyRule() : strategyRuleMapper.selectById(ruleId);
        if (rule == null) throw new IllegalArgumentException("Strategy rule not found");
        rule.setRuleCode(text(body.get("ruleCode"), rule.getRuleCode()));
        rule.setStrategyCode(normalizeStrategy(text(body.get("strategyCode"), rule.getStrategyCode() == null ? "cost_plus" : rule.getStrategyCode())));
        rule.setVersionId(toLong(body.get("versionId")) == null ? rule.getVersionId() : toLong(body.get("versionId")));
        rule.setRuleStatus(text(body.get("ruleStatus"), rule.getRuleStatus() == null ? "draft" : rule.getRuleStatus()));
        rule.setRuleName(text(body.get("ruleName"), rule.getRuleName()));
        rule.setCustomerLevel(text(body.get("customerLevel"), rule.getCustomerLevel()));
        rule.setProductType(text(body.get("productType"), rule.getProductType()));
        rule.setMinQuantity(decimal(body.get("minQuantity"), rule.getMinQuantity()));
        rule.setMaxQuantity(decimal(body.get("maxQuantity"), rule.getMaxQuantity()));
        rule.setMarginAdjustment(decimal(body.get("marginAdjustment"), rule.getMarginAdjustment()));
        rule.setFixedMargin(decimal(body.get("fixedMargin"), rule.getFixedMargin()));
        rule.setEnabled(bool(body.get("enabled"), rule.getEnabled() == null || rule.getEnabled()));
        rule.setPriority(integer(body.get("priority"), rule.getPriority() == null ? 100 : rule.getPriority()));
        rule.setDescription(text(body.get("description"), rule.getDescription()));
        if ("published".equals(rule.getRuleStatus()) && rule.getPublishedAt() == null) {
            rule.setPublishedAt(LocalDateTime.now());
        }
        if (!StringUtils.hasText(rule.getRuleCode()) || !StringUtils.hasText(rule.getRuleName())) {
            throw new IllegalArgumentException("Rule code and name are required");
        }
        if (ruleId == null) {
            strategyRuleMapper.insert(rule);
        } else {
            strategyRuleMapper.updateById(rule);
        }
        return rule;
    }

    public QuotePhase4Dashboard getPhase4Dashboard(Long quoteId) {
        QuoteOverview overview = getQuoteOverview(quoteId);
        List<ErpQuoteEsignCallback> callbacks = esignCallbackMapper.selectList(new LambdaQueryWrapper<ErpQuoteEsignCallback>()
                .eq(ErpQuoteEsignCallback::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteEsignCallback::getCreatedAt)
                .last("limit 20"));
        QuotePhase4Metrics metrics = new QuotePhase4Metrics(
                overview.sourceDocuments().size(),
                overview.reviewTasks().stream().filter(task -> "pending".equals(task.getTaskStatus())).count(),
                overview.fieldCorrections().size(),
                overview.lines().stream().filter(line -> List.of("matched", "manual_matched", "temporary").contains(line.getMatchStatus())).count(),
                overview.lines().size(),
                overview.shareLinks().stream().filter(link -> "active".equals(link.getLinkStatus())).count(),
                overview.customerActions().size(),
                overview.priceSnapshots().size()
        );
        return new QuotePhase4Dashboard(overview, listStrategyVersions(null), listApprovalPolicies(), callbacks, metrics);
    }

    public List<ErpQuoteStrategyVersion> listStrategyVersions(String strategyCode) {
        LambdaQueryWrapper<ErpQuoteStrategyVersion> wrapper = new LambdaQueryWrapper<ErpQuoteStrategyVersion>()
                .orderByDesc(ErpQuoteStrategyVersion::getCreatedAt);
        if (StringUtils.hasText(strategyCode)) wrapper.eq(ErpQuoteStrategyVersion::getStrategyCode, normalizeStrategy(strategyCode));
        return strategyVersionMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteStrategyVersion saveStrategyVersion(Map<String, Object> body) {
        requireAnyRole(body, "admin", "sales_manager");
        Long versionId = toLong(body.get("id"));
        String strategyCode = normalizeStrategy(text(body.get("strategyCode"), "cost_plus"));
        ErpQuoteStrategyVersion version = versionId == null ? new ErpQuoteStrategyVersion() : strategyVersionMapper.selectById(versionId);
        if (version == null) throw new IllegalArgumentException("Strategy version not found");
        version.setStrategyCode(strategyCode);
        version.setVersionNo(integer(body.get("versionNo"), version.getVersionNo() == null ? nextStrategyVersionNo(strategyCode) : version.getVersionNo()));
        version.setVersionName(text(body.get("versionName"), version.getVersionName() == null ? strategyCode + " v" + version.getVersionNo() : version.getVersionName()));
        version.setVersionStatus(text(body.get("versionStatus"), version.getVersionStatus() == null ? "draft" : version.getVersionStatus()));
        version.setChangeNote(text(body.get("changeNote"), version.getChangeNote()));
        version.setCreatedBy(text(body.get("operatorName"), version.getCreatedBy()));
        if (versionId == null) strategyVersionMapper.insert(version);
        else strategyVersionMapper.updateById(version);
        return version;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteStrategyVersion publishStrategyVersion(Long versionId, Map<String, Object> body) {
        requireAnyRole(body, "admin", "sales_manager");
        ErpQuoteStrategyVersion version = strategyVersionMapper.selectById(versionId);
        if (version == null) throw new IllegalArgumentException("Strategy version not found");
        strategyVersionMapper.selectList(new LambdaQueryWrapper<ErpQuoteStrategyVersion>()
                        .eq(ErpQuoteStrategyVersion::getStrategyCode, version.getStrategyCode())
                        .eq(ErpQuoteStrategyVersion::getVersionStatus, "published"))
                .forEach(item -> {
                    item.setVersionStatus("archived");
                    strategyVersionMapper.updateById(item);
                });
        version.setVersionStatus("published");
        version.setPublishedBy(text(body.get("operatorName"), "admin"));
        version.setPublishedAt(LocalDateTime.now());
        strategyVersionMapper.updateById(version);
        strategyRuleMapper.selectList(new LambdaQueryWrapper<ErpQuoteStrategyRule>().eq(ErpQuoteStrategyRule::getVersionId, versionId))
                .forEach(rule -> {
                    rule.setRuleStatus("published");
                    rule.setEnabled(true);
                    rule.setPublishedAt(version.getPublishedAt());
                    strategyRuleMapper.updateById(rule);
                });
        return version;
    }

    public QuoteStrategySimulationResult simulateStrategyVersion(Long quoteId, Long versionId) {
        ErpQuote quote = requireQuote(quoteId);
        ErpQuoteStrategyVersion version = strategyVersionMapper.selectById(versionId);
        if (version == null) throw new IllegalArgumentException("Strategy version not found");
        List<QuoteStrategySimulationLine> lines = new ArrayList<>();
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            CostDecision costDecision = resolveCostDecision(line);
            if (costDecision.cost() == null || costDecision.cost().compareTo(BigDecimal.ZERO) <= 0) {
                lines.add(new QuoteStrategySimulationLine(line.getId(), line.getLineNo(), text(line.getProductName(), line.getCustomerItemDesc()),
                        "missing", line.getUnitPrice(), null, line.getMarginRate(), null, "成本缺失，无法试算"));
                continue;
            }
            PriceDecision decision = calculatePriceDecision(quote, line, costDecision.cost(), version.getStrategyCode(), quote.getTargetMargin(), versionId);
            lines.add(new QuoteStrategySimulationLine(line.getId(), line.getLineNo(), text(line.getProductName(), line.getCustomerItemDesc()),
                    costDecision.source(), line.getUnitPrice(), decision.unitPrice(), line.getMarginRate(), marginRate(decision.unitPrice(), costDecision.cost()),
                    priceExplanation(version.getStrategyCode(), costDecision.cost(), decision.unitPrice(), decision.margin(), line.getQuantity(), decision.rule())));
        }
        String summary = "Simulated " + lines.size() + " lines with " + version.getVersionName() + "; no formal quote data was changed.";
        return new QuoteStrategySimulationResult(quoteId, version.getStrategyCode(), versionId, version.getVersionName(), lines, summary);
    }

    public List<ErpQuoteApprovalPolicy> listApprovalPolicies() {
        ensureDefaultApprovalPolicies();
        return approvalPolicyMapper.selectList(new LambdaQueryWrapper<ErpQuoteApprovalPolicy>().orderByAsc(ErpQuoteApprovalPolicy::getPriority));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteApprovalPolicy saveApprovalPolicy(Map<String, Object> body) {
        requireAnyRole(body, "admin", "sales_manager");
        Long policyId = toLong(body.get("id"));
        ErpQuoteApprovalPolicy policy = policyId == null ? new ErpQuoteApprovalPolicy() : approvalPolicyMapper.selectById(policyId);
        if (policy == null) throw new IllegalArgumentException("Approval policy not found");
        policy.setPolicyCode(text(body.get("policyCode"), policy.getPolicyCode()));
        policy.setPolicyName(text(body.get("policyName"), policy.getPolicyName()));
        policy.setTriggerType(text(body.get("triggerType"), policy.getTriggerType() == null ? "low_margin" : policy.getTriggerType()));
        policy.setThresholdValue(decimal(body.get("thresholdValue"), policy.getThresholdValue()));
        policy.setRequiredRole(text(body.get("requiredRole"), policy.getRequiredRole() == null ? "sales_manager" : policy.getRequiredRole()));
        policy.setBlocking(bool(body.get("blocking"), policy.getBlocking() != null && policy.getBlocking()));
        policy.setEnabled(bool(body.get("enabled"), policy.getEnabled() == null || policy.getEnabled()));
        policy.setPriority(integer(body.get("priority"), policy.getPriority() == null ? 100 : policy.getPriority()));
        policy.setDescription(text(body.get("description"), policy.getDescription()));
        if (!StringUtils.hasText(policy.getPolicyCode()) || !StringUtils.hasText(policy.getPolicyName())) {
            throw new IllegalArgumentException("Policy code and name are required");
        }
        if (policyId == null) approvalPolicyMapper.insert(policy);
        else approvalPolicyMapper.updateById(policy);
        return policy;
    }

    public List<ErpQuote> listQuotes(String keyword, String status, Long customerId) {
        LambdaQueryWrapper<ErpQuote> wrapper = new LambdaQueryWrapper<ErpQuote>()
                .eq(ErpQuote::getDeleted, false)
                .orderByDesc(ErpQuote::getUpdatedAt);
        if (customerId != null) wrapper.eq(ErpQuote::getCustomerId, customerId);
        if (StringUtils.hasText(status)) wrapper.eq(ErpQuote::getQuoteStatus, status);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ErpQuote::getQuoteNo, keyword).or().like(ErpQuote::getQuoteTitle, keyword).or().like(ErpQuote::getCustomerName, keyword));
        }
        return quoteMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview createQuote(Map<String, Object> body) {
        Long customerId = toLong(body.get("customerId"));
        ErpCustomer customer = requireActiveCustomerForQuote(customerId);
        ErpCustomerQuoteProfile profile = quoteProfile(customerId);

        ErpQuote quote = new ErpQuote();
        quote.setQuoteNo("QT" + nowNo());
        quote.setQuoteTitle(text(body.get("quoteTitle"), "Customer RFQ Quote"));
        quote.setCustomerId(customerId);
        quote.setCustomerName(customer.getCustomerName());
        quote.setContactId(toLong(body.get("contactId")));
        quote.setCurrency(text(body.get("currency"), profile.getDefaultCurrency()));
        quote.setTaxRate(decimal(body.get("taxRate"), profile.getDefaultTaxRate()));
        quote.setTaxIncluded(bool(body.get("taxIncluded"), true));
        quote.setPaymentTerms(text(body.get("paymentTerms"), profile.getDefaultPaymentTerms()));
        quote.setDeliveryTerms(text(body.get("deliveryTerms"), profile.getDefaultDeliveryTerms()));
        quote.setValidUntil(LocalDate.now().plusDays(integer(body.get("validDays"), Objects.requireNonNullElse(profile.getDefaultValidDays(), 14))));
        quote.setQuoteStatus("draft");
        quote.setCurrentStep("upload");
        quote.setPricingStrategy(text(body.get("pricingStrategy"), "cost_plus"));
        quote.setTargetMargin(decimal(body.get("targetMargin"), profile.getDefaultTargetMargin()));
        quote.setTotalAmount(BigDecimal.ZERO);
        quote.setTotalCost(BigDecimal.ZERO);
        quote.setAvgMarginRate(BigDecimal.ZERO);
        quote.setRiskLevel("normal");
        quote.setQuoteVersion(1);
        quote.setVersionLocked(false);
        quote.setDeleted(false);
        quote.setCreatedBy(toLong(body.get("operatorId")));
        quoteMapper.insert(quote);
        writeAudit(quote.getId(), null, "create_quote", null, quote, body);
        return getQuoteOverview(quote.getId());
    }

    public QuoteOverview getQuoteOverview(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        return new QuoteOverview(
                quote,
                quote.getCustomerId() == null ? null : customerMapper.selectById(quote.getCustomerId()),
                quote.getCustomerId() == null ? null : quoteProfile(quote.getCustomerId()),
                quoteLines(quoteId),
                quoteFiles(quoteId),
                quoteApprovals(quoteId),
                quotePriceLogs(quoteId),
                quoteAuditLogs(quoteId),
                quoteAcceptances(quoteId),
                quoteAcceptanceAttachments(quoteId),
                quoteSalesOrders(quoteId),
                quoteAiActions(quoteId),
                quoteSourceDocuments(quoteId),
                quoteMatchCandidates(quoteId),
                quoteParseJobs(quoteId),
                quoteExtractedFields(quoteId),
                quoteReviewTasks(quoteId),
                quoteFieldCorrections(quoteId),
                quotePriceSnapshots(quoteId),
                quoteShareLinks(quoteId),
                quoteCustomerActions(quoteId),
                quoteEsignRequests(quoteId)
        );
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview addLine(Long quoteId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuote quote = requireQuote(quoteId);
        ErpQuoteLine line = new ErpQuoteLine();
        line.setQuoteId(quoteId);
        line.setLineNo(nextLineNo(quoteId));
        fillLine(line, body, true);
        lineMapper.insert(line);
        quote.setCurrentStep("demand");
        quote.setQuoteStatus("demand_parsed");
        quoteMapper.updateById(quote);
        writeAudit(quoteId, line.getId(), "add_quote_line", null, line, body);
        recalculateTotals(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview updateLine(Long quoteId, Long lineId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuoteLine line = requireLine(quoteId, lineId);
        Object before = copy(line);
        fillLine(line, body, false);
        updateLineAmount(line);
        lineMapper.updateById(line);
        writeAudit(quoteId, lineId, "update_quote_line", before, line, body);
        recalculateTotals(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview deleteLine(Long quoteId, Long lineId) {
        ensureEditable(quoteId);
        ErpQuoteLine line = requireLine(quoteId, lineId);
        Object before = copy(line);
        lineMapper.deleteById(lineId);
        writeAudit(quoteId, lineId, "delete_quote_line", before, null, Map.of());
        recalculateTotals(quoteId);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview uploadAndParseRfq(Long quoteId, MultipartFile file) {
        ensureEditable(quoteId);
        ErpQuote quote = requireQuote(quoteId);
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("RFQ file is required");
        if (!FileConstant.isFileSizeAllowed(file.getSize())) throw new IllegalArgumentException("File must be within 10MB");

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String fileType = resolveFileType(extension(originalName));
        Path savedPath = saveFile(quoteId, originalName, file);

        ErpQuoteFile quoteFile = new ErpQuoteFile();
        quoteFile.setQuoteId(quoteId);
        quoteFile.setOriginalName(originalName);
        quoteFile.setStoragePath(savedPath.toString());
        quoteFile.setFileType(fileType);
        quoteFile.setFileSize(file.getSize());
        quoteFile.setFilePurpose("rfq");
        quoteFile.setParseStatus("pending");
        fileMapper.insert(quoteFile);

        ErpQuoteSourceDocument sourceDocument = newSourceDocument(quoteId, quoteFile, savedPath);
        List<ParsedDemandLine> demands = List.of();
        try {
            ParsedDocument parsedDocument = parseDemandFile(savedPath, fileType);
            demands = parsedDocument.demands();
            sourceDocument.setParserName(parsedDocument.parserName());
            sourceDocument.setExtractedText(truncate(parsedDocument.extractedText(), 60_000));
            sourceDocument.setParseStatus(parsedDocument.status());
            sourceDocument.setOcrRequired(parsedDocument.ocrRequired());
            sourceDocument.setParseError(parsedDocument.errorMessage());
        } catch (Exception parseError) {
            sourceDocument.setParseStatus("parse_failed");
            sourceDocument.setParseError(parseError.getMessage());
            sourceDocument.setOcrRequired("image".equals(fileType));
        }
        sourceDocumentMapper.insert(sourceDocument);
        ErpQuoteParseJob parseJob = createParseJob(quoteId, sourceDocument, quoteFile, Map.of("operatorName", "system"));

        if (!demands.isEmpty()) {
            List<ErpQuoteLine> insertedLines = appendDemandLines(quoteId, demands);
            createExtractedFieldsAndReviewTasks(quoteId, sourceDocument, parseJob, insertedLines, demands);
            quoteFile.setParseStatus("parsed");
            quote.setCurrentStep("confirm");
            quote.setQuoteStatus("identified");
        } else if ("image".equals(fileType)) {
            createParseReviewTask(quoteId, sourceDocument.getId(), null, "ocr_required", "OCR 复核", text(sourceDocument.getParseError(), "图片或扫描件需要 OCR 配置后复核"), "high");
            quoteFile.setParseStatus(Boolean.TRUE.equals(sourceDocument.getOcrRequired()) ? "ocr_required" : sourceDocument.getParseStatus());
            quote.setQuoteStatus("rfq_uploaded");
            quote.setRiskSummary(text(sourceDocument.getParseError(), "Image RFQ needs OCR. Configure erp.quote.ocr.command or confirm demand lines manually."));
        } else {
            createParseReviewTask(quoteId, sourceDocument.getId(), null, "parse_empty", "解析复核", text(sourceDocument.getParseError(), "未抽取到有效询价行，请人工复核或粘贴 RFQ"), "normal");
            quoteFile.setParseStatus(sourceDocument.getParseStatus());
            quote.setQuoteStatus("rfq_uploaded");
            quote.setRiskSummary(text(sourceDocument.getParseError(), "File was recorded, but no demand lines were extracted. Please paste or enter RFQ lines manually."));
        }
        fileMapper.updateById(quoteFile);
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "upload_rfq", null, Map.of("file", originalName, "type", fileType, "lines", demands.size()), Map.of());
        recalculateTotals(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview pasteRfq(Long quoteId, Map<String, Object> body) {
        ensureEditable(quoteId);
        String text = text(body.get("text"), "");
        if (!StringUtils.hasText(text)) throw new IllegalArgumentException("RFQ text is required");
        List<ParsedDemandLine> demands = parseTextDemand(text);
        List<ErpQuoteLine> insertedLines = appendDemandLines(quoteId, demands);
        ErpQuoteParseJob parseJob = new ErpQuoteParseJob();
        parseJob.setQuoteId(quoteId);
        parseJob.setJobType("paste_text");
        parseJob.setJobStatus("parsed");
        parseJob.setEngineType("text");
        parseJob.setEngineName("manual-paste-parser");
        parseJob.setConfidenceSummary("Pasted RFQ parsed into " + insertedLines.size() + " demand lines");
        parseJob.setCreatedBy(text(body.get("operatorName"), "sales"));
        parseJob.setStartedAt(LocalDateTime.now());
        parseJob.setFinishedAt(LocalDateTime.now());
        parseJobMapper.insert(parseJob);
        createExtractedFieldsAndReviewTasks(quoteId, null, parseJob, insertedLines, demands);
        ErpQuote quote = requireQuote(quoteId);
        quote.setCurrentStep("confirm");
        quote.setQuoteStatus("identified");
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "paste_rfq", null, Map.of("textLength", text.length()), body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview matchProducts(Long quoteId) {
        ensureEditable(quoteId);
        ErpQuote quote = requireQuote(quoteId);
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            List<ErpQuoteMatchCandidate> candidates = rebuildMatchCandidates(quoteId, line);
            ErpQuoteMatchCandidate bestCandidate = candidates.isEmpty() ? null : candidates.get(0);
            Product product = bestCandidate == null ? null : productMapper.selectById(bestCandidate.getProductId());
            Object before = copy(line);
            if (product != null) {
                applyProduct(line, product);
                line.setMatchStatus("matched");
                line.setMatchConfidence(bestCandidate.getScore());
                line.setLineStatus("matched");
                line.setRiskFlags(null);
                bestCandidate.setSelected(true);
                matchCandidateMapper.updateById(bestCandidate);
            } else {
                line.setMatchStatus("unmatched");
                line.setLineStatus("need_product");
                line.setRiskFlags("UNMATCHED_PRODUCT");
            }
            lineMapper.updateById(line);
            writeAudit(quoteId, line.getId(), "match_product", before, line, Map.of());
        }
        boolean hasUnconfirmedProduct = quoteLines(quoteId).stream().anyMatch(this::lineNeedsProductConfirmation);
        quote.setCurrentStep("confirm");
        quote.setQuoteStatus(hasUnconfirmedProduct ? "need_product" : "customer_product_confirmed");
        quoteMapper.updateById(quote);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview selectMatchCandidate(Long quoteId, Long lineId, Long candidateId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuoteLine line = requireLine(quoteId, lineId);
        ErpQuoteMatchCandidate candidate = matchCandidateMapper.selectById(candidateId);
        if (candidate == null || !Objects.equals(candidate.getQuoteId(), quoteId) || !Objects.equals(candidate.getLineId(), lineId)) {
            throw new IllegalArgumentException("Match candidate not found");
        }
        Product product = productMapper.selectById(candidate.getProductId());
        if (product == null) throw new IllegalArgumentException("Candidate product not found");
        Object before = copy(line);
        matchCandidateMapper.selectList(new LambdaQueryWrapper<ErpQuoteMatchCandidate>()
                        .eq(ErpQuoteMatchCandidate::getLineId, lineId))
                .forEach(item -> {
                    item.setSelected(Objects.equals(item.getId(), candidateId));
                    matchCandidateMapper.updateById(item);
                });
        applyProduct(line, product);
        line.setMatchStatus("manual_matched");
        line.setMatchConfidence(candidate.getScore());
        line.setLineStatus("matched");
        line.setRiskFlags(null);
        lineMapper.updateById(line);
        writeAudit(quoteId, lineId, "select_match_candidate", before, Map.of("line", line, "candidate", candidate), body);
        updateCustomerProductConfirmStatus(quoteId);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview updateLineMatch(Long quoteId, Long lineId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuoteLine line = requireLine(quoteId, lineId);
        Object before = copy(line);
        Long productId = toLong(body.get("productId"));
        if (productId == null) {
            line.setProductId(null);
            line.setMatchStatus("unmatched");
            line.setLineStatus("need_product");
            line.setRiskFlags("UNMATCHED_PRODUCT");
        } else {
            Product product = productMapper.selectById(productId);
            if (product == null || Boolean.TRUE.equals(product.getDeleted())) throw new IllegalArgumentException("Product not found");
            applyProduct(line, product);
            line.setMatchStatus("matched");
            line.setMatchConfidence(decimal(body.get("matchConfidence"), new BigDecimal("100")));
            line.setLineStatus("matched");
            line.setRiskFlags(null);
        }
        lineMapper.updateById(line);
        writeAudit(quoteId, lineId, "manual_match_product", before, line, body);
        updateCustomerProductConfirmStatus(quoteId);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview markTemporaryProduct(Long quoteId, Long lineId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuoteLine line = requireLine(quoteId, lineId);
        Object before = copy(line);
        line.setProductName(text(body.get("productName"), line.getCustomerItemDesc()));
        line.setProductCode(text(body.get("productCode"), "TMP-" + nowNo()));
        line.setSpecModel(text(body.get("specModel"), line.getSpecModel()));
        line.setCostPrice(decimal(body.get("costPrice"), line.getCostPrice()));
        line.setMatchStatus("temporary");
        line.setMatchConfidence(new BigDecimal("60"));
        line.setLineStatus("temporary_product");
        line.setRiskFlags(appendFlag(line.getRiskFlags(), "TEMPORARY_PRODUCT"));
        lineMapper.updateById(line);
        writeAudit(quoteId, lineId, "mark_temporary_product", before, line, body);
        updateCustomerProductConfirmStatus(quoteId);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    private boolean lineNeedsProductConfirmation(ErpQuoteLine line) {
        if ("skip_quote".equals(line.getLineStatus())) return false;
        boolean hasProduct = line.getProductId() != null || StringUtils.hasText(line.getProductCode());
        boolean temporary = "temporary".equals(line.getMatchStatus()) || "temporary_product".equals(line.getLineStatus());
        return !hasProduct && !temporary;
    }

    private void updateCustomerProductConfirmStatus(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        boolean hasUnconfirmedProduct = quoteLines(quoteId).stream().anyMatch(this::lineNeedsProductConfirmation);
        quote.setCurrentStep("confirm");
        quote.setQuoteStatus(hasUnconfirmedProduct ? "need_product" : "customer_product_confirmed");
        quoteMapper.updateById(quote);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview calculatePrice(Long quoteId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuote quote = requireQuote(quoteId);
        List<ErpQuoteLine> lines = quoteLines(quoteId);
        List<ErpQuoteLine> blockedLines = lines.stream().filter(this::lineNeedsProductConfirmation).toList();
        if (!blockedLines.isEmpty()) {
            quote.setCurrentStep("confirm");
            quote.setQuoteStatus("need_product");
            quote.setRiskLevel("danger");
            quote.setRiskSummary("存在未确认商品，不能进入数量与价格确认");
            quoteMapper.updateById(quote);
            throw new IllegalStateException("Please confirm customer and product information before pricing");
        }
        String strategy = normalizeStrategy(text(body.get("strategy"), quote.getPricingStrategy()));
        BigDecimal targetMargin = decimal(body.get("targetMargin"), quote.getTargetMargin());
        Long strategyVersionId = toLong(body.get("strategyVersionId"));
        if (strategyVersionId == null) {
            ErpQuoteStrategyVersion publishedVersion = publishedStrategyVersion(strategy);
            strategyVersionId = publishedVersion == null ? null : publishedVersion.getId();
        }
        quote.setPricingStrategy(strategy);
        quote.setTargetMargin(targetMargin);
        quote.setTaxIncluded(bool(body.get("taxIncluded"), quote.getTaxIncluded()));

        for (ErpQuoteLine line : lines) {
            Object before = copy(line);
            CostDecision costDecision = resolveCostDecision(line);
            BigDecimal cost = costDecision.cost();
            String risk = "normal";
            if (cost == null || cost.compareTo(BigDecimal.ZERO) <= 0) {
                line.setLineStatus("cost_missing");
                line.setRiskFlags(appendFlag(line.getRiskFlags(), "COST_MISSING"));
                line.setCostSource("missing");
                line.setPricingExplanation("Cost is missing. Formal output and sales order conversion are blocked.");
                risk = "danger";
            } else {
                PriceDecision decision = calculatePriceDecision(quote, line, cost, strategy, targetMargin, strategyVersionId);
                line.setCostPrice(cost);
                line.setCostSource(costDecision.source());
                line.setUnitPrice(decision.unitPrice());
                line.setMarginRate(marginRate(decision.unitPrice(), cost));
                line.setPricingStrategy(strategy);
                line.setStrategyVersionId(strategyVersionId);
                line.setStrategyRuleId(decision.rule() == null ? null : decision.rule().getId());
                line.setPricingExplanation(priceExplanation(strategy, cost, decision.unitPrice(), decision.margin(), line.getQuantity(), decision.rule()));
                line.setLineStatus(line.getMarginRate().compareTo(decision.margin().subtract(new BigDecimal("5"))) < 0 ? "low_margin" : "priced");
                line.setRiskFlags("low_margin".equals(line.getLineStatus()) ? appendFlag(null, "LOW_MARGIN") : null);
                risk = "low_margin".equals(line.getLineStatus()) ? "warning" : "normal";
            }
            updateLineAmount(line);
            ErpQuotePriceSnapshot snapshot = createPriceSnapshot(quoteId, line, strategyVersionId, risk, "formal");
            line.setPriceSnapshotId(snapshot.getId());
            lineMapper.updateById(line);
            writePriceLog(quoteId, line.getId(), strategy, before, line, risk);
        }
        quote.setCurrentStep("price");
        quote.setQuoteStatus("priced");
        quoteMapper.updateById(quote);
        recalculateTotals(quoteId);
        validateQuote(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview validateQuote(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        List<String> risks = new ArrayList<>();
        String riskLevel = "normal";
        boolean blocker = false;
        if (quote.getValidUntil() != null && quote.getValidUntil().isBefore(LocalDate.now())) {
            risks.add("Quote expired");
            blocker = true;
            riskLevel = "danger";
        }
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            if ("unmatched".equals(line.getMatchStatus()) || "need_product".equals(line.getLineStatus())) {
                risks.add("Unmatched product exists");
                blocker = true;
                riskLevel = "danger";
            }
            if (line.getCostPrice() == null || line.getCostPrice().compareTo(BigDecimal.ZERO) <= 0) {
                risks.add("Cost missing");
                blocker = true;
                riskLevel = "danger";
            }
            if ("low_margin".equals(line.getLineStatus())) {
                risks.add("Low margin line exists");
                if (!"danger".equals(riskLevel)) riskLevel = "warning";
            }
        }
        if (blocker && !List.of("sent", "exported").contains(quote.getQuoteStatus())) {
            quote.setQuoteStatus(risks.stream().anyMatch("Unmatched product exists"::equals) ? "need_product" : "need_price");
        }
        quote.setRiskLevel(riskLevel);
        quote.setRiskSummary(String.join("; ", risks.stream().distinct().toList()));
        quoteMapper.updateById(quote);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview submitApproval(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        List<ErpQuoteLine> lines = quoteLines(quoteId);
        if (lines.isEmpty()) throw new IllegalStateException("Quote has no lines");
        if (lines.stream().anyMatch(this::lineNeedsProductConfirmation)) {
            quote.setCurrentStep("confirm");
            quote.setQuoteStatus("need_product");
            quote.setRiskLevel("danger");
            quote.setRiskSummary("存在未确认商品，不能提交审批输出");
            quoteMapper.updateById(quote);
            throw new IllegalStateException("Please confirm all products before approval");
        }
        if (lines.stream().anyMatch(line -> line.getUnitPrice() == null || line.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0)) {
            quote.setCurrentStep("price");
            quote.setQuoteStatus("need_price");
            quote.setRiskLevel("danger");
            quote.setRiskSummary("存在未填写报价单价，不能提交审批输出");
            quoteMapper.updateById(quote);
            throw new IllegalStateException("Please confirm quantity and price before approval");
        }
        ensureDefaultApprovalPolicies();
        approvalMapper.delete(new LambdaQueryWrapper<ErpQuoteApproval>().eq(ErpQuoteApproval::getQuoteId, quoteId));
        boolean needApproval = false;
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            needApproval = createLineApprovals(quoteId, line) || needApproval;
        }
        quote.setQuoteStatus(needApproval ? "pending_approval" : "approved");
        quote.setCurrentStep(needApproval ? "approval" : "output");
        if (!needApproval) quote.setApprovedAt(LocalDateTime.now());
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "submit_approval", null, Map.of("needApproval", needApproval), body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview submitApproval(Long quoteId) {
        return submitApproval(quoteId, Map.of());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview approveQuote(Long quoteId, Map<String, Object> body) {
        requireAnyRole(body, "admin", "sales_manager");
        ErpQuote quote = requireQuote(quoteId);
        String approverName = text(body.get("approverName"), text(body.get("operatorName"), "sales_manager"));
        for (ErpQuoteApproval approval : quoteApprovals(quoteId)) {
            approval.setApprovalStatus("approved");
            approval.setApproverName(approverName);
            approval.setApprovedAt(LocalDateTime.now());
            approvalMapper.updateById(approval);
        }
        quote.setQuoteStatus("approved");
        quote.setCurrentStep("output");
        quote.setApprovedAt(LocalDateTime.now());
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "approve_quote", null, Map.of("approver", approverName), body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview exportQuote(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("approved", "sent", "accepted", "sales_order_draft", "converted").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Quote must be approved before formal output");
        }
        String format = text(body.get("format"), "xlsx").toLowerCase();
        String templateCode = text(body.get("templateCode"), defaultTemplateCode(format));
        if (!List.of("xlsx", "csv", "pptx", "pdf").contains(format)) throw new IllegalArgumentException("Supported formats: xlsx/csv/pptx/pdf");
        Path exportPath = exportQuoteFile(quote, format, templateCode);

        ErpQuoteFile file = new ErpQuoteFile();
        file.setQuoteId(quoteId);
        file.setOriginalName(quote.getQuoteNo() + "-V" + safeVersion(quote) + "-" + templateCode + "." + format);
        file.setStoragePath(exportPath.toString());
        file.setFileType(format);
        file.setFileSize(fileSize(exportPath));
        file.setFilePurpose("quote_output");
        file.setParseStatus("generated");
        fileMapper.insert(file);
        quote.setQuoteStatus("sent");
        quote.setCurrentStep("output");
        quote.setSentAt(LocalDateTime.now());
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "export_quote", null, file, body);
        return getQuoteOverview(quoteId);
    }

    public Resource downloadQuoteFile(Long quoteId, Long fileId) {
        ErpQuoteFile file = fileMapper.selectById(fileId);
        if (file == null || !Objects.equals(file.getQuoteId(), quoteId) || !StringUtils.hasText(file.getStoragePath())) {
            throw new IllegalArgumentException("File not found");
        }
        Path path = Path.of(file.getStoragePath()).normalize();
        if (!Files.exists(path)) throw new IllegalArgumentException("File missing on disk");
        return new FileSystemResource(path);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview acceptQuote(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("sent", "approved").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Only sent or approved quotes can be accepted");
        }
        validateQuote(quoteId);
        quote = requireQuote(quoteId);
        if ("danger".equals(quote.getRiskLevel())) throw new IllegalStateException("Blocking risks must be resolved before acceptance");

        ErpQuoteAcceptance acceptance = new ErpQuoteAcceptance();
        acceptance.setQuoteId(quoteId);
        acceptance.setQuoteVersion(safeVersion(quote));
        acceptance.setAcceptedBy(text(body.get("acceptedBy"), text(body.get("operatorName"), "customer")));
        acceptance.setAcceptanceChannel(text(body.get("acceptanceChannel"), "manual"));
        acceptance.setAttachmentPath(text(body.get("attachmentPath"), null));
        acceptance.setCustomerNote(text(body.get("customerNote"), null));
        acceptance.setAuditSnapshot(toJson(getQuoteOverview(quoteId)));
        acceptance.setAcceptedAt(LocalDateTime.now());
        acceptanceMapper.insert(acceptance);

        quote.setQuoteStatus("accepted");
        quote.setCurrentStep("accepted");
        quote.setAcceptedAt(acceptance.getAcceptedAt());
        quote.setAcceptedBy(acceptance.getAcceptedBy());
        quote.setVersionLocked(true);
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "accept_quote", null, acceptance, body);
        createSalesOrderDraft(quoteId, body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview uploadAcceptanceAttachment(Long quoteId, MultipartFile file, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("accepted", "sales_order_draft", "converted").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Quote must be accepted before uploading acceptance attachment");
        }
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Acceptance attachment is required");
        if (!FileConstant.isFileSizeAllowed(file.getSize())) throw new IllegalArgumentException("File must be within 10MB");
        String originalName = sanitizeFilename(file.getOriginalFilename());
        Path savedPath = saveFile(quoteId, "acceptance-" + originalName, file);
        ErpQuoteAcceptance latestAcceptance = latestAcceptance(quoteId);
        ErpQuoteAcceptanceAttachment attachment = new ErpQuoteAcceptanceAttachment();
        attachment.setQuoteId(quoteId);
        attachment.setAcceptanceId(latestAcceptance == null ? null : latestAcceptance.getId());
        attachment.setOriginalName(originalName);
        attachment.setStoragePath(savedPath.toString());
        attachment.setFileSize(file.getSize());
        attachment.setFileType(resolveFileType(extension(originalName)));
        attachment.setUploadedBy(text(body.get("operatorName"), text(body.get("uploadedBy"), "sales")));
        acceptanceAttachmentMapper.insert(attachment);
        writeAudit(quoteId, null, "upload_acceptance_attachment", null, attachment, body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview correctExtractedField(Long quoteId, Long fieldId, Map<String, Object> body) {
        ensureEditable(quoteId);
        ErpQuoteExtractedField field = extractedFieldMapper.selectById(fieldId);
        if (field == null || !Objects.equals(field.getQuoteId(), quoteId)) throw new IllegalArgumentException("Extracted field not found");
        String newValue = text(body.get("fieldValue"), field.getFieldValue());
        Object before = copy(field);
        ErpQuoteFieldCorrection correction = new ErpQuoteFieldCorrection();
        correction.setQuoteId(quoteId);
        correction.setLineId(field.getLineId());
        correction.setFieldId(fieldId);
        correction.setFieldName(field.getFieldName());
        correction.setBeforeValue(field.getFieldValue());
        correction.setAfterValue(newValue);
        correction.setCorrectionReason(text(body.get("correctionReason"), "manual_review"));
        correction.setCorrectedBy(text(body.get("operatorName"), "sales"));
        fieldCorrectionMapper.insert(correction);

        field.setOriginalValue(text(field.getOriginalValue(), field.getFieldValue()));
        field.setFieldValue(newValue);
        field.setReviewStatus(text(body.get("reviewStatus"), "confirmed"));
        field.setReviewedBy(correction.getCorrectedBy());
        field.setReviewedAt(LocalDateTime.now());
        extractedFieldMapper.updateById(field);
        applyReviewedFieldToLine(field);
        resolveReviewTasksForField(fieldId, correction.getCorrectedBy(), "field corrected");
        writeAudit(quoteId, field.getLineId(), "correct_extracted_field", before, field, body);
        recalculateTotals(quoteId);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview resolveReviewTask(Long quoteId, Long taskId, Map<String, Object> body) {
        ErpQuoteReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null || !Objects.equals(task.getQuoteId(), quoteId)) throw new IllegalArgumentException("Review task not found");
        Object before = copy(task);
        task.setTaskStatus(text(body.get("taskStatus"), "resolved"));
        task.setResolvedBy(text(body.get("operatorName"), "sales"));
        task.setResolutionNote(text(body.get("resolutionNote"), null));
        task.setResolvedAt(LocalDateTime.now());
        reviewTaskMapper.updateById(task);
        writeAudit(quoteId, null, "resolve_review_task", before, task, body);
        return getQuoteOverview(quoteId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteShareLink createShareLink(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("approved", "sent", "accepted").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Quote must be approved or sent before sharing with customer");
        }
        ErpQuoteShareLink link = new ErpQuoteShareLink();
        link.setQuoteId(quoteId);
        link.setQuoteVersion(safeVersion(quote));
        link.setAccessToken(UUID.randomUUID().toString().replace("-", ""));
        link.setLinkStatus("active");
        link.setCustomerEmail(text(body.get("customerEmail"), null));
        link.setCreatedBy(text(body.get("operatorName"), "sales"));
        link.setExpiresAt(LocalDateTime.now().plusDays(integer(body.get("validDays"), 7)));
        shareLinkMapper.insert(link);
        writeAudit(quoteId, null, "create_share_link", null, link, body);
        return link;
    }

    public QuoteCustomerPortalView getCustomerPortalView(String token) {
        ErpQuoteShareLink link = requireActiveShareLink(token);
        recordCustomerAction(link, "view", Map.of());
        ErpQuote quote = requireQuote(link.getQuoteId());
        return new QuoteCustomerPortalView(
                link,
                quote,
                quote.getCustomerId() == null ? null : customerMapper.selectById(quote.getCustomerId()),
                quoteLines(quote.getId()),
                quoteFiles(quote.getId()).stream().filter(file -> "quote_output".equals(file.getFilePurpose())).toList(),
                quoteCustomerActions(quote.getId())
        );
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteCustomerPortalView respondToShareLink(String token, String actionType, Map<String, Object> body) {
        ErpQuoteShareLink link = requireActiveShareLink(token);
        recordCustomerAction(link, actionType, body);
        if ("accept".equals(actionType)) {
            Map<String, Object> acceptBody = new LinkedHashMap<>(body);
            acceptBody.putIfAbsent("acceptedBy", text(body.get("customerName"), text(body.get("customerEmail"), "customer")));
            acceptBody.putIfAbsent("acceptanceChannel", "customer_link");
            acceptQuote(link.getQuoteId(), acceptBody);
        } else if ("reject".equals(actionType)) {
            ErpQuote quote = requireQuote(link.getQuoteId());
            quote.setQuoteStatus("rejected");
            quote.setRiskSummary(text(body.get("customerNote"), "Customer rejected quote from share link"));
            quoteMapper.updateById(quote);
            writeAudit(link.getQuoteId(), null, "customer_reject_quote", null, body, body);
        }
        return getCustomerPortalView(token);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteEsignRequest createEsignRequest(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("approved", "sent", "accepted").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Quote must be approved or sent before e-sign request");
        }
        ErpQuoteEsignRequest request = new ErpQuoteEsignRequest();
        request.setQuoteId(quoteId);
        request.setProvider(text(body.get("provider"), "manual-adapter"));
        request.setExternalRequestNo(text(body.get("externalRequestNo"), "ESIGN-" + nowNo()));
        request.setSignStatus(text(body.get("signStatus"), "created"));
        request.setSignUrl(text(body.get("signUrl"), null));
        request.setRequestPayload(toJson(body));
        request.setCreatedBy(text(body.get("operatorName"), "sales"));
        esignRequestMapper.insert(request);
        writeAudit(quoteId, null, "create_esign_request", null, request, body);
        return request;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ErpQuoteEsignCallback recordEsignCallback(Map<String, Object> body) {
        String provider = text(body.get("provider"), "manual-adapter");
        String externalRequestNo = text(body.get("externalRequestNo"), null);
        ErpQuoteEsignRequest request = null;
        if (StringUtils.hasText(externalRequestNo)) {
            request = esignRequestMapper.selectOne(new LambdaQueryWrapper<ErpQuoteEsignRequest>()
                    .eq(ErpQuoteEsignRequest::getExternalRequestNo, externalRequestNo)
                    .last("limit 1"));
        }
        String callbackStatus = text(body.get("callbackStatus"), text(body.get("signStatus"), "callback_received"));
        ErpQuoteEsignCallback callback = new ErpQuoteEsignCallback();
        callback.setEsignRequestId(request == null ? null : request.getId());
        callback.setQuoteId(request == null ? toLong(body.get("quoteId")) : request.getQuoteId());
        callback.setProvider(provider);
        callback.setCallbackStatus(callbackStatus);
        callback.setCallbackPayload(toJson(body));
        esignCallbackMapper.insert(callback);
        if (request != null) {
            request.setSignStatus(callbackStatus);
            if (List.of("completed", "signed").contains(callbackStatus)) request.setCompletedAt(LocalDateTime.now());
            esignRequestMapper.updateById(request);
            writeAudit(request.getQuoteId(), null, "esign_callback", null, callback, body);
        }
        return callback;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview copyQuoteVersion(Long quoteId, Map<String, Object> body) {
        ErpQuote source = requireQuote(quoteId);
        ErpQuote copy = objectMapper.convertValue(source, ErpQuote.class);
        copy.setId(null);
        copy.setQuoteNo("QT" + nowNo());
        copy.setQuoteTitle(text(body.get("quoteTitle"), source.getQuoteTitle() + " V" + (safeVersion(source) + 1)));
        copy.setQuoteVersion(safeVersion(source) + 1);
        copy.setParentQuoteId(source.getParentQuoteId() == null ? source.getId() : source.getParentQuoteId());
        copy.setVersionLocked(false);
        copy.setQuoteStatus("draft");
        copy.setCurrentStep("demand");
        copy.setAcceptedAt(null);
        copy.setAcceptedBy(null);
        copy.setApprovedAt(null);
        copy.setSentAt(null);
        copy.setDeleted(false);
        quoteMapper.insert(copy);
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            ErpQuoteLine newLine = objectMapper.convertValue(line, ErpQuoteLine.class);
            newLine.setId(null);
            newLine.setQuoteId(copy.getId());
            lineMapper.insert(newLine);
        }
        writeAudit(copy.getId(), null, "copy_quote_version", source, copy, body);
        return getQuoteOverview(copy.getId());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public SalesOrderOverview createSalesOrderDraft(Long quoteId, Map<String, Object> body) {
        ErpQuote quote = requireQuote(quoteId);
        ErpSalesOrder existingDraft = findActiveSalesOrderDraft(quoteId);
        if (existingDraft != null) {
            return getSalesOrderOverview(existingDraft.getId());
        }
        if (!"accepted".equals(quote.getQuoteStatus())) throw new IllegalStateException("Quote must be accepted before creating sales order draft");
        if (!Boolean.TRUE.equals(quote.getVersionLocked())) throw new IllegalStateException("Accepted quote version must be locked first");
        validateQuote(quoteId);
        quote = requireQuote(quoteId);
        if ("danger".equals(quote.getRiskLevel())) throw new IllegalStateException("Blocking risks prevent sales order draft");

        ErpSalesOrder order = new ErpSalesOrder();
        order.setSalesOrderNo("SO" + nowNo());
        order.setQuoteId(quoteId);
        order.setQuoteVersion(safeVersion(quote));
        order.setCustomerId(quote.getCustomerId());
        order.setCustomerName(quote.getCustomerName());
        order.setCurrency(quote.getCurrency());
        order.setTaxRate(quote.getTaxRate());
        order.setTotalAmount(quote.getTotalAmount());
        order.setPaymentTerms(quote.getPaymentTerms());
        order.setDeliveryTerms(quote.getDeliveryTerms());
        order.setOrderStatus("draft");
        order.setSourceFileIds(String.join(",", quoteFiles(quoteId).stream().map(f -> String.valueOf(f.getId())).toList()));
        order.setRemark(text(body.get("remark"), "Generated from accepted quote " + quote.getQuoteNo()));
        salesOrderMapper.insert(order);

        for (ErpQuoteLine line : quoteLines(quoteId)) {
            ErpSalesOrderLine orderLine = new ErpSalesOrderLine();
            orderLine.setSalesOrderId(order.getId());
            orderLine.setQuoteLineId(line.getId());
            orderLine.setLineNo(line.getLineNo());
            orderLine.setProductId(line.getProductId());
            orderLine.setProductCode(line.getProductCode());
            orderLine.setProductName(text(line.getProductName(), line.getCustomerItemDesc()));
            orderLine.setCustomerPartNo(line.getCustomerPartNo());
            orderLine.setSpecModel(line.getSpecModel());
            orderLine.setQuantity(line.getQuantity());
            orderLine.setUnit(line.getUnit());
            orderLine.setRequiredDeliveryDate(line.getRequiredDeliveryDate());
            orderLine.setUnitPrice(Objects.requireNonNullElse(line.getUnitPrice(), BigDecimal.ZERO));
            orderLine.setTaxRate(quote.getTaxRate());
            orderLine.setLineAmount(Objects.requireNonNullElse(line.getLineAmount(), BigDecimal.ZERO));
            orderLine.setRemark(line.getRemark());
            salesOrderLineMapper.insert(orderLine);
        }
        quote.setQuoteStatus("sales_order_draft");
        quote.setCurrentStep("sales_order_draft");
        quoteMapper.updateById(quote);
        writeAudit(quoteId, null, "create_sales_order_draft", null, order, body);
        return getSalesOrderOverview(order.getId());
    }

    public SalesOrderOverview getSalesOrderOverview(Long orderId) {
        ErpSalesOrder order = salesOrderMapper.selectById(orderId);
        if (order == null) throw new IllegalArgumentException("Sales order draft not found");
        List<ErpSalesOrderLine> lines = salesOrderLineMapper.selectList(new LambdaQueryWrapper<ErpSalesOrderLine>()
                .eq(ErpSalesOrderLine::getSalesOrderId, orderId)
                .orderByAsc(ErpSalesOrderLine::getLineNo));
        return new SalesOrderOverview(order, lines);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProformaInvoiceOverview createPiDraft(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        if (!List.of("accepted", "sent", "approved", "sales_order_draft").contains(quote.getQuoteStatus())) {
            throw new IllegalStateException("Quote must be approved or accepted before PI draft");
        }
        ErpProformaInvoice invoice = new ErpProformaInvoice();
        invoice.setPiNo("PI" + nowNo());
        invoice.setQuoteId(quoteId);
        invoice.setCustomerId(quote.getCustomerId());
        invoice.setCustomerName(quote.getCustomerName());
        invoice.setCurrency(quote.getCurrency());
        invoice.setTotalAmount(quote.getTotalAmount());
        invoice.setPiStatus("draft");
        invoiceMapper.insert(invoice);
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            ErpProformaInvoiceLine piLine = new ErpProformaInvoiceLine();
            piLine.setPiId(invoice.getId());
            piLine.setQuoteLineId(line.getId());
            piLine.setLineNo(line.getLineNo());
            piLine.setProductCode(line.getProductCode());
            piLine.setProductName(text(line.getProductName(), line.getCustomerItemDesc()));
            piLine.setQuantity(line.getQuantity());
            piLine.setUnit(line.getUnit());
            piLine.setUnitPrice(Objects.requireNonNullElse(line.getUnitPrice(), BigDecimal.ZERO));
            piLine.setLineAmount(Objects.requireNonNullElse(line.getLineAmount(), BigDecimal.ZERO));
            invoiceLineMapper.insert(piLine);
        }
        writeAudit(quoteId, null, "create_pi_draft", null, invoice, Map.of());
        return getPiOverview(invoice.getId());
    }

    public ProformaInvoiceOverview getPiOverview(Long piId) {
        ErpProformaInvoice invoice = invoiceMapper.selectById(piId);
        if (invoice == null) throw new IllegalArgumentException("PI draft not found");
        List<ErpProformaInvoiceLine> lines = invoiceLineMapper.selectList(new LambdaQueryWrapper<ErpProformaInvoiceLine>()
                .eq(ErpProformaInvoiceLine::getPiId, piId)
                .orderByAsc(ErpProformaInvoiceLine::getLineNo));
        return new ProformaInvoiceOverview(invoice, lines);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteAiChatResult chat(Long quoteId, Map<String, Object> body) {
        String message = text(body.get("message"), "");
        ErpQuote quote = requireQuote(quoteId);
        List<ErpQuoteAiAction> actions = new ArrayList<>();
        String lower = message.toLowerCase();
        String reply = "I can explain prices, recalculate margin, export files, accept quotes, and create sales order drafts.";
        if (lower.contains("why") || message.contains("为什么") || message.contains("解释")) {
            reply = explainQuote(quoteId);
        } else if (lower.contains("margin") || message.contains("毛利")) {
            actions.add(createAiAction(quoteId, "recalculate", "Recalculate target margin", Map.of("targetMargin", extractNumber(message, quote.getTargetMargin())), true, body));
            reply = "Prepared a recalculation action. Please confirm before changing quote prices.";
        } else if (lower.contains("pdf") || message.contains("PDF")) {
            actions.add(createAiAction(quoteId, "export_pdf", "Generate formal PDF quote", Map.of("format", "pdf"), true, body));
            reply = "Prepared a PDF export action.";
        } else if (lower.contains("ppt") || message.contains("PPT")) {
            actions.add(createAiAction(quoteId, "export_pptx", "Generate PPT quote proposal", Map.of("format", "pptx"), true, body));
            reply = "Prepared a PPT export action.";
        } else if (lower.contains("accept") || message.contains("接受")) {
            actions.add(createAiAction(quoteId, "accept_quote", "Mark customer acceptance", Map.of("acceptedBy", text(body.get("operatorName"), "customer")), true, body));
            reply = "Prepared a customer acceptance action.";
        } else if (lower.contains("sales order") || message.contains("销售订单")) {
            actions.add(createAiAction(quoteId, "sales_order_draft", "Create sales order draft", Map.of(), true, body));
            reply = "Prepared a sales order draft action.";
        }
        return new QuoteAiChatResult(reply, !actions.isEmpty(), actions, getQuoteOverview(quoteId));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public QuoteOverview executeAiAction(Long actionId, Map<String, Object> body) {
        ErpQuoteAiAction action = aiActionMapper.selectById(actionId);
        if (action == null) throw new IllegalArgumentException("AI action not found");
        Map<String, Object> payload = readMap(action.getActionPayload());
        switch (action.getActionType()) {
            case "recalculate" -> calculatePrice(action.getQuoteId(), payload);
            case "export_pdf" -> exportQuote(action.getQuoteId(), payload);
            case "export_pptx" -> exportQuote(action.getQuoteId(), payload);
            case "accept_quote" -> acceptQuote(action.getQuoteId(), payload);
            case "sales_order_draft" -> createSalesOrderDraft(action.getQuoteId(), payload);
            default -> throw new IllegalArgumentException("Unsupported AI action");
        }
        action.setActionStatus("succeeded");
        action.setExecutedAt(LocalDateTime.now());
        action.setOperatorName(text(body.get("operatorName"), action.getOperatorName()));
        aiActionMapper.updateById(action);
        writeAudit(action.getQuoteId(), null, "execute_ai_action", null, action, body);
        return getQuoteOverview(action.getQuoteId());
    }

    private Path exportQuoteFile(ErpQuote quote, String format, String templateCode) {
        try {
            Path exportDir = Path.of(FileConstant.OUTPUT_DIR, "erp-quote", quote.getQuoteNo());
            Files.createDirectories(exportDir);
            Path exportPath = exportDir.resolve(quote.getQuoteNo() + "-V" + safeVersion(quote) + "-" + templateCode + "." + format);
            List<ErpQuoteLine> lines = quoteLines(quote.getId());
            switch (format) {
                case "csv" -> writeQuoteCsv(quote, lines, exportPath);
                case "pptx" -> writeQuotePptx(quote, lines, exportPath, templateCode);
                case "pdf" -> writeQuotePdf(quote, lines, exportPath, templateCode);
                default -> writeQuoteXlsx(quote, lines, exportPath);
            }
            return exportPath;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to generate quote file: " + e.getMessage(), e);
        }
    }

    private void writeQuoteCsv(ErpQuote quote, List<ErpQuoteLine> lines, Path exportPath) throws IOException {
        List<String> output = new ArrayList<>();
        output.add("Quote No,Version,Customer,Currency,Tax Rate,Valid Until,Total");
        output.add(csv(quote.getQuoteNo(), String.valueOf(safeVersion(quote)), quote.getCustomerName(), quote.getCurrency(), String.valueOf(quote.getTaxRate()), String.valueOf(quote.getValidUntil()), String.valueOf(quote.getTotalAmount())));
        output.add("");
        output.add("Line,Customer Demand,Product Code,Product Name,Qty,Unit,Unit Price,Amount,Margin,Reason");
        for (ErpQuoteLine line : lines) {
            output.add(csv(String.valueOf(line.getLineNo()), line.getCustomerItemDesc(), line.getProductCode(), text(line.getProductName(), line.getCustomerItemDesc()), String.valueOf(line.getQuantity()), line.getUnit(), String.valueOf(line.getUnitPrice()), String.valueOf(line.getLineAmount()), String.valueOf(line.getMarginRate()), line.getPricingExplanation()));
        }
        Files.write(exportPath, output, StandardCharsets.UTF_8);
    }

    private void writeQuoteXlsx(ErpQuote quote, List<ErpQuoteLine> lines, Path exportPath) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); OutputStream outputStream = Files.newOutputStream(exportPath)) {
            Sheet sheet = workbook.createSheet("Quote");
            Row title = sheet.createRow(0);
            title.createCell(0).setCellValue("Quote No");
            title.createCell(1).setCellValue(quote.getQuoteNo());
            title.createCell(2).setCellValue("Version");
            title.createCell(3).setCellValue(safeVersion(quote));
            title.createCell(4).setCellValue("Total");
            title.createCell(5).setCellValue(number(quote.getTotalAmount()));
            Row header = sheet.createRow(2);
            String[] headers = {"Line", "Demand", "Product Code", "Product Name", "Qty", "Unit", "Unit Price", "Amount", "Margin", "Reason"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int rowIndex = 3;
            for (ErpQuoteLine line : lines) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(Objects.requireNonNullElse(line.getLineNo(), 0));
                row.createCell(1).setCellValue(line.getCustomerItemDesc());
                row.createCell(2).setCellValue(text(line.getProductCode(), ""));
                row.createCell(3).setCellValue(text(line.getProductName(), line.getCustomerItemDesc()));
                row.createCell(4).setCellValue(number(line.getQuantity()));
                row.createCell(5).setCellValue(text(line.getUnit(), ""));
                row.createCell(6).setCellValue(number(line.getUnitPrice()));
                row.createCell(7).setCellValue(number(line.getLineAmount()));
                row.createCell(8).setCellValue(number(line.getMarginRate()));
                row.createCell(9).setCellValue(text(line.getPricingExplanation(), ""));
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            workbook.write(outputStream);
        }
    }

    private void writeQuotePptx(ErpQuote quote, List<ErpQuoteLine> lines, Path exportPath, String templateCode) throws IOException {
        try (XMLSlideShow slideShow = new XMLSlideShow(); OutputStream outputStream = Files.newOutputStream(exportPath)) {
            XSLFSlide cover = slideShow.createSlide();
            addText(cover, 40, 40, 620, 60, "Quote Proposal " + quote.getQuoteNo(), 28, true);
            addText(cover, 40, 115, 620, 120, "Customer: " + text(quote.getCustomerName(), "-") + "\nTemplate: " + templateCode + "\nTotal: " + quote.getCurrency() + " " + quote.getTotalAmount(), 16, false);
            XSLFSlide detail = slideShow.createSlide();
            addText(detail, 40, 40, 620, 50, "Recommended Products and Quote", 24, true);
            StringBuilder sb = new StringBuilder();
            for (ErpQuoteLine line : lines.stream().limit(8).toList()) {
                sb.append(line.getLineNo()).append(". ").append(text(line.getProductName(), line.getCustomerItemDesc()))
                        .append(" / ").append(line.getQuantity()).append(text(line.getUnit(), ""))
                        .append(" / ").append(line.getUnitPrice()).append('\n');
            }
            addText(detail, 40, 110, 620, 330, sb.toString(), 14, false);
            slideShow.write(outputStream);
        }
    }

    private void writeQuotePdf(ErpQuote quote, List<ErpQuoteLine> lines, Path exportPath, String templateCode) throws IOException {
        try (PdfWriter writer = new PdfWriter(Files.newOutputStream(exportPath));
             PdfDocument pdfDocument = new PdfDocument(writer);
             Document document = new Document(pdfDocument)) {
            document.add(new Paragraph("Formal Quote " + quote.getQuoteNo() + " V" + safeVersion(quote)).setFontSize(18));
            document.add(new Paragraph("Template: " + templateCode));
            document.add(new Paragraph("Customer: " + text(quote.getCustomerName(), "-")));
            document.add(new Paragraph("Currency: " + quote.getCurrency() + "    Total: " + quote.getTotalAmount()));
            document.add(new Paragraph("Valid Until: " + quote.getValidUntil() + "    Payment: " + text(quote.getPaymentTerms(), "-")));
            Table table = new Table(6);
            table.addHeaderCell("No.");
            table.addHeaderCell("Item");
            table.addHeaderCell("Qty");
            table.addHeaderCell("Unit");
            table.addHeaderCell("Price");
            table.addHeaderCell("Amount");
            for (ErpQuoteLine line : lines) {
                table.addCell(String.valueOf(line.getLineNo()));
                table.addCell(text(line.getProductName(), line.getCustomerItemDesc()));
                table.addCell(String.valueOf(line.getQuantity()));
                table.addCell(text(line.getUnit(), ""));
                table.addCell(String.valueOf(line.getUnitPrice()));
                table.addCell(String.valueOf(line.getLineAmount()));
            }
            document.add(table);
            document.add(new Paragraph("Authorized signature / company seal: ____________________"));
        }
    }

    private ParsedDocument parseDemandFile(Path path, String fileType) {
        try {
            return switch (fileType) {
                case "csv" -> parsed("csv", "parsed", extractPlainText(path), parseCsv(path), false, null);
                case "excel" -> parsed("excel-poi", "parsed", extractExcelText(path), parseExcel(path), false, null);
                case "ppt" -> {
                    String text = extractPptText(path);
                    yield parsed("poi-pptx", "parsed", text, parseTextDemand(text), false, null);
                }
                case "pdf" -> {
                    String text = extractPdfText(path);
                    yield parsed("pdfbox", StringUtils.hasText(text) ? "parsed" : "parse_empty", text, parseTextDemand(text), false, null);
                }
                case "image" -> parseImageWithOcr(path);
                default -> parsed("unsupported", "parse_empty", "", List.of(), false, "Unsupported RFQ file type");
            };
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to parse RFQ file: " + e.getMessage(), e);
        }
    }

    private List<ParsedDemandLine> parseExcel(Path path) throws IOException {
        List<ParsedDemandLine> result = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(path.toFile())) {
            DataFormatter formatter = new DataFormatter();
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            Map<String, Integer> headers = new LinkedHashMap<>();
            if (headerRow != null) {
                for (int i = headerRow.getFirstCellNum(); i < headerRow.getLastCellNum(); i++) {
                    headers.put(normalizeHeader(formatter.formatCellValue(headerRow.getCell(i))), i);
                }
            }
            int descIndex = firstHeaderIndex(headers, 0, "customeritemdesc", "customeritemdescription", "customerdesc", "description", "itemdesc", "productname");
            int qtyIndex = firstHeaderIndex(headers, 1, "quantity", "qty", "数量");
            int unitIndex = firstHeaderIndex(headers, 2, "unit", "uom", "单位");
            int partIndex = firstHeaderIndex(headers, 3, "customerpartno", "customerpartnumber", "partno", "客户料号");
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String desc = formatter.formatCellValue(row.getCell(descIndex)).trim();
                if (!StringUtils.hasText(desc)) continue;
                result.add(new ParsedDemandLine(
                        desc,
                        decimal(formatter.formatCellValue(row.getCell(qtyIndex)), BigDecimal.ONE),
                        text(formatter.formatCellValue(row.getCell(unitIndex)), "PCS"),
                        text(formatter.formatCellValue(row.getCell(partIndex)), null),
                        i + 1
                ));
            }
        }
        return result;
    }

    private List<ParsedDemandLine> parseCsv(Path path) throws IOException {
        List<ParsedDemandLine> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(path), StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            int sourceLine = 1;
            Map<String, Integer> headers = new LinkedHashMap<>();
            int descIndex = 0;
            int qtyIndex = 1;
            int unitIndex = 2;
            int partIndex = 3;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    String[] headerParts = splitCsv(line);
                    for (int i = 0; i < headerParts.length; i++) {
                        headers.put(normalizeHeader(headerParts[i]), i);
                    }
                    descIndex = firstHeaderIndex(headers, 0, "customeritemdesc", "customeritemdescription", "customerdesc", "description", "itemdesc", "productname");
                    qtyIndex = firstHeaderIndex(headers, 1, "quantity", "qty", "数量");
                    unitIndex = firstHeaderIndex(headers, 2, "unit", "uom", "单位");
                    partIndex = firstHeaderIndex(headers, 3, "customerpartno", "customerpartnumber", "partno", "客户料号");
                    header = false;
                    continue;
                }
                String[] parts = splitCsv(line);
                String desc = csvValue(parts, descIndex);
                if (!StringUtils.hasText(desc)) continue;
                result.add(new ParsedDemandLine(
                        desc,
                        decimal(csvValue(parts, qtyIndex), BigDecimal.ONE),
                        text(csvValue(parts, unitIndex), "PCS"),
                        text(csvValue(parts, partIndex), null),
                        sourceLine++
                ));
            }
        }
        return result;
    }

    private String csvValue(String[] parts, int index) {
        return index >= 0 && index < parts.length ? parts[index].trim() : "";
    }

    private String normalizeHeader(String value) {
        return text(value, "").replace("\uFEFF", "").replaceAll("[\\s_\\-./]", "").toLowerCase();
    }

    private int firstHeaderIndex(Map<String, Integer> headers, int fallback, String... names) {
        for (String name : names) {
            Integer index = headers.get(normalizeHeader(name));
            if (index != null) return index;
        }
        return fallback;
    }

    private String extractPptText(Path path) throws IOException {
        StringBuilder text = new StringBuilder();
        try (XMLSlideShow slideShow = new XMLSlideShow(Files.newInputStream(path))) {
            for (XSLFSlide slide : slideShow.getSlides()) {
                for (XSLFShape shape : slide.getShapes()) {
                    appendPptShapeText(text, shape);
                }
            }
        }
        return text.toString();
    }

    private List<ParsedDemandLine> parseTextDemand(String text) {
        List<ParsedDemandLine> demands = new ArrayList<>();
        int lineNo = 1;
        for (String line : text.split("\\R")) {
            if (!StringUtils.hasText(line)) continue;
            String normalized = line.trim().replace('，', ',').replace('；', ',').replace('\t', ',');
            String[] parts = normalized.split(",");
            BigDecimal qty = parts.length > 1 ? decimal(parts[1], null) : findFirstNumber(normalized);
            if (qty == null && parts.length < 2) continue;
            demands.add(new ParsedDemandLine(parts[0].trim(), qty == null ? BigDecimal.ONE : qty, parts.length > 2 ? text(parts[2], "PCS") : "PCS", parts.length > 3 ? text(parts[3], null) : null, lineNo++));
        }
        return demands;
    }

    private String extractPlainText(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private String extractExcelText(Path path) throws IOException {
        StringBuilder text = new StringBuilder();
        try (Workbook workbook = WorkbookFactory.create(path.toFile())) {
            DataFormatter formatter = new DataFormatter();
            for (Sheet sheet : workbook) {
                for (Row row : sheet) {
                    List<String> cells = new ArrayList<>();
                    row.forEach(cell -> cells.add(formatter.formatCellValue(cell)));
                    if (!cells.isEmpty()) text.append(String.join(",", cells)).append('\n');
                }
            }
        }
        return text.toString();
    }

    private String extractPdfText(Path path) throws IOException {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private ParsedDocument parseImageWithOcr(Path path) {
        if (!StringUtils.hasText(ocrCommand)) {
            return parsed("ocr-adapter", "ocr_required", "", List.of(), true,
                    "OCR engine is not configured. Set erp.quote.ocr.command to a local OCR command and re-upload, or enter RFQ lines manually.");
        }
        try {
            Process process = new ProcessBuilder(ocrCommand, path.toString()).redirectErrorStream(true).start();
            String output;
            try (InputStream stream = process.getInputStream()) {
                output = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                return parsed("ocr-adapter", "ocr_failed", output, List.of(), true, "OCR command exited with code " + exitCode);
            }
            return parsed("ocr-adapter", "ocr_parsed", output, parseTextDemand(output), false, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return parsed("ocr-adapter", "ocr_failed", "", List.of(), true, "OCR command was interrupted");
        } catch (IOException e) {
            return parsed("ocr-adapter", "ocr_failed", "", List.of(), true, e.getMessage());
        }
    }

    private void appendPptShapeText(StringBuilder text, XSLFShape shape) {
        if (shape instanceof XSLFTextShape textShape && StringUtils.hasText(textShape.getText())) {
            text.append(textShape.getText()).append('\n');
        } else if (shape instanceof XSLFTable table) {
            for (XSLFTableRow row : table.getRows()) {
                List<String> cells = new ArrayList<>();
                for (XSLFTableCell cell : row.getCells()) {
                    cells.add(cell.getText());
                }
                text.append(String.join(",", cells)).append('\n');
            }
        } else if (shape instanceof XSLFGroupShape groupShape) {
            for (XSLFShape child : groupShape.getShapes()) {
                appendPptShapeText(text, child);
            }
        } else if (shape instanceof XSLFPictureShape pictureShape) {
            text.append("[PPT_IMAGE:")
                    .append(pictureShape.getPictureData() == null ? "unknown" : pictureShape.getPictureData().getFileName())
                    .append("]\n");
        }
    }

    private ParsedDocument parsed(String parserName, String status, String extractedText, List<ParsedDemandLine> demands, boolean ocrRequired, String errorMessage) {
        return new ParsedDocument(parserName, status, extractedText == null ? "" : extractedText, demands, ocrRequired, errorMessage);
    }

    private ErpQuoteParseJob createParseJob(Long quoteId, ErpQuoteSourceDocument sourceDocument, ErpQuoteFile quoteFile, Map<String, Object> body) {
        ErpQuoteParseJob job = new ErpQuoteParseJob();
        job.setQuoteId(quoteId);
        job.setSourceDocumentId(sourceDocument.getId());
        job.setFileId(quoteFile == null ? null : quoteFile.getId());
        job.setJobType("rfq_parse");
        job.setJobStatus(sourceDocument.getParseStatus());
        job.setEngineType(sourceDocument.getOcrRequired() != null && sourceDocument.getOcrRequired() ? "ocr" : "parser");
        job.setEngineName(sourceDocument.getParserName());
        job.setConfidenceSummary(parseConfidenceSummary(sourceDocument));
        job.setErrorMessage(sourceDocument.getParseError());
        job.setCreatedBy(text(body.get("operatorName"), "system"));
        job.setStartedAt(sourceDocument.getCreatedAt());
        job.setFinishedAt(LocalDateTime.now());
        parseJobMapper.insert(job);
        return job;
    }

    private void createExtractedFieldsAndReviewTasks(Long quoteId, ErpQuoteSourceDocument sourceDocument, ErpQuoteParseJob parseJob,
                                                     List<ErpQuoteLine> lines, List<ParsedDemandLine> demands) {
        for (int i = 0; i < lines.size(); i++) {
            ErpQuoteLine line = lines.get(i);
            ParsedDemandLine demand = i < demands.size() ? demands.get(i) : null;
            BigDecimal confidence = defaultParseConfidence(sourceDocument);
            createExtractedField(quoteId, line.getId(), sourceDocument, parseJob, "customerItemDesc", "客户需求", line.getCustomerItemDesc(), demand, confidence);
            createExtractedField(quoteId, line.getId(), sourceDocument, parseJob, "quantity", "数量", String.valueOf(line.getQuantity()), demand, confidence);
            createExtractedField(quoteId, line.getId(), sourceDocument, parseJob, "unit", "单位", line.getUnit(), demand, confidence);
            if (StringUtils.hasText(line.getCustomerPartNo())) {
                createExtractedField(quoteId, line.getId(), sourceDocument, parseJob, "customerPartNo", "客户料号", line.getCustomerPartNo(), demand, confidence);
            }
            if (confidence.compareTo(new BigDecimal("85")) < 0) {
                createParseReviewTask(quoteId, sourceDocument == null ? null : sourceDocument.getId(), null,
                        "low_confidence_field", "低置信度字段复核",
                        "Line " + line.getLineNo() + " was parsed with confidence " + confidence + "%", "normal");
            }
        }
    }

    private void createExtractedField(Long quoteId, Long lineId, ErpQuoteSourceDocument sourceDocument, ErpQuoteParseJob parseJob,
                                      String fieldName, String fieldLabel, String fieldValue, ParsedDemandLine demand, BigDecimal confidence) {
        ErpQuoteExtractedField field = new ErpQuoteExtractedField();
        field.setQuoteId(quoteId);
        field.setLineId(lineId);
        field.setSourceDocumentId(sourceDocument == null ? null : sourceDocument.getId());
        field.setParseJobId(parseJob == null ? null : parseJob.getId());
        field.setFieldName(fieldName);
        field.setFieldLabel(fieldLabel);
        field.setFieldValue(fieldValue);
        field.setOriginalValue(fieldValue);
        field.setSourcePage(demand == null ? null : String.valueOf(demand.sourceLineNo()));
        field.setSourceSnippet(demand == null ? fieldValue : demand.description());
        field.setConfidence(confidence);
        field.setReviewStatus(confidence.compareTo(new BigDecimal("85")) < 0 ? "pending" : "confirmed");
        extractedFieldMapper.insert(field);
        if ("pending".equals(field.getReviewStatus())) {
            createParseReviewTask(quoteId, field.getSourceDocumentId(), field.getId(), "field_review",
                    fieldLabel + " 需要复核", "Field confidence is " + confidence + "%", "normal");
        }
    }

    private ErpQuoteReviewTask createParseReviewTask(Long quoteId, Long sourceDocumentId, Long fieldId,
                                                     String taskType, String title, String reason, String priority) {
        ErpQuoteReviewTask task = new ErpQuoteReviewTask();
        task.setQuoteId(quoteId);
        task.setSourceDocumentId(sourceDocumentId);
        task.setFieldId(fieldId);
        task.setTaskType(taskType);
        task.setTaskStatus("pending");
        task.setPriority(priority);
        task.setTitle(title);
        task.setReason(reason);
        task.setAssignedRole("sales");
        reviewTaskMapper.insert(task);
        return task;
    }

    private String parseConfidenceSummary(ErpQuoteSourceDocument sourceDocument) {
        if (sourceDocument == null) return "No source document";
        if (Boolean.TRUE.equals(sourceDocument.getOcrRequired())) return "OCR required before reliable extraction";
        if ("parsed".equals(sourceDocument.getParseStatus()) || "ocr_parsed".equals(sourceDocument.getParseStatus())) return "Structured fields were extracted and recorded for review";
        return text(sourceDocument.getParseError(), "No reliable demand line was extracted");
    }

    private BigDecimal defaultParseConfidence(ErpQuoteSourceDocument sourceDocument) {
        if (sourceDocument == null) return new BigDecimal("88");
        if ("ocr_parsed".equals(sourceDocument.getParseStatus())) return new BigDecimal("78");
        if ("parsed".equals(sourceDocument.getParseStatus())) return new BigDecimal("92");
        return new BigDecimal("55");
    }

    private void applyReviewedFieldToLine(ErpQuoteExtractedField field) {
        if (field.getLineId() == null) return;
        ErpQuoteLine line = lineMapper.selectById(field.getLineId());
        if (line == null) return;
        switch (field.getFieldName()) {
            case "customerItemDesc" -> line.setCustomerItemDesc(text(field.getFieldValue(), line.getCustomerItemDesc()));
            case "customerPartNo" -> line.setCustomerPartNo(text(field.getFieldValue(), line.getCustomerPartNo()));
            case "quantity" -> line.setQuantity(decimal(field.getFieldValue(), line.getQuantity()));
            case "unit" -> line.setUnit(text(field.getFieldValue(), line.getUnit()));
            case "costPrice" -> {
                line.setCostPrice(decimal(field.getFieldValue(), line.getCostPrice()));
                line.setCostSource("manual_review");
            }
            default -> {
                return;
            }
        }
        updateLineAmount(line);
        lineMapper.updateById(line);
    }

    private void resolveReviewTasksForField(Long fieldId, String operatorName, String note) {
        reviewTaskMapper.selectList(new LambdaQueryWrapper<ErpQuoteReviewTask>()
                        .eq(ErpQuoteReviewTask::getFieldId, fieldId)
                        .eq(ErpQuoteReviewTask::getTaskStatus, "pending"))
                .forEach(task -> {
                    task.setTaskStatus("resolved");
                    task.setResolvedBy(operatorName);
                    task.setResolutionNote(note);
                    task.setResolvedAt(LocalDateTime.now());
                    reviewTaskMapper.updateById(task);
                });
    }

    private void fillLine(ErpQuoteLine line, Map<String, Object> body, boolean initial) {
        line.setCustomerItemDesc(text(body.get("customerItemDesc"), initial ? text(body.get("productName"), "Unnamed item") : line.getCustomerItemDesc()));
        line.setCustomerPartNo(text(body.get("customerPartNo"), initial ? null : line.getCustomerPartNo()));
        line.setQuantity(decimal(body.get("quantity"), initial ? BigDecimal.ONE : line.getQuantity()));
        line.setUnit(text(body.get("unit"), initial ? "PCS" : line.getUnit()));
        line.setCostPrice(decimal(body.get("costPrice"), initial ? null : line.getCostPrice()));
        line.setUnitPrice(decimal(body.get("unitPrice"), initial ? null : line.getUnitPrice()));
        line.setDiscountRate(decimal(body.get("discountRate"), initial ? BigDecimal.ZERO : line.getDiscountRate()));
        line.setRemark(text(body.get("remark"), initial ? null : line.getRemark()));
        if (initial) {
            line.setLineAmount(BigDecimal.ZERO);
            line.setMatchStatus("unmatched");
            line.setLineStatus("draft");
        }
    }

    private List<ErpQuoteLine> appendDemandLines(Long quoteId, List<ParsedDemandLine> demands) {
        int lineNo = nextLineNo(quoteId);
        List<ErpQuoteLine> insertedLines = new ArrayList<>();
        for (ParsedDemandLine demand : demands) {
            ErpQuoteLine line = new ErpQuoteLine();
            line.setQuoteId(quoteId);
            line.setLineNo(lineNo++);
            line.setCustomerItemDesc(demand.description());
            line.setCustomerPartNo(demand.customerPartNo());
            line.setQuantity(demand.quantity());
            line.setUnit(demand.unit());
            line.setLineAmount(BigDecimal.ZERO);
            line.setMatchStatus("unmatched");
            line.setLineStatus("draft");
            lineMapper.insert(line);
            insertedLines.add(line);
        }
        return insertedLines;
    }

    private List<ErpQuoteMatchCandidate> rebuildMatchCandidates(Long quoteId, ErpQuoteLine line) {
        matchCandidateMapper.delete(new LambdaQueryWrapper<ErpQuoteMatchCandidate>().eq(ErpQuoteMatchCandidate::getLineId, line.getId()));
        List<ProductCandidate> candidates = findProductCandidates(line);
        List<ErpQuoteMatchCandidate> saved = new ArrayList<>();
        for (ProductCandidate item : candidates.stream().sorted(Comparator.comparing(ProductCandidate::score).reversed()).limit(5).toList()) {
            Product product = item.product();
            ErpQuoteMatchCandidate candidate = new ErpQuoteMatchCandidate();
            candidate.setQuoteId(quoteId);
            candidate.setLineId(line.getId());
            candidate.setProductId(product.getId());
            candidate.setProductCode(product.getProductCode());
            candidate.setProductName(product.getProductName());
            candidate.setSpecModel(product.getSpecModel());
            candidate.setScore(item.score());
            candidate.setMatchSource(item.source());
            candidate.setMatchReason(item.reason());
            candidate.setSelected(false);
            matchCandidateMapper.insert(candidate);
            saved.add(candidate);
        }
        return saved;
    }

    private List<ProductCandidate> findProductCandidates(ErpQuoteLine line) {
        LinkedHashMap<Long, ProductCandidate> candidates = new LinkedHashMap<>();
        if (StringUtils.hasText(line.getCustomerPartNo())) {
            productMapper.selectList(new LambdaQueryWrapper<Product>()
                            .eq(Product::getDeleted, false)
                            .eq(Product::getCustomerPartNo, line.getCustomerPartNo())
                            .last("limit 5"))
                    .forEach(product -> putCandidate(candidates, product, new BigDecimal("98"), "customer_part_no", "客户料号精确匹配"));
            productMapper.selectList(new LambdaQueryWrapper<Product>()
                            .eq(Product::getDeleted, false)
                            .eq(Product::getProductCode, line.getCustomerPartNo())
                            .last("limit 5"))
                    .forEach(product -> putCandidate(candidates, product, new BigDecimal("92"), "product_code", "客户料号与商品编码匹配"));
        }
        if (StringUtils.hasText(line.getCustomerItemDesc())) {
            String keyword = line.getCustomerItemDesc().trim();
            productMapper.selectList(new LambdaQueryWrapper<Product>()
                            .eq(Product::getDeleted, false)
                            .like(Product::getProductName, keyword)
                            .last("limit 5"))
                    .forEach(product -> putCandidate(candidates, product, new BigDecimal("84"), "product_name", "商品名称包含客户描述"));
            productMapper.selectList(new LambdaQueryWrapper<Product>()
                            .eq(Product::getDeleted, false)
                            .like(Product::getSpecModel, keyword)
                            .last("limit 5"))
                    .forEach(product -> putCandidate(candidates, product, new BigDecimal("76"), "spec_model", "规格型号包含客户描述"));
            for (String token : keyword.split("[,，\\s/]+")) {
                if (token.length() < 2) continue;
                productMapper.selectList(new LambdaQueryWrapper<Product>()
                                .eq(Product::getDeleted, false)
                                .and(w -> w.like(Product::getProductName, token).or().like(Product::getSpecModel, token))
                                .last("limit 5"))
                        .forEach(product -> putCandidate(candidates, product, new BigDecimal("68"), "keyword", "关键词命中：" + token));
            }
        }
        return new ArrayList<>(candidates.values());
    }

    private void putCandidate(Map<Long, ProductCandidate> candidates, Product product, BigDecimal score, String source, String reason) {
        if (product == null || product.getId() == null) return;
        ProductCandidate existing = candidates.get(product.getId());
        if (existing == null || existing.score().compareTo(score) < 0) {
            candidates.put(product.getId(), new ProductCandidate(product, score, source, reason));
        }
    }

    private void applyProduct(ErpQuoteLine line, Product product) {
        line.setProductId(product.getId());
        line.setProductCode(product.getProductCode());
        line.setProductName(product.getProductName());
        line.setSpecModel(product.getSpecModel());
        if (!StringUtils.hasText(line.getUnit())) line.setUnit(product.getUnit());
        if (line.getCostPrice() == null) line.setCostPrice(product.getCostPrice() == null ? product.getPurchasePrice() : product.getCostPrice());
    }

    private BigDecimal resolveCost(ErpQuoteLine line) {
        return resolveCostDecision(line).cost();
    }

    private CostDecision resolveCostDecision(ErpQuoteLine line) {
        if (line.getCostPrice() != null) return new CostDecision(line.getCostPrice(), text(line.getCostSource(), "line_cost"));
        if (line.getProductId() == null) return new CostDecision(null, "missing_product");
        Product product = productMapper.selectById(line.getProductId());
        if (product == null) return new CostDecision(null, "missing_product");
        BigDecimal cost;
        String source;
        if (product.getCostPrice() != null) {
            cost = product.getCostPrice();
            source = "product_standard_cost";
        } else if (product.getPurchasePrice() != null) {
            cost = product.getPurchasePrice();
            source = "latest_purchase_price";
        } else {
            cost = null;
            source = "missing";
        }
        line.setCostPrice(cost);
        line.setCostSource(source);
        return new CostDecision(cost, source);
    }

    private void recalculateTotals(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal marginSum = BigDecimal.ZERO;
        int pricedLines = 0;
        for (ErpQuoteLine line : quoteLines(quoteId)) {
            updateLineAmount(line);
            lineMapper.updateById(line);
            totalAmount = totalAmount.add(Objects.requireNonNullElse(line.getLineAmount(), BigDecimal.ZERO));
            if (line.getCostPrice() != null && line.getQuantity() != null) totalCost = totalCost.add(line.getCostPrice().multiply(line.getQuantity()));
            if (line.getMarginRate() != null) {
                marginSum = marginSum.add(line.getMarginRate());
                pricedLines++;
            }
        }
        quote.setTotalAmount(scale(totalAmount));
        quote.setTotalCost(scale(totalCost));
        quote.setAvgMarginRate(pricedLines == 0 ? BigDecimal.ZERO : scale(marginSum.divide(new BigDecimal(pricedLines), 4, RoundingMode.HALF_UP)));
        quoteMapper.updateById(quote);
    }

    private void updateLineAmount(ErpQuoteLine line) {
        if (line.getUnitPrice() == null || line.getQuantity() == null) {
            line.setLineAmount(BigDecimal.ZERO);
            return;
        }
        BigDecimal amount = line.getUnitPrice().multiply(line.getQuantity());
        if (line.getDiscountRate() != null && line.getDiscountRate().compareTo(BigDecimal.ZERO) > 0) amount = amount.multiply(BigDecimal.ONE.subtract(line.getDiscountRate().divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP)));
        line.setLineAmount(scale(amount));
    }

    private PriceDecision calculatePriceDecision(ErpQuote quote, ErpQuoteLine line, BigDecimal cost, String strategy, BigDecimal targetMargin) {
        return calculatePriceDecision(quote, line, cost, strategy, targetMargin, null);
    }

    private PriceDecision calculatePriceDecision(ErpQuote quote, ErpQuoteLine line, BigDecimal cost, String strategy, BigDecimal targetMargin, Long strategyVersionId) {
        BigDecimal margin = targetMargin == null ? new BigDecimal("18") : targetMargin;
        ErpQuoteStrategyRule rule = resolveStrategyRule(quote, line, strategy, strategyVersionId);
        if (rule != null) {
            if (rule.getFixedMargin() != null) {
                margin = rule.getFixedMargin();
            } else if (rule.getMarginAdjustment() != null) {
                margin = margin.add(rule.getMarginAdjustment());
            }
        } else {
            if ("customer_tier".equals(strategy)) margin = margin.subtract(new BigDecimal("2"));
            if ("volume".equals(strategy) && line.getQuantity() != null && line.getQuantity().compareTo(new BigDecimal("5000")) >= 0) margin = margin.subtract(new BigDecimal("3"));
            if ("history".equals(strategy)) margin = margin.subtract(new BigDecimal("1"));
        }
        BigDecimal denominator = BigDecimal.ONE.subtract(margin.divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP));
        if (denominator.compareTo(BigDecimal.ZERO) <= 0) denominator = new BigDecimal("0.8");
        return new PriceDecision(scale(cost.divide(denominator, 4, RoundingMode.HALF_UP)), margin, rule);
    }

    private ErpQuoteStrategyRule resolveStrategyRule(ErpQuote quote, ErpQuoteLine line, String strategy) {
        return resolveStrategyRule(quote, line, strategy, null);
    }

    private ErpQuoteStrategyRule resolveStrategyRule(ErpQuote quote, ErpQuoteLine line, String strategy, Long strategyVersionId) {
        ensureDefaultStrategyRules();
        String customerLevel = quote.getCustomerId() == null ? null : quoteProfile(quote.getCustomerId()).getPriceLevel();
        if (!StringUtils.hasText(customerLevel) && quote.getCustomerId() != null) {
            ErpCustomer customer = customerMapper.selectById(quote.getCustomerId());
            customerLevel = customer == null ? null : customer.getCustomerLevel();
        }
        Product product = line.getProductId() == null ? null : productMapper.selectById(line.getProductId());
        String productType = product == null ? null : product.getProductType();
        BigDecimal quantity = line.getQuantity();
        LambdaQueryWrapper<ErpQuoteStrategyRule> wrapper = new LambdaQueryWrapper<ErpQuoteStrategyRule>()
                .eq(ErpQuoteStrategyRule::getEnabled, true)
                .eq(ErpQuoteStrategyRule::getStrategyCode, normalizeStrategy(strategy))
                .orderByAsc(ErpQuoteStrategyRule::getPriority);
        if (strategyVersionId != null) wrapper.eq(ErpQuoteStrategyRule::getVersionId, strategyVersionId);
        else wrapper.and(w -> w.eq(ErpQuoteStrategyRule::getRuleStatus, "published").or().isNull(ErpQuoteStrategyRule::getRuleStatus));
        for (ErpQuoteStrategyRule rule : strategyRuleMapper.selectList(wrapper)) {
            if (StringUtils.hasText(rule.getCustomerLevel()) && !Objects.equals(rule.getCustomerLevel(), customerLevel)) continue;
            if (StringUtils.hasText(rule.getProductType()) && !Objects.equals(rule.getProductType(), productType)) continue;
            if (rule.getMinQuantity() != null && (quantity == null || quantity.compareTo(rule.getMinQuantity()) < 0)) continue;
            if (rule.getMaxQuantity() != null && quantity != null && quantity.compareTo(rule.getMaxQuantity()) > 0) continue;
            return rule;
        }
        return null;
    }

    private BigDecimal marginRate(BigDecimal unitPrice, BigDecimal cost) {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0 || cost == null) return BigDecimal.ZERO;
        return scale(unitPrice.subtract(cost).divide(unitPrice, 6, RoundingMode.HALF_UP).multiply(ONE_HUNDRED));
    }

    private String priceExplanation(String strategy, BigDecimal cost, BigDecimal unitPrice, BigDecimal targetMargin, BigDecimal quantity, ErpQuoteStrategyRule rule) {
        String base = switch (strategy) {
            case "customer_tier" -> "Customer tier strategy";
            case "volume" -> "Volume strategy";
            case "history" -> "History reference strategy";
            default -> "Cost-plus strategy";
        };
        String ruleText = rule == null ? "No configurable rule matched; fallback calculation applied." : "Matched rule " + rule.getRuleCode() + " / " + rule.getRuleName() + ".";
        return base + ": cost " + cost + ", quantity " + quantity + ", target margin " + targetMargin + "%, suggested price " + unitPrice + ". " + ruleText;
    }

    private void ensureDefaultStrategies() {
        if (strategyMapper.selectCount(null) > 0) return;
        insertStrategy("cost_plus", "Cost plus", "cost", 10, "Calculate from cost and target margin");
        insertStrategy("customer_tier", "Customer tier", "customer", 20, "Adjust by customer price level");
        insertStrategy("volume", "Volume pricing", "volume", 30, "Adjust by quantity tier");
        insertStrategy("history", "History reference", "history", 40, "Reference historical quote price");
    }

    private void ensureDefaultStrategyRules() {
        if (strategyRuleMapper.selectCount(null) > 0) return;
        insertStrategyRule("tier-ka", "customer_tier", "KA customer margin", "KA", null, null, null, new BigDecimal("-4"), null, 10, "KA customers get an extra margin concession.");
        insertStrategyRule("tier-a", "customer_tier", "A customer margin", "A", null, null, null, new BigDecimal("-2"), null, 20, "A level customers get a smaller margin concession.");
        insertStrategyRule("volume-5000", "volume", "Volume over 5000", null, null, new BigDecimal("5000"), null, new BigDecimal("-3"), null, 10, "Large quantity discount rule.");
        insertStrategyRule("history-reference", "history", "Historical reference margin", null, null, null, null, new BigDecimal("-1"), null, 30, "Use historical quote as a mild concession.");
        insertStrategyRule("cost-plus-default", "cost_plus", "Default cost plus", null, null, null, null, BigDecimal.ZERO, null, 100, "Default rule keeps target margin unchanged.");
    }

    private void insertStrategyRule(String code, String strategy, String name, String customerLevel, String productType,
                                    BigDecimal minQuantity, BigDecimal maxQuantity, BigDecimal marginAdjustment,
                                    BigDecimal fixedMargin, int priority, String description) {
        ErpQuoteStrategyRule rule = new ErpQuoteStrategyRule();
        rule.setRuleCode(code);
        rule.setStrategyCode(strategy);
        rule.setRuleStatus("published");
        rule.setRuleName(name);
        rule.setCustomerLevel(customerLevel);
        rule.setProductType(productType);
        rule.setMinQuantity(minQuantity);
        rule.setMaxQuantity(maxQuantity);
        rule.setMarginAdjustment(marginAdjustment);
        rule.setFixedMargin(fixedMargin);
        rule.setEnabled(true);
        rule.setPriority(priority);
        rule.setDescription(description);
        rule.setPublishedAt(LocalDateTime.now());
        strategyRuleMapper.insert(rule);
    }

    private void insertStrategy(String code, String name, String type, int priority, String description) {
        ErpQuoteStrategy strategy = new ErpQuoteStrategy();
        strategy.setStrategyCode(code);
        strategy.setStrategyName(name);
        strategy.setStrategyType(type);
        strategy.setEnabled(true);
        strategy.setPriority(priority);
        strategy.setDescription(description);
        strategyMapper.insert(strategy);
    }

    private void ensureDefaultTemplates() {
        if (templateMapper.selectCount(null) > 0) return;
        insertTemplate("pdf-standard-zh", "Standard Chinese PDF", "pdf", null, "zh-CN", 10);
        insertTemplate("pdf-ka-zh", "KA Chinese PDF", "pdf", "KA", "zh-CN", 20);
        insertTemplate("ppt-standard-zh", "Standard Chinese PPT", "pptx", null, "zh-CN", 30);
        insertTemplate("ppt-export-en", "Export English PPT", "pptx", null, "en-US", 40);
    }

    private void insertTemplate(String code, String name, String type, String level, String language, int priority) {
        ErpQuoteTemplate template = new ErpQuoteTemplate();
        template.setTemplateCode(code);
        template.setTemplateName(name);
        template.setTemplateType(type);
        template.setCustomerLevel(level);
        template.setLanguage(language);
        template.setTemplateVersion(1);
        template.setPublishStatus("published");
        template.setVariableSchema("{\"required\":[\"quoteNo\",\"customerName\",\"lines\",\"totalAmount\"]}");
        template.setEnabled(true);
        template.setPriority(priority);
        template.setDescription("Built-in acceptance template");
        templateMapper.insert(template);
    }

    private ErpQuoteAiAction createAiAction(Long quoteId, String type, String title, Map<String, Object> payload, boolean needsConfirm, Map<String, Object> body) {
        ErpQuoteAiAction action = new ErpQuoteAiAction();
        action.setQuoteId(quoteId);
        action.setActionType(type);
        action.setActionTitle(title);
        action.setActionPayload(toJson(payload));
        action.setActionStatus(needsConfirm ? "pending_confirm" : "succeeded");
        action.setNeedsConfirm(needsConfirm);
        action.setOperatorName(text(body.get("operatorName"), "sales"));
        aiActionMapper.insert(action);
        writeAudit(quoteId, null, "create_ai_action", null, action, body);
        return action;
    }

    private String explainQuote(Long quoteId) {
        List<ErpQuoteLine> lines = quoteLines(quoteId);
        if (lines.isEmpty()) return "This quote has no lines yet.";
        StringBuilder sb = new StringBuilder("Price explanation:\n");
        for (ErpQuoteLine line : lines.stream().limit(5).toList()) {
            sb.append("Line ").append(line.getLineNo()).append(": ").append(text(line.getPricingExplanation(), "not calculated yet")).append('\n');
        }
        return sb.toString();
    }

    private void writePriceLog(Long quoteId, Long lineId, String strategy, Object input, Object output, String riskLevel) {
        ErpQuotePriceCalcLog log = new ErpQuotePriceCalcLog();
        log.setQuoteId(quoteId);
        log.setLineId(lineId);
        log.setStrategyCode(strategy);
        log.setInputSummary(toJson(input));
        log.setOutputSummary(toJson(output));
        log.setRiskLevel(riskLevel);
        priceCalcLogMapper.insert(log);
    }

    private ErpQuotePriceSnapshot createPriceSnapshot(Long quoteId, ErpQuoteLine line, Long strategyVersionId, String riskLevel, String snapshotType) {
        ErpQuotePriceSnapshot snapshot = new ErpQuotePriceSnapshot();
        snapshot.setQuoteId(quoteId);
        snapshot.setLineId(line.getId());
        snapshot.setStrategyVersionId(strategyVersionId);
        snapshot.setStrategyRuleId(line.getStrategyRuleId());
        snapshot.setStrategyCode(text(line.getPricingStrategy(), "cost_plus"));
        snapshot.setCostSource(line.getCostSource());
        snapshot.setCostPrice(line.getCostPrice());
        snapshot.setUnitPrice(line.getUnitPrice());
        snapshot.setMarginRate(line.getMarginRate());
        snapshot.setLineAmount(line.getLineAmount());
        snapshot.setPriceExplanation(truncate(line.getPricingExplanation(), 1000));
        snapshot.setRiskLevel(riskLevel);
        snapshot.setSnapshotType(snapshotType);
        priceSnapshotMapper.insert(snapshot);
        return snapshot;
    }

    private ErpQuoteStrategyVersion publishedStrategyVersion(String strategyCode) {
        return strategyVersionMapper.selectOne(new LambdaQueryWrapper<ErpQuoteStrategyVersion>()
                .eq(ErpQuoteStrategyVersion::getStrategyCode, normalizeStrategy(strategyCode))
                .eq(ErpQuoteStrategyVersion::getVersionStatus, "published")
                .orderByDesc(ErpQuoteStrategyVersion::getVersionNo)
                .last("limit 1"));
    }

    private int nextStrategyVersionNo(String strategyCode) {
        return strategyVersionMapper.selectList(new LambdaQueryWrapper<ErpQuoteStrategyVersion>()
                        .eq(ErpQuoteStrategyVersion::getStrategyCode, strategyCode)
                        .orderByDesc(ErpQuoteStrategyVersion::getVersionNo)
                        .last("limit 1"))
                .stream()
                .map(ErpQuoteStrategyVersion::getVersionNo)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(0) + 1;
    }

    private void ensureDefaultApprovalPolicies() {
        if (approvalPolicyMapper.selectCount(null) > 0) return;
        insertApprovalPolicy("low-margin", "Low margin approval", "low_margin", new BigDecimal("10"), "sales_manager", false, 10,
                "Lines below the minimum margin need sales manager approval.");
        insertApprovalPolicy("cost-missing", "Cost missing block", "cost_missing", null, "sales_manager", true, 20,
                "Lines without cost cannot become formal quotes.");
        insertApprovalPolicy("unmatched-product", "Unmatched product block", "unmatched_product", null, "sales_manager", true, 30,
                "Unmatched products must be resolved or approved.");
        insertApprovalPolicy("temporary-product", "Temporary product approval", "temporary_product", null, "sales_manager", false, 40,
                "Temporary quote products must be approved before formal output.");
    }

    private void insertApprovalPolicy(String code, String name, String triggerType, BigDecimal threshold, String role,
                                      boolean blocking, int priority, String description) {
        ErpQuoteApprovalPolicy policy = new ErpQuoteApprovalPolicy();
        policy.setPolicyCode(code);
        policy.setPolicyName(name);
        policy.setTriggerType(triggerType);
        policy.setThresholdValue(threshold);
        policy.setRequiredRole(role);
        policy.setBlocking(blocking);
        policy.setEnabled(true);
        policy.setPriority(priority);
        policy.setDescription(description);
        approvalPolicyMapper.insert(policy);
    }

    private boolean createLineApprovals(Long quoteId, ErpQuoteLine line) {
        boolean created = false;
        for (ErpQuoteApprovalPolicy policy : listApprovalPolicies()) {
            if (!Boolean.TRUE.equals(policy.getEnabled()) || !policyTriggered(policy, line)) continue;
            ErpQuoteApproval approval = new ErpQuoteApproval();
            approval.setQuoteId(quoteId);
            approval.setApprovalType(policy.getTriggerType());
            approval.setApprovalStatus("pending");
            approval.setReason("Line " + line.getLineNo() + " triggered " + policy.getPolicyName() + " (" + policy.getRequiredRole() + ")");
            approvalMapper.insert(approval);
            created = true;
        }
        return created;
    }

    private boolean policyTriggered(ErpQuoteApprovalPolicy policy, ErpQuoteLine line) {
        return switch (policy.getTriggerType()) {
            case "low_margin" -> line.getMarginRate() != null
                    && line.getMarginRate().compareTo(Objects.requireNonNullElse(policy.getThresholdValue(), new BigDecimal("10"))) < 0;
            case "cost_missing" -> line.getCostPrice() == null || line.getCostPrice().compareTo(BigDecimal.ZERO) <= 0 || hasFlag(line.getRiskFlags(), "COST_MISSING");
            case "unmatched_product" -> "unmatched".equals(line.getMatchStatus()) || "need_product".equals(line.getLineStatus());
            case "temporary_product" -> hasFlag(line.getRiskFlags(), "TEMPORARY_PRODUCT") || "temporary".equals(line.getMatchStatus());
            default -> false;
        };
    }

    private void writeAudit(Long quoteId, Long lineId, String action, Object before, Object after, Map<String, Object> body) {
        ErpQuoteAuditLog log = new ErpQuoteAuditLog();
        log.setQuoteId(quoteId);
        log.setLineId(lineId);
        log.setAction(action);
        log.setBeforeText(before == null ? null : toJson(before));
        log.setAfterText(after == null ? null : toJson(after));
        log.setOperatorId(toLong(body.get("operatorId")));
        log.setOperatorName(text(body.get("operatorName"), "system"));
        auditLogMapper.insert(log);
    }

    private void requireAnyRole(Map<String, Object> body, String... allowedRoles) {
        String role = text(body.get("operatorRole"), text(body.get("role"), "admin"));
        if (List.of(allowedRoles).contains(role)) return;
        throw new IllegalStateException("Operator role " + role + " is not allowed for this action");
    }

    private ErpQuoteShareLink requireActiveShareLink(String token) {
        ErpQuoteShareLink link = shareLinkMapper.selectOne(new LambdaQueryWrapper<ErpQuoteShareLink>()
                .eq(ErpQuoteShareLink::getAccessToken, token)
                .last("limit 1"));
        if (link == null || !"active".equals(link.getLinkStatus())) throw new IllegalArgumentException("Quote link is not active");
        if (link.getExpiresAt() != null && link.getExpiresAt().isBefore(LocalDateTime.now())) {
            link.setLinkStatus("expired");
            shareLinkMapper.updateById(link);
            throw new IllegalStateException("Quote link is expired");
        }
        return link;
    }

    private void recordCustomerAction(ErpQuoteShareLink link, String actionType, Map<String, Object> body) {
        ErpQuoteCustomerAction action = new ErpQuoteCustomerAction();
        action.setQuoteId(link.getQuoteId());
        action.setShareLinkId(link.getId());
        action.setActionType(actionType);
        action.setCustomerName(text(body.get("customerName"), null));
        action.setCustomerEmail(text(body.get("customerEmail"), link.getCustomerEmail()));
        action.setCustomerNote(text(body.get("customerNote"), text(body.get("note"), null)));
        action.setClientIp(text(body.get("clientIp"), null));
        customerActionMapper.insert(action);
    }

    private ErpCustomer requireCustomer(Long customerId) {
        ErpCustomer customer = customerMapper.selectById(customerId);
        if (customer == null || Boolean.TRUE.equals(customer.getDeleted())) throw new IllegalArgumentException("Customer not found");
        return customer;
    }

    private ErpCustomer requireActiveCustomerForQuote(Long customerId) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer is required before creating a quote");
        }
        ErpCustomer customer = requireCustomer(customerId);
        if (!"active".equals(customer.getStatus())) {
            throw new IllegalStateException("Disabled customer cannot create a new quote");
        }
        return customer;
    }

    private ErpQuote requireQuote(Long quoteId) {
        ErpQuote quote = quoteMapper.selectById(quoteId);
        if (quote == null || Boolean.TRUE.equals(quote.getDeleted())) throw new IllegalArgumentException("Quote not found");
        return quote;
    }

    private void ensureEditable(Long quoteId) {
        ErpQuote quote = requireQuote(quoteId);
        if (Boolean.TRUE.equals(quote.getVersionLocked())) throw new IllegalStateException("Accepted quote version is locked. Copy a new version before editing.");
    }

    private ErpQuoteLine requireLine(Long quoteId, Long lineId) {
        ErpQuoteLine line = lineMapper.selectById(lineId);
        if (line == null || !Objects.equals(line.getQuoteId(), quoteId)) throw new IllegalArgumentException("Quote line not found");
        return line;
    }

    private ErpCustomerQuoteProfile quoteProfile(Long customerId) {
        ErpCustomerQuoteProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<ErpCustomerQuoteProfile>().eq(ErpCustomerQuoteProfile::getCustomerId, customerId));
        if (profile != null) return profile;
        profile = defaultProfile(customerId, Map.of());
        profileMapper.insert(profile);
        return profile;
    }

    private ErpCustomerQuoteProfile defaultProfile(Long customerId, Map<String, Object> body) {
        ErpCustomerQuoteProfile profile = new ErpCustomerQuoteProfile();
        profile.setCustomerId(customerId);
        profile.setDefaultCurrency(text(body.get("defaultCurrency"), "CNY"));
        profile.setDefaultTaxRate(decimal(body.get("defaultTaxRate"), new BigDecimal("13")));
        profile.setDefaultPaymentTerms(text(body.get("defaultPaymentTerms"), "Net 30"));
        profile.setDefaultDeliveryTerms(text(body.get("defaultDeliveryTerms"), "Ex warehouse"));
        profile.setDefaultValidDays(integer(body.get("defaultValidDays"), 14));
        profile.setDefaultTargetMargin(decimal(body.get("defaultTargetMargin"), new BigDecimal("18")));
        profile.setPriceLevel(text(body.get("priceLevel"), "A"));
        profile.setRiskNote(text(body.get("riskNote"), null));
        return profile;
    }

    private List<ErpQuoteLine> quoteLines(Long quoteId) {
        return lineMapper.selectList(new LambdaQueryWrapper<ErpQuoteLine>().eq(ErpQuoteLine::getQuoteId, quoteId).orderByAsc(ErpQuoteLine::getLineNo));
    }

    private List<ErpQuoteFile> quoteFiles(Long quoteId) {
        return fileMapper.selectList(new LambdaQueryWrapper<ErpQuoteFile>().eq(ErpQuoteFile::getQuoteId, quoteId).orderByDesc(ErpQuoteFile::getCreatedAt));
    }

    private List<ErpQuoteApproval> quoteApprovals(Long quoteId) {
        return approvalMapper.selectList(new LambdaQueryWrapper<ErpQuoteApproval>().eq(ErpQuoteApproval::getQuoteId, quoteId).orderByDesc(ErpQuoteApproval::getCreatedAt));
    }

    private List<ErpQuotePriceCalcLog> quotePriceLogs(Long quoteId) {
        return priceCalcLogMapper.selectList(new LambdaQueryWrapper<ErpQuotePriceCalcLog>().eq(ErpQuotePriceCalcLog::getQuoteId, quoteId).orderByDesc(ErpQuotePriceCalcLog::getCreatedAt).last("limit 20"));
    }

    private List<ErpQuoteAuditLog> quoteAuditLogs(Long quoteId) {
        return auditLogMapper.selectList(new LambdaQueryWrapper<ErpQuoteAuditLog>().eq(ErpQuoteAuditLog::getQuoteId, quoteId).orderByDesc(ErpQuoteAuditLog::getCreatedAt).last("limit 20"));
    }

    private List<ErpQuoteAcceptance> quoteAcceptances(Long quoteId) {
        return acceptanceMapper.selectList(new LambdaQueryWrapper<ErpQuoteAcceptance>().eq(ErpQuoteAcceptance::getQuoteId, quoteId).orderByDesc(ErpQuoteAcceptance::getAcceptedAt));
    }

    private ErpQuoteAcceptance latestAcceptance(Long quoteId) {
        return acceptanceMapper.selectOne(new LambdaQueryWrapper<ErpQuoteAcceptance>()
                .eq(ErpQuoteAcceptance::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteAcceptance::getAcceptedAt)
                .last("limit 1"));
    }

    private List<ErpQuoteAcceptanceAttachment> quoteAcceptanceAttachments(Long quoteId) {
        return acceptanceAttachmentMapper.selectList(new LambdaQueryWrapper<ErpQuoteAcceptanceAttachment>()
                .eq(ErpQuoteAcceptanceAttachment::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteAcceptanceAttachment::getCreatedAt));
    }

    private List<ErpSalesOrder> quoteSalesOrders(Long quoteId) {
        return salesOrderMapper.selectList(new LambdaQueryWrapper<ErpSalesOrder>().eq(ErpSalesOrder::getQuoteId, quoteId).orderByDesc(ErpSalesOrder::getCreatedAt));
    }

    private ErpSalesOrder findActiveSalesOrderDraft(Long quoteId) {
        return salesOrderMapper.selectOne(new LambdaQueryWrapper<ErpSalesOrder>()
                .eq(ErpSalesOrder::getQuoteId, quoteId)
                .in(ErpSalesOrder::getOrderStatus, List.of("draft", "confirmed", "pushed_to_pool"))
                .orderByDesc(ErpSalesOrder::getCreatedAt)
                .last("limit 1"));
    }

    private List<ErpQuoteAiAction> quoteAiActions(Long quoteId) {
        return aiActionMapper.selectList(new LambdaQueryWrapper<ErpQuoteAiAction>().eq(ErpQuoteAiAction::getQuoteId, quoteId).orderByDesc(ErpQuoteAiAction::getCreatedAt).last("limit 10"));
    }

    private List<ErpQuoteSourceDocument> quoteSourceDocuments(Long quoteId) {
        return sourceDocumentMapper.selectList(new LambdaQueryWrapper<ErpQuoteSourceDocument>()
                .eq(ErpQuoteSourceDocument::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteSourceDocument::getCreatedAt));
    }

    private List<ErpQuoteMatchCandidate> quoteMatchCandidates(Long quoteId) {
        return matchCandidateMapper.selectList(new LambdaQueryWrapper<ErpQuoteMatchCandidate>()
                .eq(ErpQuoteMatchCandidate::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteMatchCandidate::getScore));
    }

    private List<ErpQuoteParseJob> quoteParseJobs(Long quoteId) {
        return parseJobMapper.selectList(new LambdaQueryWrapper<ErpQuoteParseJob>()
                .eq(ErpQuoteParseJob::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteParseJob::getCreatedAt));
    }

    private List<ErpQuoteExtractedField> quoteExtractedFields(Long quoteId) {
        return extractedFieldMapper.selectList(new LambdaQueryWrapper<ErpQuoteExtractedField>()
                .eq(ErpQuoteExtractedField::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteExtractedField::getCreatedAt));
    }

    private List<ErpQuoteReviewTask> quoteReviewTasks(Long quoteId) {
        return reviewTaskMapper.selectList(new LambdaQueryWrapper<ErpQuoteReviewTask>()
                .eq(ErpQuoteReviewTask::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteReviewTask::getCreatedAt));
    }

    private List<ErpQuoteFieldCorrection> quoteFieldCorrections(Long quoteId) {
        return fieldCorrectionMapper.selectList(new LambdaQueryWrapper<ErpQuoteFieldCorrection>()
                .eq(ErpQuoteFieldCorrection::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteFieldCorrection::getCreatedAt)
                .last("limit 50"));
    }

    private List<ErpQuotePriceSnapshot> quotePriceSnapshots(Long quoteId) {
        return priceSnapshotMapper.selectList(new LambdaQueryWrapper<ErpQuotePriceSnapshot>()
                .eq(ErpQuotePriceSnapshot::getQuoteId, quoteId)
                .orderByDesc(ErpQuotePriceSnapshot::getCreatedAt)
                .last("limit 50"));
    }

    private List<ErpQuoteShareLink> quoteShareLinks(Long quoteId) {
        return shareLinkMapper.selectList(new LambdaQueryWrapper<ErpQuoteShareLink>()
                .eq(ErpQuoteShareLink::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteShareLink::getCreatedAt));
    }

    private List<ErpQuoteCustomerAction> quoteCustomerActions(Long quoteId) {
        return customerActionMapper.selectList(new LambdaQueryWrapper<ErpQuoteCustomerAction>()
                .eq(ErpQuoteCustomerAction::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteCustomerAction::getCreatedAt)
                .last("limit 50"));
    }

    private List<ErpQuoteEsignRequest> quoteEsignRequests(Long quoteId) {
        return esignRequestMapper.selectList(new LambdaQueryWrapper<ErpQuoteEsignRequest>()
                .eq(ErpQuoteEsignRequest::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteEsignRequest::getCreatedAt));
    }

    private ErpQuoteSourceDocument newSourceDocument(Long quoteId, ErpQuoteFile quoteFile, Path savedPath) {
        ErpQuoteSourceDocument sourceDocument = new ErpQuoteSourceDocument();
        sourceDocument.setQuoteId(quoteId);
        sourceDocument.setFileId(quoteFile.getId());
        sourceDocument.setSourceType(quoteFile.getFileType());
        sourceDocument.setOriginalName(quoteFile.getOriginalName());
        sourceDocument.setStoragePath(savedPath.toString());
        sourceDocument.setParseStatus("pending");
        sourceDocument.setOcrRequired(false);
        return sourceDocument;
    }

    private Path saveFile(Long quoteId, String originalName, MultipartFile file) {
        try {
            Path uploadDir = Path.of(FileConstant.FILE_SAVE_DIR, "erp-quote", String.valueOf(quoteId)).normalize();
            Files.createDirectories(uploadDir);
            Path savedPath = uploadDir.resolve(System.currentTimeMillis() + "-" + originalName).normalize();
            if (!savedPath.startsWith(uploadDir)) throw new IllegalArgumentException("Invalid file path");
            Files.copy(file.getInputStream(), savedPath, StandardCopyOption.REPLACE_EXISTING);
            return savedPath;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to save RFQ file: " + e.getMessage(), e);
        }
    }

    private void addText(XSLFSlide slide, int x, int y, int w, int h, String text, double fontSize, boolean bold) {
        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle(x, y, w, h));
        XSLFTextRun run = box.addNewTextParagraph().addNewTextRun();
        run.setText(text);
        run.setFontSize(fontSize);
        run.setBold(bold);
    }

    private int nextLineNo(Long quoteId) {
        return quoteLines(quoteId).stream().map(ErpQuoteLine::getLineNo).filter(Objects::nonNull).max(Integer::compareTo).orElse(0) + 1;
    }

    private String sanitizeFilename(String filename) {
        return text(filename, "rfq").replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private String extension(String filename) {
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase();
    }

    private String resolveFileType(String ext) {
        return switch (ext) {
            case "xlsx", "xls" -> "excel";
            case "csv" -> "csv";
            case "pdf" -> "pdf";
            case "ppt", "pptx" -> "ppt";
            case "jpg", "jpeg", "png" -> "image";
            default -> "unknown";
        };
    }

    private String normalizeStrategy(String strategy) {
        if ("cost-plus".equals(strategy)) return "cost_plus";
        return text(strategy, "cost_plus");
    }

    private String defaultTemplateCode(String format) {
        return "pptx".equals(format) ? "ppt-standard-zh" : "pdf".equals(format) ? "pdf-standard-zh" : "internal-detail";
    }

    private int safeVersion(ErpQuote quote) {
        return quote.getQuoteVersion() == null ? 1 : quote.getQuoteVersion();
    }

    private long fileSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    private boolean hasFlag(String flags, String flag) {
        return StringUtils.hasText(flags) && List.of(flags.split(",")).contains(flag);
    }

    private String appendFlag(String flags, String flag) {
        if (!StringUtils.hasText(flags)) return flag;
        return hasFlag(flags, flag) ? flags : flags + "," + flag;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }

    private String nowNo() {
        return DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now());
    }

    private String text(Object value, String fallback) {
        if (value == null) return fallback;
        String text = String.valueOf(value).trim();
        return StringUtils.hasText(text) ? text : fallback;
    }

    private String csv(String... values) {
        List<String> escaped = new ArrayList<>();
        for (String value : values) escaped.add("\"" + text(value, "").replace("\"", "\"\"") + "\"");
        return String.join(",", escaped);
    }

    private double number(BigDecimal value) {
        return value == null ? 0D : value.doubleValue();
    }

    private Long toLong(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return null;
        return Long.parseLong(String.valueOf(value));
    }

    private Integer integer(Object value, Integer fallback) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return fallback;
        return Integer.parseInt(String.valueOf(value));
    }

    private Boolean bool(Object value, Boolean fallback) {
        if (value == null) return fallback;
        if (value instanceof Boolean booleanValue) return booleanValue;
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private BigDecimal decimal(Object value, BigDecimal fallback) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return fallback;
        try {
            return new BigDecimal(String.valueOf(value).replace("%", "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private BigDecimal findFirstNumber(String text) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d+(\\.\\d+)?").matcher(text);
        return matcher.find() ? new BigDecimal(matcher.group()) : null;
    }

    private BigDecimal extractNumber(String text, BigDecimal fallback) {
        BigDecimal number = findFirstNumber(text);
        return number == null ? fallback : number;
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(4, RoundingMode.HALF_UP);
    }

    private Object copy(Object value) {
        return value == null ? null : objectMapper.convertValue(value, LinkedHashMap.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readMap(String json) {
        if (!StringUtils.hasText(json)) return new LinkedHashMap<>();
        try {
            return objectMapper.readValue(json, LinkedHashMap.class);
        } catch (IOException e) {
            return new LinkedHashMap<>();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }

    private String[] splitCsv(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') quoted = !quoted;
            else if (c == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else current.append(c);
        }
        values.add(current.toString());
        return values.toArray(String[]::new);
    }

    private record ParsedDocument(String parserName, String status, String extractedText, List<ParsedDemandLine> demands,
                                  boolean ocrRequired, String errorMessage) {
    }

    private record ParsedDemandLine(String description, BigDecimal quantity, String unit, String customerPartNo, int sourceLineNo) {
    }

    private record ProductCandidate(Product product, BigDecimal score, String source, String reason) {
    }

    private record PriceDecision(BigDecimal unitPrice, BigDecimal margin, ErpQuoteStrategyRule rule) {
    }

    private record CostDecision(BigDecimal cost, String source) {
    }
}
