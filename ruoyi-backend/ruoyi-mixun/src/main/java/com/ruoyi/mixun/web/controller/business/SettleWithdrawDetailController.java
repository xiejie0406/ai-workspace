package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.ISettleWithdrawDetailService;
import com.ruoyi.mixun.admin.service.business.IUserWalletBalanceService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.SettleWithdrawDetail;
import com.ruoyi.mixun.dto.SettleWithdrawDetailDto;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;



@com.ruoyi.mixun.integration.MixunEnabled
@RestController("mixun.admin.SettleWithdrawDetailController")
@RequestMapping("/mixun/admin/settleWithdrawDetail")
public class SettleWithdrawDetailController extends BaseController {

    @Autowired
    private ISettleWithdrawDetailService settleWithdrawDetailService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;

    
    @PreAuthorize("@ss.hasPermi('mixun:settleWithdrawDetail:list')")
    @GetMapping("/list")
    public TableDataInfo list(SettleWithdrawDetail settleWithdrawDetail) {
        startPage();
        List<SettleWithdrawDetail> list = settleWithdrawDetailService.selectSettleWithdrawDetailList(settleWithdrawDetail);
        TableDataInfo dataTable = getDataTable(list);
        long total = dataTable.getTotal();
        List<SettleWithdrawDetailDto> collect = list.stream().map(s -> {
            SettleWithdrawDetailDto settleWithdrawDetailDo = new SettleWithdrawDetailDto();
            BeanUtils.copyProperties(s, settleWithdrawDetailDo);
            settleWithdrawDetailDo.setCrystalAmount(Long.valueOf(s.getCrystalAmount()));
            settleWithdrawDetailDo.setRmbAmount(Long.valueOf(s.getRmbAmount()));
            return settleWithdrawDetailDo;
        }).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(collect)) {
            return getDataTable(collect);
        }
        SettleWithdrawDetailDto count = settleWithdrawDetailService.selectSettleWithdrawDetailCount(settleWithdrawDetail);

        collect.add(0, count);
        TableDataInfo res = getDataTable(collect);
        res.setTotal(total);
        return res;
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:settleWithdrawDetail:export')")
    @Log(title = "用户提现记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(jakarta.servlet.http.HttpServletResponse response, SettleWithdrawDetail settleWithdrawDetail) {
        List<SettleWithdrawDetail> list = settleWithdrawDetailService.selectSettleWithdrawDetailList(settleWithdrawDetail);
        ExcelUtil<SettleWithdrawDetail> util = new ExcelUtil<SettleWithdrawDetail>(SettleWithdrawDetail.class);
        util.exportExcel(response, list, "用户提现记录数据");
    }

    
    @PreAuthorize("@ss.hasPermi('mixun:settleWithdrawDetail:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(settleWithdrawDetailService.selectSettleWithdrawDetailById(id));
    }


    

    
    
    @PreAuthorize("@ss.hasPermi('mixun:settleWithdrawDetail:edit')")
    @Log(title = "用户提现记录" , businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SettleWithdrawDetail settleWithdrawDetail) {
        return AjaxResult.error("资金记录不允许通用增改删，请使用模拟订单或模拟审核");
    }
}
