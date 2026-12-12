package com.yupi.yuaiagent.knowflow.erp.customer.model;

import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomer;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerContact;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerQuoteProfile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;

import java.util.List;

public final class CustomerModels {

    private CustomerModels() {
    }

    public record CustomerRow(
            ErpCustomer customer,
            ErpCustomerQuoteProfile quoteProfile,
            int contactCount,
            int quoteCount
    ) {
    }

    public record CustomerOverview(
            ErpCustomer customer,
            List<ErpCustomerContact> contacts,
            ErpCustomerQuoteProfile quoteProfile,
            List<ErpQuote> recentQuotes
    ) {
    }
}
