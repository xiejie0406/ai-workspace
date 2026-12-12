package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.Hospitalization;
import com.ruoyi.medical.legacy.medical.entity.vo.HospitalizationVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.service.HospitalizationService;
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
 * @author Wo
 * @since 2024-03-21
 */
@Api(tags = "住院信息")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/hospitalization")
public class HospitalizationController {
    @Resource
    private HospitalizationService hospitalizationService;

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Hospitalization hospitalization) {
        boolean b = hospitalizationService.save(hospitalization);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Hospitalization hospitalization) {
        boolean b = hospitalizationService.updateById(hospitalization);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = hospitalizationService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result removeByIds(@RequestBody List<Long> ids) {
        boolean b = hospitalizationService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(hospitalizationService.getById(id));
    }


    // 分页和条件查询
    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findAppointmentInfoByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                                 @PathVariable Long limit,
                                                 HospitalizationVo hospitalizationVo) {
        // 1.创建分页对象
        IPage<Hospitalization> p1 = new Page<Hospitalization>(page, limit);
        // 2.调用方法
        p1 = this.hospitalizationService.selectPage(p1, hospitalizationVo);
        // 3.返回
        return Result.ok(p1);
    }

    @ApiOperation("查询全部")
    @GetMapping("/findAll")
    public Result findAll(){

        List<Hospitalization> hospitalizations = hospitalizationService.list();

        return Result.ok(hospitalizations);
    }

    @ApiOperation("根据数组查询数据")
    @PostMapping("/findInfo")
    public Result findInfo(){

//        List<Hospitalization> hospitalizationList = hospitalizationService.listByIds(list);
        List<Hospitalization> hospitalizationList = hospitalizationService.list();

        return Result.ok(hospitalizationList);
    }
}

