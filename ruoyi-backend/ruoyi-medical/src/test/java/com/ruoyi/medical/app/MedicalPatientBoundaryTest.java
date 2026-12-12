package com.ruoyi.medical.app;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.medical.legacy.medical.entity.Patient;
import com.ruoyi.medical.legacy.medical.entity.MedicalRecord;
import com.ruoyi.medical.legacy.uniapp.entity.Nucleic;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@SuppressWarnings({"rawtypes","unchecked"})
class MedicalPatientBoundaryTest {
    @AfterEach void clearSecurityContext() {SecurityContextHolder.clearContext();}
    private void authenticated(long id) {
        LoginUser user=mock(LoginUser.class);when(user.getUserId()).thenReturn(id);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user,null,List.of()));
    }
    @Test
    void missingExplicitBindingFailsWithoutCallingAnyBusinessService() {
        authenticated(42L);
        JdbcTemplate jdbc=mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(RowMapper.class), eq(42L))).thenReturn(List.of());
        MedicalPatientService service=new MedicalPatientService(jdbc,List.of());
        assertThatThrownBy(()->service.dispatch("GET","/appointment/findAll",Map.of(),Map.of()))
            .isInstanceOf(ServiceException.class).hasMessageContaining("尚未绑定");
    }
    @Test
    void patientLookupUsesBothRecordIdAndMappedOwner() {
        IService patients=mock(IService.class);when(patients.getEntityClass()).thenReturn(Patient.class);
        when(patients.list(any(QueryWrapper.class))).thenReturn(List.of());
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of(patients)));
        doReturn(9L).when(service).legacyUserId();
        assertThatThrownBy(()->service.dispatch("GET","/admin/patient/findById/100",Map.of(),Map.of()))
            .isInstanceOf(ServiceException.class).hasMessageContaining("不属于");
        ArgumentCaptor<QueryWrapper> query=ArgumentCaptor.forClass(QueryWrapper.class);
        verify(patients).list(query.capture());
        assertThat(query.getValue().getSqlSegment()).contains("opatient_id").contains("id");
        assertThat(query.getValue().getParamNameValuePairs().values()).contains(100L,9L);
    }
    @Test
    void patientCannotInvokeArbitraryAdministrationEndpoints() {
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of()));
        doReturn(9L).when(service).legacyUserId();
        assertThatThrownBy(()->service.dispatch("POST","/admin/patient/update",Map.of(),Map.of("id",1)))
            .isInstanceOf(ServiceException.class).hasMessageContaining("未开放");
    }
    @Test
    void legacyRecordDeletionIsPreservedButRequiresOwnershipOfItsPatient() {
        IService records=mock(IService.class);when(records.getEntityClass()).thenReturn(MedicalRecord.class);
        MedicalRecord record=new MedicalRecord();record.setId(1L);record.setOpatientId(100L);
        when(records.getById(any(java.io.Serializable.class))).thenReturn(record);
        when(records.remove(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(true);
        IService patients=mock(IService.class);when(patients.getEntityClass()).thenReturn(Patient.class);
        when(patients.list(any(QueryWrapper.class))).thenReturn(List.of());
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of(records,patients)));
        doReturn(9L).when(service).legacyUserId();
        assertThatThrownBy(()->service.dispatch("DELETE","/medical-record/removeMedicalRecord/1",Map.of(),Map.of()))
            .isInstanceOf(ServiceException.class).hasMessageContaining("不属于");
        verify(records,never()).remove(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        when(patients.list(any(QueryWrapper.class))).thenReturn(List.of(new Patient()));
        assertThat(service.dispatch("DELETE","/medical-record/removeMedicalRecord/1",Map.of(),Map.of())).isEqualTo(true);
        verify(records).remove(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
    }
    @Test
    void rebookingPreservesRequestedStateAndRejectsExpiredDatesWithoutAcceptingOwnerChanges() {
        authenticated(42L);
        IService bookings=mock(IService.class);when(bookings.getEntityClass()).thenReturn(Nucleic.class);
        Nucleic booking=new Nucleic();booking.setId(1);booking.setUserId(9L);booking.setName("测试样本");
        booking.setTime(java.sql.Date.valueOf(java.time.LocalDate.now().plusDays(1)));
        when(bookings.list(any(QueryWrapper.class))).thenReturn(List.of(booking));
        when(bookings.update(any(),any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(true);
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of(bookings)));
        doReturn(9L).when(service).legacyUserId();
        assertThat(service.dispatch("POST","/nucleic/update",Map.of(),Map.of("id",1,"cancel",0,"userId",999))).isEqualTo(true);
        ArgumentCaptor<Nucleic> update=ArgumentCaptor.forClass(Nucleic.class);
        verify(bookings).update(update.capture(),any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        assertThat(update.getValue().getCancel()).isZero();
        assertThat(update.getValue().getUserId()).isNull();
        booking.setTime(java.sql.Date.valueOf(java.time.LocalDate.now().minusDays(1)));
        assertThatThrownBy(()->service.dispatch("POST","/nucleic/update",Map.of(),Map.of("id",1,"cancel",0)))
            .isInstanceOf(ServiceException.class).hasMessageContaining("日期已过");
    }

    @Test
    void examinationSnapshotsOwnedPatientNameAndServerProjectFields() {
        IService patients=mock(IService.class);when(patients.getEntityClass()).thenReturn(Patient.class);
        Patient patient=new Patient();patient.setOpatientId(7L);patient.setId(9L);patient.setOpatientName("本人就诊人");
        when(patients.list(any(QueryWrapper.class))).thenReturn(List.of(patient));
        IService products=mock(IService.class);when(products.getEntityClass()).thenReturn(com.ruoyi.medical.legacy.medical.entity.Physicalexamination.class);
        com.ruoyi.medical.legacy.medical.entity.Physicalexamination product=new com.ruoyi.medical.legacy.medical.entity.Physicalexamination();
        product.setTitle("项目名称");product.setPrice(56.78);product.setImageUrl("/static/logo.png");
        when(products.getById(any(java.io.Serializable.class))).thenReturn(product);
        IService orders=mock(IService.class);when(orders.getEntityClass()).thenReturn(com.ruoyi.medical.legacy.medical.entity.Appointment.class);
        when(orders.save(any())).thenReturn(true);
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of(patients,products,orders)));
        doReturn(9L).when(service).legacyUserId();
        service.dispatch("POST","/appointment/add",Map.of(),Map.of("pid",7,"examinationId",1,"time",java.time.LocalDate.now().plusDays(1).toString(),"name","伪造姓名","price","0","userId",999,"paymentStatus","已支付"));
        ArgumentCaptor<com.ruoyi.medical.legacy.medical.entity.Appointment> saved=ArgumentCaptor.forClass(com.ruoyi.medical.legacy.medical.entity.Appointment.class);
        verify(orders).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("本人就诊人");
        assertThat(saved.getValue().getPrice()).isEqualTo("56.78");
        assertThat(saved.getValue().getUserId()).isEqualTo(9L);
        assertThat(saved.getValue().getPaymentStatus()).isEqualTo("未支付");
    }
    @Test
    void xinguanPreservesIdentifierStringsAndServerOwner() {
        authenticated(42L);
        IService bookings=mock(IService.class);when(bookings.getEntityClass()).thenReturn(com.ruoyi.medical.legacy.uniapp.entity.Xinguan.class);
        when(bookings.save(any())).thenReturn(true);
        MedicalPatientService service=spy(new MedicalPatientService(mock(JdbcTemplate.class),List.of(bookings)));
        doReturn(9L).when(service).legacyUserId();
        service.dispatch("POST","/xinguan/add",Map.of(),Map.of("name","合成预约人","phone","00000000002","idCard","UAT-A-0001","time",java.time.LocalDate.now().plusDays(1).toString(),"userId",999));
        ArgumentCaptor<com.ruoyi.medical.legacy.uniapp.entity.Xinguan> saved=ArgumentCaptor.forClass(com.ruoyi.medical.legacy.uniapp.entity.Xinguan.class);
        verify(bookings).save(saved.capture());
        assertThat(saved.getValue().getPhone()).isEqualTo("00000000002");
        assertThat(saved.getValue().getIdCard()).isEqualTo("UAT-A-0001");
        assertThat(saved.getValue().getUserId()).isEqualTo(9L);
    }
}

