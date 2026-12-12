package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.ruoyi.medical.legacy.model.vo.PatientVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.service.PatientService;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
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
@Api(tags = "病人信息管理")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/patient")
public class PatientController {
    @Resource
    private PatientService patientService;


    @ApiOperation("根据用户ID查询数据")
    @GetMapping("/getInfoByUserId")
    public Result getInfoByUserId(){
        Long currentId = BaseContext.getCurrentId();
        List<Patient> patientList = patientService.getInfoByUserId(currentId);
        return Result.ok(patientList);
    }


    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody Patient patient) {
        boolean b = patientService.save(patient);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody Patient patient) {
        boolean b = patientService.updateById(patient);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {

        boolean b = patientService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @GetMapping("/removeByIdU/{id}")
    public Result removeByIdU(@PathVariable Long id) {

        boolean b = patientService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = patientService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(patientService.getById(id));
    }


    // 分页和条件查询
    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findAppointmentInfoByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                                 @PathVariable Long limit,
                                                 PatientVo patientVo) {
        // 1.创建分页对象
        IPage<Patient> p1 = new Page<Patient>(page, limit);
        // 2.调用方法
        p1 = this.patientService.selectPage(p1, patientVo);
        // 3.返回
        return Result.ok(p1);
    }

    @ApiOperation("查询全部")
    @GetMapping("/findAll")
    public Result findAll(){

        List<Patient> patients = patientService.list();

        return Result.ok(patients);
    }
}

