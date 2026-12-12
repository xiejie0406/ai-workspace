package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ruoyi.medical.legacy.model.vo.SysDoctorInfoQueryVo;
import com.ruoyi.medical.legacy.medical.entity.vo.*;
import java.util.Date;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.validation.DataBinder;

class MedicalDateQueryCompatibilityTest {
    @Test void queryDatesBindTheFormatsUsedByMedicalPages() {
        Object[][] cases={
            {new SysDoctorInfoQueryVo(),"work","2026-12-07"},
            {new DoctorScheduleQueryVo(),"scheduleStart","2026-12-07 09:00:00"},
            {new DoctorScheduleQueryVo(),"scheduleEnd","2026-12-07 17:00:00"},
            {new HospitalizationVo(),"oadmissionDate","2026-12-07"},
            {new HospitalizationVo(),"odischargeDate","2026-12-07"},
            {new ConsultationVo(),"consultationDate","2026-12-07"}};
        for(Object[] item:cases) {
            DataBinder binder=new DataBinder(item[0]);
            binder.setConversionService(new DefaultFormattingConversionService());
            binder.bind(new MutablePropertyValues(Map.of((String)item[1],item[2])));
            assertThat(binder.getBindingResult().hasErrors()).as(item[0].getClass().getSimpleName()+":"+item[1]).isFalse();
        }
    }
    @Test void typedDatesGenerateSqlWithoutStringComparisonOrUnrelatedDatePredicates() throws Exception {
        var config=new MedicalConfiguration().medicalSqlSessionFactory(mock(DataSource.class)).getConfiguration();
        SysDoctorInfoQueryVo doctors=new SysDoctorInfoQueryVo();doctors.setWork(new Date());
        String sql=sql(config,"DoctorInfoMapper",doctors);
        assertThat(sql).contains("docs.schedule_start >=").doesNotContain("doc.work");
        DoctorScheduleQueryVo schedule=new DoctorScheduleQueryVo();schedule.setScheduleStart(new Date());
        assertThat(sql(config,"DoctorScheduleMapper",schedule)).contains("schedule_start =").doesNotContain("schedule_end =");
        HospitalizationVo inpatient=new HospitalizationVo();inpatient.setOadmissionDate(new Date());
        assertThat(sql(config,"HospitalizationMapper",inpatient)).contains("`oadmission_date` =").doesNotContain("`odischarge_date` =");
        inpatient.setOadmissionDate(null);inpatient.setOdischargeDate(new Date());
        assertThat(sql(config,"HospitalizationMapper",inpatient)).contains("`odischarge_date` =").doesNotContain("`oadmission_date` =");
        ConsultationVo consultation=new ConsultationVo();consultation.setConsultationDate(java.time.LocalDate.of(2026,12,7));
        assertThat(sql(config,"ConsultationMapper",consultation)).contains("`consultation_date` =");
    }
    private String sql(org.apache.ibatis.session.Configuration config,String mapper,Object query) {
        return config.getMappedStatement("com.ruoyi.medical.legacy.medical.mapper."+mapper+".selectPage")
            .getBoundSql(Map.of("vo",query)).getSql().replaceAll("\\s+"," ");
    }
}
