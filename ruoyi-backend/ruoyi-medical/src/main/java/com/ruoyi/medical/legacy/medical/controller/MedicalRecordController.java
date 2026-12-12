package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.MedicalRecord;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalRecordQueryVo;
import com.ruoyi.medical.legacy.medical.service.IMedicalRecordService;
import com.ruoyi.medical.legacy.system.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */
@Api(tags = "看诊记录控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/medical-record")
public class MedicalRecordController {

    @Autowired
    private IMedicalRecordService medicalRecordService;


    @ApiOperation("获取全部看诊记录列表")
    @GetMapping("/findAll")
    public Result findAll() {
        List<MedicalRecord> list = medicalRecordService.list();
        return Result.ok(list);
    }

    // 分页 + 查询
    @ApiOperation("看诊记录分页查询")
    @GetMapping("/{page}/{limit}")
    public Result findMedicalRecordByPageQuery(@PathVariable Long page,
                                               @PathVariable Long limit,
                                               MedicalRecordQueryVo doctorScheduleQueryVo) {
        IPage<MedicalRecord> iPage = new Page<>(page, limit);
        iPage = medicalRecordService.selectPage(iPage, doctorScheduleQueryVo);
        return Result.ok(iPage);
    }


    // 添加看诊记录信息
    @ApiOperation("添加看诊记录信息")
    @PostMapping("addMedicalRecord")
    public Result addMedicalRecord(@RequestBody MedicalRecord doctorSchedule) {
        boolean isSuccess = medicalRecordService.save(doctorSchedule);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 修改看诊记录信息

    //1.根据id 去得到一个看诊记录信息
    @ApiOperation("根据id 去得到一个看诊记录信息")
    @GetMapping("/findMedicalRecord/{id}")
    public Result findMedicalRecord(@PathVariable Long id) {
        MedicalRecord medicalRecord = medicalRecordService.getById(id);
        return Result.ok(medicalRecord);
    }


    @ApiOperation("修改看诊记录信息")
    @PostMapping("updateMedicalRecord")
    public Result updateMedicalRecord(@RequestBody MedicalRecord medicalRecord) {
        boolean isSuccess = medicalRecordService.updateById(medicalRecord);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id去移除一个看诊记录信息")
    @DeleteMapping("/removeMedicalRecord/{id}")
    public Result removeMedicalRecord(@PathVariable Long id) {
        boolean b = medicalRecordService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 批量删除
    @ApiOperation("根据id去批量移除看诊记录信息")
    @DeleteMapping("/removeMedicalRecordByIds")
    public Result removeMedicalRecordByIds(@RequestBody List<Long> ids) {
        boolean isSuccess = medicalRecordService.removeByIds(ids);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }
}
