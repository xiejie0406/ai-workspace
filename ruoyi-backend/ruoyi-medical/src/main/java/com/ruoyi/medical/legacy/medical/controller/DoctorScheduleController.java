package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;


import com.ruoyi.medical.legacy.medical.entity.DoctorSchedule;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorScheduleQueryVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.service.IDoctorScheduleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author yejirong
 * @since 2024-03-20
 */


@Api(tags = "医生排班控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/doctor-schedule")
public class DoctorScheduleController {

    @Autowired
    private IDoctorScheduleService doctorScheduleService;


    @ApiOperation("获取全部医生排班列表")
    @GetMapping("/getAll")
    public Result getAll(@RequestParam("time") @DateTimeFormat(pattern = "yyyy-MM-dd") Date time) {

        QueryWrapper<DoctorSchedule> queryWrapper = new QueryWrapper<>();

//        TODO 查询一天的排班 gt大于一天的开始时间 lt小于一天的结束时间
        LocalDate localDate = time.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        // 获取一天的开始时间，即当天的 00:00:00
        LocalDateTime startOfDay = LocalDateTime.of(localDate, LocalTime.MIN);

        // 获取一天的结束时间，即当天的 23:59:59.999999999
        LocalDateTime endOfDay = LocalDateTime.of(localDate, LocalTime.MAX);
        if(startOfDay!=null){
            queryWrapper.gt("schedule_start",startOfDay);
        }
        if(startOfDay!=null){
            queryWrapper.lt("schedule_end",endOfDay);
        }


        List<DoctorSchedule> list = doctorScheduleService.list(queryWrapper);
        return Result.ok(list);
    }


    // 分页 + 查询
    @ApiOperation("医生排班分页查询")
    @GetMapping("/{page}/{limit}")
    public Result findDoctorScheduleByPageQuery(@PathVariable Long page,
                                      @PathVariable Long limit,
                                      DoctorScheduleQueryVo doctorScheduleQueryVo){
        IPage<DoctorSchedule> iPage = new Page<>(page,limit);
        iPage=doctorScheduleService.selectPage(iPage,doctorScheduleQueryVo);
        return Result.ok(iPage);
    }


    // 添加医生排班信息
    @ApiOperation("添加医生排班信息")
    @PostMapping("addDoctorSchedule")
    public Result addDoctorSchedule(@RequestBody DoctorSchedule doctorSchedule){
        boolean isSuccess = doctorScheduleService.save(doctorSchedule);
        if (isSuccess)
        {
            return Result.ok();
        }
        else
        {
            return Result.fail();
        }
    }

    // 修改医生排班信息

    //1.根据id 去得到一个排班信息
    @ApiOperation("根据id 去得到一个排班信息")
    @GetMapping("/findDoctorSchedule/{id}")
    public Result findDoctorSchedule(@PathVariable Long id)
    {
        DoctorSchedule doctorSchedule = doctorScheduleService.getById(id);
        return Result.ok(doctorSchedule);
    }


    @ApiOperation("修改医生排班信息")
    @PostMapping("updateDoctorSchedule")
    public Result updateRole(@RequestBody DoctorSchedule doctorSchedule)
    {
        boolean isSuccess = doctorScheduleService.updateById(doctorSchedule);
        if (isSuccess)
        {
            return Result.ok();
        }
        else
        {
            return Result.fail();
        }
    }

    @ApiOperation("根据id去移除一个排班信息")
    @DeleteMapping("/removeDoctorSchedule/{id}")
    public Result removeDoctorSchedule(@PathVariable Long id){
        boolean b = doctorScheduleService.removeById(id);
        if (b)
        {
            return Result.ok();
        }
        else
        {
            return Result.fail();
        }
    }

    // 批量删除
    @ApiOperation("根据id去批量移除排班信息")
    @DeleteMapping("/removeDoctorScheduleByIds")
    public Result removeDoctorScheduleByIds(@RequestBody List<Long> ids){
        boolean isSuccess = doctorScheduleService.removeByIds(ids);
        if (isSuccess)
        {
            return Result.ok();
        }
        else
        {
            return Result.fail();
        }
    }



}


