package com.ruoyi.medical.legacy.uniapp.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;
import io.swagger.annotations.ApiOperation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.uniapp.service.IHpvCategoryService;
import com.ruoyi.medical.legacy.uniapp.entity.HpvCategory;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-28
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/hpv-category")
        public class HpvCategoryController {
    
@Resource
private IHpvCategoryService hpvCategoryService;


    @GetMapping("getAll")
    public Result getAll(){
        List<HpvCategory> list = hpvCategoryService.list();
        return Result.ok(list);
    }

// 新增或者更新
@ApiOperation("添加")
@PostMapping("/add")
public Result add(@RequestBody HpvCategory hpvCategory) {
    boolean b =  hpvCategoryService.save(hpvCategory);
    if (b) {
        return Result.ok();
    } else {
        return Result.fail();
    }
}

// 新增或者更新
@ApiOperation("修改实现")
@PostMapping("/update")
public Result update(@RequestBody HpvCategory hpvCategory) {
    boolean b =  hpvCategoryService.updateById(hpvCategory);
    if (b) {
        return Result.ok();
    } else {
        return Result.fail();
    }
}

@ApiOperation("根据id 去删除一条数据")
@DeleteMapping("/removeById/{id}")
public Result removeById(@PathVariable Long id) {
    boolean b =  hpvCategoryService.removeById(id);
    if (b) {
        return Result.ok();
    } else {
        return Result.fail();
    }
}

@ApiOperation("批量删除")
@DeleteMapping("/removeBatchByIds")
public Result deleteBatch(@RequestBody List<Long> ids) {
    boolean b = hpvCategoryService.removeByIds(ids);
    if (b) {
        return Result.ok();
    } else {
        return Result.fail();
    }
}


@ApiOperation("根据id 去获取一条数据")
@GetMapping("/findById/{id}")
public Result findById(@PathVariable Long id) {
    return Result.ok(hpvCategoryService.getById(id));
}

@ApiOperation("分页和条件查询")
@GetMapping("/{page}/{limit}")
public Result findPage(@PathVariable Long page,
                       @PathVariable Long limit,
                       @RequestParam(defaultValue = "") String name) {
    QueryWrapper<HpvCategory> queryWrapper = new QueryWrapper<>();
    queryWrapper.orderByDesc("id");
    if (!"".equals(name)) {
        queryWrapper.like("name", name);
    }
    return Result.ok(hpvCategoryService.page(new Page<>(page, limit), queryWrapper));
}

}

