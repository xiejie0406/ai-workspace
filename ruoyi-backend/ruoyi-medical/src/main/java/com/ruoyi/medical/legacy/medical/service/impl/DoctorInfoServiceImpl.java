package com.ruoyi.medical.legacy.medical.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.medical.legacy.medical.entity.DoctorInfo;
import com.ruoyi.medical.legacy.model.vo.SysDoctorInfoQueryVo;
import com.ruoyi.medical.legacy.medical.mapper.DoctorInfoMapper;
import com.ruoyi.medical.legacy.medical.service.IDoctorInfoService;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.medical.service.IDeptService;
import com.ruoyi.medical.legacy.medical.entity.Dept;
import com.ruoyi.common.exception.ServiceException;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-19
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class DoctorInfoServiceImpl extends ServiceImpl<DoctorInfoMapper, DoctorInfo> implements IDoctorInfoService {
    private final IDeptService departments;
    public DoctorInfoServiceImpl(IDeptService departments) {this.departments=departments;}
    @Override
    public IPage<DoctorInfo> selectPage(IPage<DoctorInfo> p1, SysDoctorInfoQueryVo sysDoctorInfoQueryVo) {
        IPage<DoctorInfo> page=this.baseMapper.selectPage(p1,sysDoctorInfoQueryVo);
        attachDepartmentNames(page.getRecords());
        return page;
    }

    @Override
    @Transactional(transactionManager="medicalTransactionManager",rollbackFor=Exception.class)
    public boolean save(DoctorInfo doctor) {
        resolveDepartmentForWrite(doctor);
        return super.save(doctor);
    }

    @Override
    @Transactional(transactionManager="medicalTransactionManager",rollbackFor=Exception.class)
    public boolean updateById(DoctorInfo doctor) {
        if(doctor.getDeptId()==null && doctor.getId()!=null) {
            DoctorInfo current=super.getById(doctor.getId());
            if(current==null) return false;
            doctor.setDeptId(current.getDeptId());
        }
        resolveDepartmentForWrite(doctor);
        return super.updateById(doctor);
    }

    @Override
    @Transactional(transactionManager="medicalTransactionManager",rollbackFor=Exception.class)
    public boolean saveBatch(Collection<DoctorInfo> doctors,int batchSize) {
        for(DoctorInfo doctor:doctors) resolveDepartmentForWrite(doctor);
        return super.saveBatch(doctors,batchSize);
    }

    private void resolveDepartmentForWrite(DoctorInfo doctor) {
        if(doctor.getDeptId()==null) throw new ServiceException("请选择有效科室编号",400);
        Dept department=departments.getById(doctor.getDeptId());
        if(department==null) throw new ServiceException("科室不存在或已删除",400);
        doctor.setDeptName(department.getName());
    }

    @Override public DoctorInfo getById(Serializable id) {
        DoctorInfo doctor=super.getById(id);
        if(doctor!=null) attachDepartmentNames(List.of(doctor));
        return doctor;
    }
    @Override public List<DoctorInfo> list(Wrapper<DoctorInfo> query) {return attachDepartmentNames(super.list(query));}
    @Override public List<DoctorInfo> list() {return list(new QueryWrapper<>());}

    @Override public List<DoctorInfo> attachDepartmentNames(List<DoctorInfo> doctors) {
        List<Long> ids=doctors.stream().map(DoctorInfo::getDeptId).filter(java.util.Objects::nonNull).distinct().toList();
        if(ids.isEmpty()) return doctors;
        Map<Long,String> names=departments.listByIds(ids).stream().filter(dept->dept.getName()!=null).collect(Collectors.toMap(Dept::getId,Dept::getName));
        for(DoctorInfo doctor:doctors) {
            String name=names.get(doctor.getDeptId());
            if(name!=null) doctor.setDeptName(name);
        }
        return doctors;
    }

    @Override public List<DoctorInfo> listByDepartmentName(String name) {
        List<Long> ids=departments.list(new QueryWrapper<Dept>().eq("name",name)).stream().map(Dept::getId).toList();
        QueryWrapper<DoctorInfo> query=new QueryWrapper<>();
        if(ids.isEmpty()) query.eq("dept_name",name); // 兼容尚无规范科室记录的旧文本关联。
        else query.in("dept_id",ids);
        return list(query);
    }



}
