package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.ruoyi.medical.legacy.medical.entity.Consultation;
import com.ruoyi.medical.legacy.medical.entity.vo.ConsultationVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.entity.vo.mailVo;
import com.ruoyi.medical.legacy.medical.service.ConsultationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author Wo
 * @since 2024-03-21
 */
@Api(tags = "咨询管理")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/consultation")
public class ConsultationController {
    @Resource
    private ConsultationService consultationService;

    

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Consultation consultation) {
        return consultationService.save(consultation) ? Result.ok().message("问诊记录已保存，原邮件通道未接入，未发送邮件") : Result.fail();
    }


    @PostMapping("/addInfo")
    public Result addInfo(@RequestBody Consultation consultation) {
        boolean b = consultationService.save(consultation);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Consultation consultation) {
        boolean b = consultationService.updateById(consultation);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = consultationService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result removeByIds(@RequestBody List<Long> ids) {
        boolean b = consultationService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(consultationService.getById(id));
    }


    // 分页和条件查询
    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findAppointmentInfoByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                                 @PathVariable Long limit,
                                                 ConsultationVo consultationVo) {
        // 1.创建分页对象
        IPage<Consultation> p1 = new Page<Consultation>(page, limit);
        // 2.调用方法
        p1 = this.consultationService.selectPage(p1, consultationVo);
        // 3.返回
        return Result.ok(p1);
    }
}

