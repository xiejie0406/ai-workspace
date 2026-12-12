package com.ruoyi.medical.legacy.echarts.controller;

import com.ruoyi.medical.legacy.system.common.Result;
import com.ruoyi.medical.legacy.medical.entity.vo.AppointmentEchartVo;
import com.ruoyi.medical.legacy.medical.entity.vo.DoctorCount;
import com.ruoyi.medical.legacy.medical.entity.vo.NucleicVo;
import com.ruoyi.medical.legacy.medical.mapper.AppointmentInfoMapper;
import com.ruoyi.medical.legacy.medical.mapper.DoctorInfoMapper;
import com.ruoyi.medical.legacy.medical.mapper.NucleicMapper;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * echarts图表的使用
 *
 */
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/echarts")
public class echartsController {


    @Autowired
    private DoctorInfoMapper doctorInfoMapper;

    @Autowired
    private NucleicMapper nucleicMapper;

    @Autowired
    private AppointmentInfoMapper appointmentInfoMapper;


    @ApiOperation("查询")
    @GetMapping("/getNucleic")
    public Result getNucleic() {
        List<NucleicVo> vo= nucleicMapper.getNucleicCount();
        List<String> names = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (NucleicVo nucleicVo : vo) {
            if (nucleicVo.getWeek()!=null){
                names.add(nucleicVo.getWeek());
                counts.add(nucleicVo.getCount());
            }

        }
        HashMap<String, Object> map = new HashMap<>();
        map.put("names",names);
        map.put("counts",counts);

        return Result.ok(map);
    }



    @ApiOperation("查询每个部门的医生个数")
    @GetMapping("/getDoctor")
    public Result getDoctorCounts() {
        List<DoctorCount> doctorCounts = doctorInfoMapper.getDoctorCount();

//        部门
        List<String> names = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (DoctorCount doctorCount : doctorCounts) {
            names.add(doctorCount.getName());
            counts.add(doctorCount.getCount());
        }
        HashMap<String, Object> map = new HashMap<>();
        map.put("names",names);
        map.put("counts",counts);

        return Result.ok(map);
    }


//    查询进7天的挂号预约人数
    @GetMapping("/getAppointment")
    public Result getAppointmentInfoCounts() {
        List<AppointmentEchartVo> vo = appointmentInfoMapper.getAppointmentInfoCounts();

        List<String> weeks = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (AppointmentEchartVo appointmentEchartVo : vo) {
            weeks.add(appointmentEchartVo.getWeeks());
            counts.add(appointmentEchartVo.getCounts());
        }

        HashMap<String, Object> map = new HashMap<>();
        map.put("weeks",weeks);
        map.put("counts",counts);

        return Result.ok(map);
    }


}
