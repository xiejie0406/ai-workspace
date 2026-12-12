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
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-04-03
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/voucher")
public class VoucherController {

    @Resource
    private IVoucherService voucherService;

    @Autowired
    private IVoucherOrderService voucherOrderService;


    @GetMapping("getAll")
    public Result getAll() {
        QueryWrapper<Voucher> wrapper = new QueryWrapper<>();
//        Long id = BaseContext.getCurrentId();
//        wrapper.eq("user_id",id);
        List<Voucher> list = voucherService.list(wrapper);
        return Result.ok(list);
    }

    @GetMapping("getByUser")
    public Result getByUser() {
        QueryWrapper<VoucherOrder> wrapper = new QueryWrapper<>();
        Long id = BaseContext.getCurrentId();
        wrapper.eq("user_id", id);
        List<VoucherOrder> list = voucherOrderService.list(wrapper);

        ArrayList<Voucher> vouchers = new ArrayList<>();
        for (VoucherOrder voucherOrder : list) {
            Long voucherId = voucherOrder.getVoucherId();
            Voucher voucher = voucherService.getById(voucherId);
            vouchers.add(voucher);
        }
        return Result.ok(vouchers);
    }


    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Voucher voucher) {
        boolean b = voucherService.save(voucher);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Voucher voucher) {
        boolean b = voucherService.updateById(voucher);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = voucherService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = voucherService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(voucherService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<Voucher> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("title", name);
        }
        return Result.ok(voucherService.page(new Page<>(page, limit), queryWrapper));
    }

}

