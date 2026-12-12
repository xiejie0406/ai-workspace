package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

import io.swagger.annotations.ApiOperation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.medical.service.IDeptDetailsService;
import com.ruoyi.medical.legacy.medical.entity.DeptDetails;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-23
 */
@Api(tags = "科室详情控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/Deptdetail")
public class DeptDetailsController {

    @Resource
    private IDeptDetailsService deptDetailsService;


    // 新增或者更新
    @ApiOperation("全部")
    @GetMapping("/All")
    public Result All(Long id) {
//        根据科室id查询
        QueryWrapper<DeptDetails> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("dept_id",id);
        List<DeptDetails> list = deptDetailsService.list(queryWrapper);
        return Result.ok(list);
    }

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody DeptDetails deptDetails) {
        boolean b = deptDetailsService.save(deptDetails);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody DeptDetails deptDetails) {
        boolean b = deptDetailsService.updateById(deptDetails);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = deptDetailsService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = deptDetailsService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(deptDetailsService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<DeptDetails> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("name", name);
        }
        return Result.ok(deptDetailsService.page(new Page<>(page, limit), queryWrapper));
    }

}

