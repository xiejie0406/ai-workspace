package com.yupi.yuaiagent.knowflow.erp.customer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.yuaiagent.knowflow.erp.customer.model.CustomerModels.CustomerOverview;
import com.yupi.yuaiagent.knowflow.erp.customer.model.CustomerModels.CustomerRow;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomer;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerContact;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerQuoteProfile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerContactMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpCustomerQuoteProfileMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CustomerService {

    private final ErpCustomerMapper customerMapper;
    private final ErpCustomerContactMapper contactMapper;
    private final ErpCustomerQuoteProfileMapper profileMapper;
    private final ErpQuoteMapper quoteMapper;

    public CustomerService(ErpCustomerMapper customerMapper,
                           ErpCustomerContactMapper contactMapper,
                           ErpCustomerQuoteProfileMapper profileMapper,
                           ErpQuoteMapper quoteMapper) {
        this.customerMapper = customerMapper;
        this.contactMapper = contactMapper;
        this.profileMapper = profileMapper;
        this.quoteMapper = quoteMapper;
    }

    public List<CustomerRow> listCustomers(String keyword, String level, String status) {
        LambdaQueryWrapper<ErpCustomer> wrapper = new LambdaQueryWrapper<ErpCustomer>()
                .eq(ErpCustomer::getDeleted, false)
                .orderByDesc(ErpCustomer::getUpdatedAt);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ErpCustomer::getCustomerName, keyword)
                    .or()
                    .like(ErpCustomer::getCustomerCode, keyword));
        }
        if (StringUtils.hasText(level)) {
            wrapper.eq(ErpCustomer::getCustomerLevel, level);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(ErpCustomer::getStatus, status);
        }
        return customerMapper.selectList(wrapper).stream().map(customer -> new CustomerRow(
                customer,
                quoteProfile(customer.getId()),
                Math.toIntExact(contactMapper.selectCount(new LambdaQueryWrapper<ErpCustomerContact>()
                        .eq(ErpCustomerContact::getCustomerId, customer.getId()))),
                Math.toIntExact(quoteMapper.selectCount(new LambdaQueryWrapper<ErpQuote>()
                        .eq(ErpQuote::getCustomerId, customer.getId())
                        .eq(ErpQuote::getDeleted, false)))
        )).toList();
    }

    public CustomerOverview getCustomer(Long customerId) {
        ErpCustomer customer = requireCustomer(customerId);
        return new CustomerOverview(
                customer,
                listContacts(customerId),
                quoteProfile(customerId),
                listRecentQuotes(customerId)
        );
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview createCustomer(Map<String, Object> body) {
        String customerName = text(body.get("customerName"), null);
        if (!StringUtils.hasText(customerName)) {
            throw new IllegalArgumentException("Customer name is required");
        }

        ErpCustomer customer = new ErpCustomer();
        customer.setCustomerCode(uniqueCustomerCode(text(body.get("customerCode"), null)));
        customer.setCustomerName(customerName);
        customer.setCustomerLevel(text(body.get("customerLevel"), "B"));
        customer.setRegion(text(body.get("region"), null));
        customer.setIndustry(text(body.get("industry"), null));
        customer.setOwnerName(text(body.get("ownerName"), null));
        customer.setCreditLimit(decimal(body.get("creditLimit"), BigDecimal.ZERO));
        customer.setOverdueAmount(decimal(body.get("overdueAmount"), BigDecimal.ZERO));
        customer.setStatus(text(body.get("status"), "active"));
        customer.setDeleted(false);
        customerMapper.insert(customer);

        ErpCustomerQuoteProfile profile = defaultProfile(customer.getId(), body);
        profileMapper.insert(profile);

        String contactName = text(body.get("contactName"), null);
        if (StringUtils.hasText(contactName)) {
            ErpCustomerContact contact = new ErpCustomerContact();
            contact.setCustomerId(customer.getId());
            contact.setContactName(contactName);
            contact.setPhone(text(body.get("phone"), null));
            contact.setEmail(text(body.get("email"), null));
            contact.setPositionName(text(body.get("positionName"), null));
            contact.setPrimaryContact(true);
            contactMapper.insert(contact);
        }

        return getCustomer(customer.getId());
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview updateCustomer(Long customerId, Map<String, Object> body) {
        ErpCustomer customer = requireCustomer(customerId);
        customer.setCustomerCode(text(body.get("customerCode"), customer.getCustomerCode()));
        customer.setCustomerName(text(body.get("customerName"), customer.getCustomerName()));
        customer.setCustomerLevel(text(body.get("customerLevel"), customer.getCustomerLevel()));
        customer.setRegion(text(body.get("region"), customer.getRegion()));
        customer.setIndustry(text(body.get("industry"), customer.getIndustry()));
        customer.setOwnerName(text(body.get("ownerName"), customer.getOwnerName()));
        customer.setCreditLimit(decimal(body.get("creditLimit"), customer.getCreditLimit()));
        customer.setOverdueAmount(decimal(body.get("overdueAmount"), customer.getOverdueAmount()));
        customer.setStatus(text(body.get("status"), customer.getStatus()));
        customerMapper.updateById(customer);
        return getCustomer(customerId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview disableCustomer(Long customerId) {
        ErpCustomer customer = requireCustomer(customerId);
        customer.setStatus("disabled");
        customer.setDeleted(false);
        customerMapper.updateById(customer);
        return getCustomer(customerId);
    }

    public List<ErpCustomerContact> listContacts(Long customerId) {
        requireCustomer(customerId);
        return contactMapper.selectList(new LambdaQueryWrapper<ErpCustomerContact>()
                .eq(ErpCustomerContact::getCustomerId, customerId)
                .orderByDesc(ErpCustomerContact::getPrimaryContact)
                .orderByDesc(ErpCustomerContact::getUpdatedAt));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview saveContact(Long customerId, Map<String, Object> body) {
        requireCustomer(customerId);
        Long contactId = toLong(body.get("id"));
        ErpCustomerContact contact = contactId == null ? new ErpCustomerContact() : contactMapper.selectById(contactId);
        if (contact == null || (contact.getCustomerId() != null && !Objects.equals(contact.getCustomerId(), customerId))) {
            throw new IllegalArgumentException("Customer contact not found");
        }
        contact.setCustomerId(customerId);
        contact.setContactName(text(body.get("contactName"), contact.getContactName()));
        if (!StringUtils.hasText(contact.getContactName())) {
            throw new IllegalArgumentException("Contact name is required");
        }
        contact.setPhone(text(body.get("phone"), contact.getPhone()));
        contact.setEmail(text(body.get("email"), contact.getEmail()));
        contact.setPositionName(text(body.get("positionName"), contact.getPositionName()));
        contact.setPrimaryContact(bool(body.get("primaryContact"), contact.getPrimaryContact() != null && contact.getPrimaryContact()));
        if (contactId == null) {
            contactMapper.insert(contact);
        } else {
            contactMapper.updateById(contact);
        }
        return getCustomer(customerId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview deleteContact(Long customerId, Long contactId) {
        requireCustomer(customerId);
        ErpCustomerContact contact = contactMapper.selectById(contactId);
        if (contact == null || !Objects.equals(contact.getCustomerId(), customerId)) {
            throw new IllegalArgumentException("Customer contact not found");
        }
        contactMapper.deleteById(contactId);
        return getCustomer(customerId);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public CustomerOverview updateQuoteProfile(Long customerId, Map<String, Object> body) {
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
        return getCustomer(customerId);
    }

    public List<ErpQuote> listRecentQuotes(Long customerId) {
        requireCustomer(customerId);
        return quoteMapper.selectList(new LambdaQueryWrapper<ErpQuote>()
                .eq(ErpQuote::getCustomerId, customerId)
                .eq(ErpQuote::getDeleted, false)
                .orderByDesc(ErpQuote::getUpdatedAt)
                .last("limit 20"));
    }

    private ErpCustomer requireCustomer(Long customerId) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer id is required");
        }
        ErpCustomer customer = customerMapper.selectById(customerId);
        if (customer == null || Boolean.TRUE.equals(customer.getDeleted())) {
            throw new IllegalArgumentException("Customer not found");
        }
        return customer;
    }

    private ErpCustomerQuoteProfile quoteProfile(Long customerId) {
        ErpCustomerQuoteProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<ErpCustomerQuoteProfile>()
                .eq(ErpCustomerQuoteProfile::getCustomerId, customerId)
                .last("limit 1"));
        if (profile != null) {
            return profile;
        }
        profile = defaultProfile(customerId, Map.of());
        profileMapper.insert(profile);
        return profile;
    }

    private ErpCustomerQuoteProfile defaultProfile(Long customerId, Map<String, Object> body) {
        ErpCustomerQuoteProfile profile = new ErpCustomerQuoteProfile();
        profile.setCustomerId(customerId);
        profile.setDefaultCurrency(text(body.get("defaultCurrency"), "CNY"));
        profile.setDefaultTaxRate(decimal(body.get("defaultTaxRate"), new BigDecimal("13")));
        profile.setDefaultPaymentTerms(text(body.get("defaultPaymentTerms"), "月结 30 天"));
        profile.setDefaultDeliveryTerms(text(body.get("defaultDeliveryTerms"), "华南仓发货"));
        profile.setDefaultValidDays(integer(body.get("defaultValidDays"), 14));
        profile.setDefaultTargetMargin(decimal(body.get("defaultTargetMargin"), new BigDecimal("18")));
        profile.setPriceLevel(text(body.get("priceLevel"), "B"));
        profile.setRiskNote(text(body.get("riskNote"), null));
        return profile;
    }

    private String uniqueCustomerCode(String customerCode) {
        String code = StringUtils.hasText(customerCode) ? customerCode.trim() : "CUST" + nowNo();
        Long count = customerMapper.selectCount(new LambdaQueryWrapper<ErpCustomer>()
                .eq(ErpCustomer::getCustomerCode, code));
        if (count == null || count == 0) {
            return code;
        }
        return code + "-" + DateTimeFormatter.ofPattern("HHmmss").format(LocalDateTime.now());
    }

    private String nowNo() {
        return DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now());
    }

    private String text(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value).trim();
        return StringUtils.hasText(text) ? text : fallback;
    }

    private Long toLong(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return null;
        }
        return Long.parseLong(String.valueOf(value));
    }

    private Integer integer(Object value, Integer fallback) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return fallback;
        }
        return Integer.parseInt(String.valueOf(value));
    }

    private Boolean bool(Object value, Boolean fallback) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private BigDecimal decimal(Object value, BigDecimal fallback) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return fallback;
        }
        try {
            return new BigDecimal(String.valueOf(value).replace("%", "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
