package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.medical.legacy.medical.entity.*;
import com.ruoyi.medical.legacy.medical.mapper.DoctorInfoMapper;
import com.ruoyi.medical.legacy.medical.service.IDeptService;
import com.ruoyi.medical.legacy.medical.service.impl.DoctorInfoServiceImpl;
import com.ruoyi.common.exception.ServiceException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

@SuppressWarnings({"unchecked","rawtypes"})
class MedicalDoctorDepartmentCompatibilityTest {
    private Dept department() {Dept dept=new Dept();dept.setId(3L);dept.setName("医疗验收-内科");return dept;}
    private DoctorInfoServiceImpl service(IDeptService departments,DoctorInfoMapper mapper) {
        var service=new DoctorInfoServiceImpl(departments);ReflectionTestUtils.setField(service,"baseMapper",mapper);return service;
    }
    @Test void saveAndPartialUpdateDeriveDepartmentNameFromTheValidDepartmentId() {
        IDeptService departments=mock(IDeptService.class);when(departments.getById(3L)).thenReturn(department());
        DoctorInfoMapper mapper=mock(DoctorInfoMapper.class);when(mapper.insert(any(DoctorInfo.class))).thenReturn(1);when(mapper.updateById(any(DoctorInfo.class))).thenReturn(1);
        var service=service(departments,mapper);
        DoctorInfo doctor=new DoctorInfo();doctor.setDeptId(3L);doctor.setDeptName("客户端不可信名称");
        assertThat(service.save(doctor)).isTrue();assertThat(doctor.getDeptName()).isEqualTo("医疗验收-内科");
        doctor.setId(1L);when(mapper.selectById(1L)).thenReturn(doctor);
        DoctorInfo partial=new DoctorInfo();partial.setId(1L);partial.setName("修改后的医生");
        assertThat(service.updateById(partial)).isTrue();assertThat(partial.getDeptId()).isEqualTo(3L);
        assertThat(partial.getDeptName()).isEqualTo("医疗验收-内科");
    }
    @Test void oldNullDepartmentNameRowsAreReadableAndSearchableWithoutWritingThem() {
        IDeptService departments=mock(IDeptService.class);Dept department=department();
        when(departments.list(any(QueryWrapper.class))).thenReturn(List.of(department));when(departments.listByIds(anyCollection())).thenReturn(List.of(department));
        DoctorInfo doctor=new DoctorInfo();doctor.setId(1L);doctor.setDeptId(3L);
        DoctorInfoMapper mapper=mock(DoctorInfoMapper.class);when(mapper.selectById(1L)).thenReturn(doctor);when(mapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(doctor));
        var service=service(departments,mapper);
        assertThat(service.getById(1L).getDeptName()).isEqualTo("医疗验收-内科");
        assertThat(service.listByDepartmentName("医疗验收-内科")).containsExactly(doctor);
        ArgumentCaptor<QueryWrapper> query=ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectList(query.capture());
        assertThat(query.getValue().getSqlSegment()).contains("dept_id IN");
        department.setName("医疗验收-科室新名称");
        assertThat(service.getById(1L).getDeptName()).isEqualTo("医疗验收-科室新名称");
        verify(mapper,never()).insert(any(DoctorInfo.class));verify(mapper,never()).updateById(any(DoctorInfo.class));
    }
    @Test void invalidDepartmentIsRejectedBeforeSavingDoctor() {
        IDeptService departments=mock(IDeptService.class);DoctorInfoMapper mapper=mock(DoctorInfoMapper.class);
        DoctorInfo doctor=new DoctorInfo();doctor.setDeptId(999L);
        assertThatThrownBy(()->service(departments,mapper).save(doctor)).isInstanceOf(ServiceException.class).hasMessageContaining("科室不存在");
        verifyNoInteractions(mapper);
    }
}
