package com.yupi.yuaiagent.knowflow.erp.customer.controller;

import com.yupi.yuaiagent.knowflow.erp.customer.model.CustomerModels.CustomerOverview;
import com.yupi.yuaiagent.knowflow.erp.customer.model.CustomerModels.CustomerRow;
import com.yupi.yuaiagent.knowflow.erp.customer.service.CustomerService;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerContact;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/customers")
@Tag(name = "ERP Customer Master", description = "Customer master data, contacts and quote profile")
public class CustomerController {

    @Resource
    private CustomerService customerService;

    @Operation(summary = "Customer master list")
    @GetMapping
    public List<CustomerRow> listCustomers(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String level,
                                           @RequestParam(required = false) String status) {
        return customerService.listCustomers(keyword, level, status);
    }

    @Operation(summary = "Create customer")
    @PostMapping
    public CustomerOverview createCustomer(@RequestBody Map<String, Object> body) {
        return customerService.createCustomer(body);
    }

    @Operation(summary = "Customer detail")
    @GetMapping("/{customerId}")
    public CustomerOverview getCustomer(@PathVariable Long customerId) {
        return customerService.getCustomer(customerId);
    }

    @Operation(summary = "Update customer")
    @PutMapping("/{customerId}")
    public CustomerOverview updateCustomer(@PathVariable Long customerId, @RequestBody Map<String, Object> body) {
        return customerService.updateCustomer(customerId, body);
    }

    @Operation(summary = "Disable customer")
    @DeleteMapping("/{customerId}")
    public CustomerOverview disableCustomer(@PathVariable Long customerId) {
        return customerService.disableCustomer(customerId);
    }

    @Operation(summary = "Customer contacts")
    @GetMapping("/{customerId}/contacts")
    public List<ErpCustomerContact> listContacts(@PathVariable Long customerId) {
        return customerService.listContacts(customerId);
    }

    @Operation(summary = "Create or update customer contact")
    @PostMapping("/{customerId}/contacts")
    public CustomerOverview saveContact(@PathVariable Long customerId, @RequestBody Map<String, Object> body) {
        return customerService.saveContact(customerId, body);
    }

    @Operation(summary = "Delete customer contact")
    @DeleteMapping("/{customerId}/contacts/{contactId}")
    public CustomerOverview deleteContact(@PathVariable Long customerId, @PathVariable Long contactId) {
        return customerService.deleteContact(customerId, contactId);
    }

    @Operation(summary = "Update customer quote profile")
    @PutMapping("/{customerId}/quote-profile")
    public CustomerOverview updateQuoteProfile(@PathVariable Long customerId, @RequestBody Map<String, Object> body) {
        return customerService.updateQuoteProfile(customerId, body);
    }

    @Operation(summary = "Customer quote history")
    @GetMapping("/{customerId}/quotes")
    public List<ErpQuote> listRecentQuotes(@PathVariable Long customerId) {
        return customerService.listRecentQuotes(customerId);
    }
}
