package com.ruoyi.medical.legacy.uniapp.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

import io.swagger.annotations.ApiOperation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.uniapp.service.IArticleDetailService;
import com.ruoyi.medical.legacy.uniapp.entity.ArticleDetail;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-04-05
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/article-detail")
public class ArticleDetailController {

    @Resource
    private IArticleDetailService articleDetailService;

    @GetMapping("getByArticleId/{id}")
    public Result getByArticleId(@PathVariable Long id) {
        ArticleDetail detail = articleDetailService.getById(id);
        return Result.ok(detail);
    }

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody ArticleDetail articleDetail) {
        boolean b = articleDetailService.save(articleDetail);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody ArticleDetail articleDetail) {
        boolean b = articleDetailService.updateById(articleDetail);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = articleDetailService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = articleDetailService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(articleDetailService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<ArticleDetail> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("title", name);
        }
        return Result.ok(articleDetailService.page(new Page<>(page, limit), queryWrapper));
    }
}

