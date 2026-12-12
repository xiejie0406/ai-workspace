package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.Dept;
import com.ruoyi.medical.legacy.model.vo.SysDeptQueryVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.service.IDeptService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Api(tags = "科室分类控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/dept")
public class DeptController {

    @Resource
    private IDeptService deptService;

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Dept dept) {
        boolean b = deptService.save(dept);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

//    令牌桶限流

@GetMapping("all")
    public Result getAll(){
        List<Dept> list = deptService.list();
        return Result.ok(list);
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Dept dept) {
        boolean b = deptService.updateById(dept);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = deptService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = deptService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(deptService.getById(id));
    }


    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findDeptByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                      @PathVariable Long limit,
                                      SysDeptQueryVo sysDeptQueryVo) {
        // 1.创建分页对象
        IPage<Dept> p1 = new Page<Dept>(page, limit);
        // 2.调用方法
        p1 = this.deptService.selectPage(p1, sysDeptQueryVo);
        // 3.返回
        return Result.ok(p1);

    }
}
