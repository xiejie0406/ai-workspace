package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.medical.legacy.medical.entity.DoctorInfo;
import com.ruoyi.medical.legacy.model.vo.SysDoctorInfoQueryVo;
import com.ruoyi.medical.legacy.uniapp.entity.paramvo.paramIds;
import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.entity.vo.Excel1Vo;
import com.ruoyi.medical.legacy.medical.mapper.DoctorInfoMapper;
import com.ruoyi.medical.legacy.medical.service.IDoctorInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Api(tags = "医生信息控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/admin/doctor")
public class DoctorInfoController {

    @Resource
    private IDoctorInfoService doctorInfoService;

    @Autowired
    private DoctorInfoMapper doctorInfoMapper;


    /**
     * 导出接口--目前使用 apache.poi
     *
     *
     */
    @ApiOperation("导出表格")
    @GetMapping("/getExcel1")
    public void getExcel1(HttpServletResponse response) throws IOException, IllegalAccessException, InvocationTargetException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=doctors.xlsx");
        try (XSSFWorkbook book = new XSSFWorkbook()) {
            XSSFSheet sheet = book.createSheet("医生");
            String[] headers = {"姓名", "科室ID", "介绍", "科室", "详情", "图片"};
            XSSFRow heading = sheet.createRow(0);
            for (int c=0;c<headers.length;c++) heading.createCell(c).setCellValue(headers[c]);
            int r=1;
            for (DoctorInfo doctor:doctorInfoService.list()) {
                XSSFRow row=sheet.createRow(r++);
                String[] values={doctor.getName(),String.valueOf(doctor.getDeptId()),doctor.getIntroduction(),doctor.getDeptName(),doctor.getDetail(),doctor.getImage()};
                for (int c=0;c<values.length;c++) row.createCell(c).setCellValue(values[c] == null ? "" : values[c]);
            }
            book.write(response.getOutputStream());
        }
    }

    /**
     * excel 导入
     *
     * @param file
     * @throws Exception
     */
    @PostMapping("/import")
    public Result imp(MultipartFile file) throws Exception {
        InputStream in = file.getInputStream();

        //读取磁盘上已经存在的Excel文件
        XSSFWorkbook excel = new XSSFWorkbook(in);
        //读取Excel文件中的第一个Sheet页
        XSSFSheet sheet = excel.getSheetAt(0);

        //获取Sheet中最后一行的行号
        int lastRowNum = sheet.getLastRowNum();
        ArrayList<DoctorInfo> doctorInfos = new ArrayList<>();

//        从第二行开始读
        for (int i = 1; i <= lastRowNum; i++) {
            //获得某一行
            XSSFRow row = sheet.getRow(i);
            DoctorInfo doctorInfo = new DoctorInfo();

            //获得单元格对象

//            doctorInfo.setId(Long.valueOf(row.getCell(0).getStringCellValue()));
            doctorInfo.setName(row.getCell(0).getStringCellValue());
            doctorInfo.setDeptId(Long.valueOf(row.getCell(1).getStringCellValue()));
            doctorInfo.setDeptName(row.getCell(3).getStringCellValue());
            doctorInfo.setIntroduction(row.getCell(2).getStringCellValue());
            doctorInfo.setDetail(row.getCell(4).getStringCellValue());
            doctorInfo.setImage(row.getCell(5).getStringCellValue());
            doctorInfos.add(doctorInfo);
        }

        doctorInfoService.saveBatch(doctorInfos);

        //关闭资源
        in.close();
        excel.close();
        return Result.ok();
    }



//    /**
//     * 导出接口
//     */
//    @GetMapping("/export")
//    public void export(HttpServletResponse response) throws Exception {
//        // 从数据库查询出所有的数据
//        List<DoctorInfo> list = doctorInfoService.list();
//        // 通过工具类创建writer 写出到磁盘路径
////        ExcelWriter writer = ExcelUtil.getWriter(filesUploadPath + "/用户信息.xlsx");
//        // 在内存操作，写出到浏览器
//        ExcelWriter writer = ExcelUtil.getWriter(true);
//        //自定义标题别名
//        writer.addHeaderAlias("name", "医生名称");
//        writer.addHeaderAlias("deptName", "医生科室");
//        writer.addHeaderAlias("introduction", "医生简介");
//        writer.addHeaderAlias("image", "医生图片");
//        writer.addHeaderAlias("scheduleStart", "上班时间");
//        writer.addHeaderAlias("scheduleEnd", "下班时间");
//
//        // 一次性写出list内的对象到excel，使用默认样式，强制输出标题
//        writer.write(list, true);
//
//        // 设置浏览器响应的格式
//        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8");
//        String fileName = URLEncoder.encode("医生信息", "UTF-8");
//        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");
//
//        ServletOutputStream out = response.getOutputStream();
//        writer.flush(out, true);
//        out.close();
//        writer.close();
//
//    }

//    /**
//     * excel 导入
//     * @param file
//     * @throws Exception
//     */
//    @PostMapping("/import")
//    public Result imp(MultipartFile file) throws Exception {
//        InputStream inputStream = file.getInputStream();
//        ExcelReader reader = ExcelUtil.getReader(inputStream);
//        // 方式1：(推荐) 通过 javabean的方式读取Excel内的对象，但是要求表头必须是英文，跟javabean的属性要对应起来
////        List<User> list = reader.readAll(User.class);
//
//        // 方式2：忽略表头的中文，直接读取表的内容
//        List<List<Object>> list = reader.read(1);
//        List<User> users = CollUtil.newArrayList();
//        for (List<Object> row : list) {
//            User user = new User();
//            user.setUsername(row.get(0).toString());
//            user.setPassword(row.get(1).toString());
//            user.setNickname(row.get(2).toString());
//            user.setEmail(row.get(3).toString());
//            user.setPhone(row.get(4).toString());
//            user.setAddress(row.get(5).toString());
//            user.setAvatarUrl(row.get(6).toString());
//            users.add(user);
//        }
//
//        userService.saveBatch(users);
//        return Result.success(true);
//    }



    @PostMapping("getDoctor")
    public Result getAll(@RequestBody paramIds paramIds) {
        QueryWrapper<DoctorInfo> queryWrapper = new QueryWrapper<>();
        List<Long> ids = paramIds.getIds();
        if (ids.size() <= 0) {
            return Result.fail().message("休息中...");
        }
        queryWrapper.in("id", ids); // 根据 id 数组进行查询

List<DoctorInfo> doctorList = doctorInfoService.list(queryWrapper);
        return Result.ok(doctorList);
    }

    @GetMapping("getDoctorSchedule")
    public Result getDoctorSchedule(@RequestParam("time") @DateTimeFormat(pattern = "yyyy-MM-dd") Date time,Long deptId) {
        // 将 java.util.Date 转换为 java.time.LocalDate
        LocalDate localDate = time.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        // 获取一天的开始时间，即当天的 00:00:00
        LocalDateTime startOfDay = LocalDateTime.of(localDate, LocalTime.MIN);
        // 获取一天的结束时间，即当天的 23:59:59.999999999
        LocalDateTime endOfDay = LocalDateTime.of(localDate, LocalTime.MAX);

          List<DoctorInfo> list = doctorInfoService.attachDepartmentNames(doctorInfoMapper.getDoctorSchedule(startOfDay,endOfDay,deptId));
          return Result.ok(list);

    }

    // 新增或者更新
    @ApiOperation("添加")
    @PostMapping("/add")
    public Result add(@RequestBody DoctorInfo doctorInfo) {
        boolean b = doctorInfoService.save(doctorInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    // 新增或者更新
    @ApiOperation("修改实现")
    @PostMapping("/update")
    public Result update(@RequestBody DoctorInfo doctorInfo) {
        boolean b = doctorInfoService.updateById(doctorInfo);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("根据id 去删除一条数据")
    @DeleteMapping("/removeById/{id}")
    public Result removeById(@PathVariable Long id) {
        boolean b = doctorInfoService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }

    @ApiOperation("批量删除")
    @DeleteMapping("/removeBatchByIds")
    public Result deleteBatch(@RequestBody List<Long> ids) {
        boolean b = doctorInfoService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id 去获取一条数据")
    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return Result.ok(doctorInfoService.getById(id));
    }

    @ApiOperation("分页和条件查询")
    @GetMapping("/{page}/{limit}")
    public Result findDoctorInfoByPageQuery(@ApiParam("第几页") @PathVariable Long page,
                                            @PathVariable Long limit,
                                            SysDoctorInfoQueryVo sysDoctorInfoQueryVo) {
        // 1.创建分页对象
        IPage<DoctorInfo> p1 = new Page<DoctorInfo>(page, limit);
        // 2.调用方法
        p1 = this.doctorInfoService.selectPage(p1, sysDoctorInfoQueryVo);
        // 3.返回
        return Result.ok(p1);
    }

    @ApiOperation("根据科室名查询")
    @GetMapping("/findInfo/{name}")
    public Result findDoctorInfoByDept(@PathVariable String name) {
        List<DoctorInfo> doctorInfos = doctorInfoService.listByDepartmentName(name);

        return Result.ok(doctorInfos);
    }
}

