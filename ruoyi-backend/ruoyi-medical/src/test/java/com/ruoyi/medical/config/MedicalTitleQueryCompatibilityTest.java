package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.controller.*;
import com.ruoyi.medical.legacy.medical.service.*;
import com.ruoyi.medical.legacy.uniapp.controller.*;
import com.ruoyi.medical.legacy.uniapp.service.*;
import com.ruoyi.medical.legacy.uniapp.entity.Voucher;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

@SuppressWarnings({"rawtypes","unchecked"})
class MedicalTitleQueryCompatibilityTest {
    @Test void oldNameParameterFiltersTheExistingTitleColumn() throws Exception {
        Object[][] cases={
            {new ArticleController(),IArticleService.class,"articleService"},
            {new ArticleDetailController(),IArticleDetailService.class,"articleDetailService"},
            {new PhysicalexaminationController(),IPhysicalexaminationService.class,"physicalexaminationService"},
            {new VoucherController(),IVoucherService.class,"voucherService"}};
        for(Object[] item:cases) {
            IService service=(IService)mock((Class)item[1]);
            when(service.page(any(Page.class),any(QueryWrapper.class))).thenReturn(new Page());
            ReflectionTestUtils.setField(item[0],(String)item[2],service);
            item[0].getClass().getMethod("findPage",Long.class,Long.class,String.class).invoke(item[0],1L,10L,"医疗验收");
            ArgumentCaptor<QueryWrapper> query=ArgumentCaptor.forClass(QueryWrapper.class);
            verify(service).page(any(Page.class),query.capture());
            assertThat(query.getValue().getSqlSegment()).as(item[0].getClass().getSimpleName()).contains("title LIKE").doesNotContain("name LIKE");
            assertThat(query.getValue().getParamNameValuePairs().values()).contains("%医疗验收%");
        }
    }
    @Test void orderNameFilterUsesAssociatedVoucherIdsAndNoMatchDoesNotReturnAllOrders() {
        VoucherOrderController controller=new VoucherOrderController();
        IVoucherOrderService orders=mock(IVoucherOrderService.class);IVoucherService vouchers=mock(IVoucherService.class);
        ReflectionTestUtils.setField(controller,"voucherOrderService",orders);ReflectionTestUtils.setField(controller,"voucherService",vouchers);
        when(orders.page(any(Page.class),any(QueryWrapper.class))).thenReturn(new Page());
        Voucher voucher=new Voucher();voucher.setId(55L);voucher.setTitle("医疗验收优惠券");
        when(vouchers.list(any(QueryWrapper.class))).thenReturn(List.of(voucher));
        controller.findPage(1L,10L,"医疗验收");
        ArgumentCaptor<QueryWrapper> query=ArgumentCaptor.forClass(QueryWrapper.class);
        verify(orders).page(any(Page.class),query.capture());
        assertThat(query.getValue().getSqlSegment()).contains("voucher_id IN").doesNotContain("name LIKE");
        assertThat(query.getValue().getParamNameValuePairs().values()).contains(55L);
        clearInvocations(orders);when(vouchers.list(any(QueryWrapper.class))).thenReturn(List.of());
        controller.findPage(1L,10L,"不存在的合成名称");
        verify(orders).page(any(Page.class),query.capture());
        assertThat(query.getValue().getSqlSegment()).contains("1 = 0");
    }
}
