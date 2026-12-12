package com.ruoyi.medical.legacy.uniapp.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.uniapp.entity.Nucleic;
import com.ruoyi.medical.legacy.uniapp.service.INucleicService;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-04-02
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/nucleic")
public class NucleicController {

    @Resource
    private INucleicService nucleicService;

    @GetMapping("getAll")
    public Result getAll() {
        QueryWrapper<Nucleic> wrapper = new QueryWrapper<>();
        Long id = BaseContext.getCurrentId();
        wrapper.eq("user_id", id);
        wrapper.orderByDesc("id");
        List<Nucleic> list = nucleicService.list(wrapper);
        return Result.ok(list);
    }

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Nucleic nucleic) {
        Long id = BaseContext.getCurrentId();
        nucleic.setUserId(id);
        nucleic.setType("常规");
        boolean b = nucleicService.save(nucleic);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Nucleic nucleic) {
        boolean b = nucleicService.updateById(nucleic);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = nucleicService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = nucleicService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(nucleicService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<Nucleic> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("name", name);
        }
        return Result.ok(nucleicService.page(new Page<>(page, limit), queryWrapper));
    }

}

