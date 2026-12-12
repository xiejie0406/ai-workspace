package com.ruoyi.medical.legacy.medical.controller;


import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import io.swagger.annotations.ApiOperation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.medical.service.IArticleService;
import com.ruoyi.medical.legacy.medical.entity.Article;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-25
 */
@Api(tags = "文章控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/article")
public class ArticleController {

    @Resource
    private IArticleService articleService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    private static final String articleKey = "medical:article:all";


    @ApiOperation("全部")
    @GetMapping("/All")
    public Result All() {
        return Result.ok(articleService.list());
    }

    //获取锁
    private Boolean getLock(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10L, TimeUnit.MINUTES));
    }

    //释放锁
    private void delLock(String key) {
        stringRedisTemplate.delete(key);
    }

// 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Article article) {
        boolean b = articleService.save(article);
        if (b) {
            // 2.删除缓存
            stringRedisTemplate.delete(articleKey);
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新

@ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Article article) {
        boolean b = articleService.updateById(article);
        if (b) {
            // 2.删除缓存
            stringRedisTemplate.delete(articleKey);
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

@ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = articleService.removeById(id);
        if (b) {
            // 2.删除缓存
            stringRedisTemplate.delete(articleKey);
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

@ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = articleService.removeByIds(ids);
        if (b) {
            // 2.删除缓存
            stringRedisTemplate.delete(articleKey);
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(articleService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findPage(@PathVariable Long page,
                           @PathVariable Long limit,
                           @RequestParam(defaultValue = "") String name) {
        QueryWrapper<Article> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        if (!"".equals(name)) {
            queryWrapper.like("title", name);
        }
        return Result.ok(articleService.page(new Page<>(page, limit), queryWrapper));
    }

}

