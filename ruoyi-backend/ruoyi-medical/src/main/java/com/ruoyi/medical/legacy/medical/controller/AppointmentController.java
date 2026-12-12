package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

import io.swagger.annotations.ApiOperation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.medical.service.IAppointmentService;
import com.ruoyi.medical.legacy.medical.entity.Appointment;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
@Api(tags = "体检预约控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/appointment")
public class AppointmentController {

    @Resource
    private IAppointmentService appointmentService;

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Appointment appointment) {

        Long currentId = BaseContext.getCurrentId();
        appointment.setUserId(currentId);

        boolean b = appointmentService.save(appointment);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 查询所有
    @ApiOperation("查询所有")
    @GetMapping("/findAll")
    public Result findAll() {
        QueryWrapper<Appointment> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");
        List<Appointment> list = appointmentService.list(wrapper);
        return Result.ok(list);
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Appointment appointment) {
        boolean b = appointmentService.updateById(appointment);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = appointmentService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = appointmentService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(appointmentService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<Appointment> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("name", name);
        }
        return Result.ok(appointmentService.page(new Page<>(page, limit), queryWrapper));
    }

}

