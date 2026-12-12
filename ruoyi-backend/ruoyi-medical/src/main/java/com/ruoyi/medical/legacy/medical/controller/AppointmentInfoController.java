package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.ruoyi.medical.legacy.medical.entity.AppointmentInfo;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.ruoyi.medical.legacy.model.vo.SysAppointmentInfoQueryVo;
import com.ruoyi.medical.legacy.uniapp.entity.paramvo.AddAppointmentVo;
import com.ruoyi.medical.legacy.uniapp.entity.paramvo.HpvVo;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentHpvVo;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentInfoVo;
import com.ruoyi.medical.legacy.medical.service.IAppointmentInfoService;
import com.ruoyi.medical.legacy.medical.service.PatientService;
import com.ruoyi.medical.legacy.system.util.BaseContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Api(tags = "挂号预约控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/appointment")
public class AppointmentInfoController {


    @Autowired
    private PatientService patientService;

    @Resource
    private IAppointmentInfoService appointmentInfoService;

//    根据挂号时间进行查询
    @GetMapping("getAll/{id}/{index}")
    public Result getAll(@PathVariable Long id,@PathVariable Long index){
//        QueryWrapper<AppointmentInfo> wrapper = new QueryWrapper<>();
//        wrapper.eq("user_id",id);

//        今天
        String s = LocalDate.now().toString();
//        明天
        String s1 = LocalDate.now().plusDays(1).toString();

System.out.println("s1 = " + s1);
        String time =null;
        if (index==1){
            time = s;
        } else if (index==2){
            time = s1;
        } else{
            time=null;
        }
        List<AppointmentInfoVo> list = appointmentInfoService.getbyDocDeptAppointmentInfo(id,time);
        return Result.ok(list);

    }


    @GetMapping("getHpvinfo")
    public Result getHpvinfo(){
        List<AppointmentHpvVo> list = appointmentInfoService.getbyHpvAppointment();
        return Result.ok(list);
    }


    // 新增或者更新
    @ApiOperation("添加hpv")
    @PostMapping("/add")
    public Result add(@RequestBody HpvVo hpvVo) {

        String name = hpvVo.getName();
        String phone = hpvVo.getPhone();
        String idCard = hpvVo.getIdCard();
        Integer gender = "男".equals(hpvVo.getGender()) ? 1 : 0;
        Long currentId = BaseContext.getCurrentId();


        Patient patient = new Patient(name, gender ,phone ,idCard,currentId);

boolean save = patientService.save(patient);
        if (!save){

}

        Date app_date = hpvVo.getApp_date();
        String price = hpvVo.getPrice();
        String type = hpvVo.getType();
        String hId = hpvVo.getHpvId();

AppointmentInfo appointmentInfo =new AppointmentInfo();
        appointmentInfo.setTime(app_date);
        appointmentInfo.setMoney(price);
        appointmentInfo.setType(type);
        appointmentInfo.setPId(patient.getOpatientId());
        appointmentInfo.setHId(Long.valueOf(hId));
        appointmentInfo.setUserId(currentId);
        appointmentInfo.setName(name);
        appointmentInfo.setStatus(1);
        boolean b = appointmentInfoService.save(appointmentInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    // 新增或者更新
    @ApiOperation("添加hpv")
    @PostMapping("/add1")
    public Result add1(@RequestBody AppointmentInfo appointmentInfo) {

        boolean b = appointmentInfoService.save(appointmentInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/addAppointment")
    public Result addAppointment(@RequestBody AddAppointmentVo addAppointmentVo) {

        String name = addAppointmentVo.getName();
        String docname = addAppointmentVo.getDocname();
        Date app_date = addAppointmentVo.getApp_date();
        String price = addAppointmentVo.getPrice();
        String pId = addAppointmentVo.getPatientId();
        Long did = addAppointmentVo.getDid();
        String number = addAppointmentVo.getNumber();

AppointmentInfo appointmentInfo =new AppointmentInfo();
        appointmentInfo.setName(name);
        appointmentInfo.setTime(app_date);
        appointmentInfo.setMoney(price);
        appointmentInfo.setPId(Long.parseLong(pId));
        appointmentInfo.setDId(did);
        appointmentInfo.setType("普通门诊");
        appointmentInfo.setNumber(number);
        appointmentInfo.setMoney("待统计");
        appointmentInfo.setStatus(1);

        Long currentId = BaseContext.getCurrentId();
        appointmentInfo.setUserId(currentId);
        boolean b = appointmentInfoService.save(appointmentInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody AppointmentInfo appointmentInfo) {
        boolean b = appointmentInfoService.updateById(appointmentInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = appointmentInfoService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = appointmentInfoService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(appointmentInfoService.getById(id));
    }

/* @ApiOperation("分页和条件查询")
@GetMapping("/{page}/{limit}")
public Result findPage(@PathVariable Long page,
                       @PathVariable Long limit,
                       @RequestParam(defaultValue = "") String name) {
    QueryWrapper<AppointmentInfo> queryWrapper = new QueryWrapper<>();
    queryWrapper.orderByDesc("id");
    if (!"".equals(name)) {
        queryWrapper.like("name", name);
    }
    return Result.ok(appointmentInfoService.page(new Page<>(page, limit), queryWrapper));
} */

    // 分页和条件查询
    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findAppointmentInfoByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                          @PathVariable Long limit,
                                          SysAppointmentInfoQueryVo sysAppointmentInfoQueryVo) {
        // 1.创建分页对象
        IPage<AppointmentInfo> p1 = new Page<AppointmentInfo>(page, limit);
        // 2.调用方法
        p1 = this.appointmentInfoService.selectPage(p1, sysAppointmentInfoQueryVo);
        // 3.返回
        return Result.ok(p1);
    }

}

