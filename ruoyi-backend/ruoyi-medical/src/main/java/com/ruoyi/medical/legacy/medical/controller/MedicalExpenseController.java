package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.MedicalExpense;
import com.ruoyi.medical.legacy.medical.entity.vo.MedicalExpenseQueryVo;
import com.ruoyi.medical.legacy.medical.service.IMedicalExpenseService;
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
@Api(tags = "看诊收费控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/medical-expense")
public class MedicalExpenseController {

    @Autowired
    private IMedicalExpenseService medicalExpenseService;


    @ApiOperation("获取全部看诊收费列表")
    @GetMapping("/findAll")
    public Result findAll() {
        List<MedicalExpense> list = medicalExpenseService.list();
        return Result.ok(list);
    }

    // 分页 + 查询
    @ApiOperation("看诊收费列表分页查询")
    @GetMapping("/{page}/{limit}")
    public Result findMedicalExpenseByPageQuery(@PathVariable Long page,
                                                @PathVariable Long limit,
                                                MedicalExpenseQueryVo medicalExpenseQueryVo) {
        IPage<MedicalExpense> iPage = new Page<>(page, limit);
        iPage = medicalExpenseService.selectPage(iPage, medicalExpenseQueryVo);
        return Result.ok(iPage);
    }


    // 添加医生排班信息
    @ApiOperation("添加看诊收费信息")
    @PostMapping("addMedicalExpense")
    public Result addMedicalExpense(@RequestBody MedicalExpense medicalExpense) {
        boolean isSuccess = medicalExpenseService.save(medicalExpense);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 修改医生排班信息

    //1.根据id 去得到一个排班信息
    @ApiOperation("根据id 去得到一个看诊收费信息")
    @GetMapping("/findMedicalExpense/{id}")
    public Result findMedicalExpense(@PathVariable Long id) {
        MedicalExpense medicalExpense = medicalExpenseService.getById(id);
        return Result.ok(medicalExpense);
    }


    @ApiOperation("修改看诊收费信息")
    @PostMapping("updateMedicalExpense")
    public Result updateMedicalExpense(@RequestBody MedicalExpense medicalExpense) {
        boolean isSuccess = medicalExpenseService.updateById(medicalExpense);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id去移除一个看诊收费信息")
    @DeleteMapping("/removeMedicalExpense/{id}")
    public Result removeMedicalExpense(@PathVariable Long id) {
        boolean b = medicalExpenseService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 批量删除
    @ApiOperation("根据id去批量移除看诊收费信息")
    @DeleteMapping("/removeMedicalExpenseByIds")
    public Result removeMedicalExpenseByIds(@RequestBody List<Long> ids) {
        boolean isSuccess = medicalExpenseService.removeByIds(ids);
        if (isSuccess) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }
}
