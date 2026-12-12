package com.ruoyi.medical.legacy.uniapp.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.uniapp.entity.Voucher;
import com.ruoyi.medical.legacy.uniapp.entity.VoucherOrder;
import com.ruoyi.medical.legacy.uniapp.service.IVoucherOrderService;
import com.ruoyi.medical.legacy.uniapp.service.IVoucherService;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-04-04
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/voucher-order")
public class VoucherOrderController {

    @Resource
    private IVoucherOrderService voucherOrderService;

    @Autowired
    private IVoucherService voucherService;
    

    


    @ApiOperation("抢券")
    @PostMapping("buyCoupon/{id}")
    public Result getVoucherOrder(@PathVariable Long id) {
        return Result.fail().message("领取优惠券请使用带患者归属与数据库事务的 /medical/app/voucher-order/buyCoupon 接口");
    }

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody VoucherOrder voucherOrder) {
        boolean b = voucherOrderService.save(voucherOrder);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody VoucherOrder voucherOrder) {
        boolean b = voucherOrderService.updateById(voucherOrder);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = voucherOrderService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = voucherOrderService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(voucherOrderService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<VoucherOrder> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            // 沿用旧name查询参数，将订单名称检索落到关联优惠券真实title字段。
            List<Long> voucherIds = voucherService.list(new QueryWrapper<Voucher>().like("title", name))
                    .stream().map(Voucher::getId).toList();
            if (voucherIds.isEmpty()) {
                queryWrapper.apply("1 = 0");
            } else {
                queryWrapper.in("voucher_id", voucherIds);
            }
        }
        return Result.ok(voucherOrderService.page(new Page<>(page, limit), queryWrapper));
    }

}

