package com.ruoyi.medical.app;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.medical.legacy.medical.service.IAppointmentInfoService;
import com.ruoyi.medical.legacy.medical.service.IDoctorInfoService;
import com.ruoyi.medical.legacy.medical.mapper.AppointmentInfoMapper;
import com.ruoyi.medical.legacy.medical.entity.AppointmentInfo;
import com.ruoyi.medical.legacy.medical.entity.Appointment;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import java.io.Serializable;
import java.util.*;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 患者接口只采用医疗业务库和已批准的身份映射。
 * 公开资料、本人档案和只读病历分别列举；禁止客户端指定所有者、金额、付款状态或医嘱。
 */
@Service
@ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@SuppressWarnings({"rawtypes","unchecked"})
public class MedicalPatientService {
    private final Map<String,IService> services = new HashMap<>();
    private final JdbcTemplate jdbc;
    @Autowired
    public MedicalPatientService(@Qualifier("medicalDataSource") DataSource dataSource, List<IService> serviceList) {
        this(new JdbcTemplate(dataSource),serviceList);
    }
    MedicalPatientService(JdbcTemplate template, List<IService> serviceList) {
        jdbc = template;
        for (IService service: serviceList) {
            if (service.getEntityClass().getName().startsWith("com.ruoyi.medical.legacy."))
                services.put(service.getEntityClass().getSimpleName(), service);
        }
    }

    /** 不存在绑定时直接拒绝，绝不把若依ID当作旧医疗ID回落查询。 */
    public long legacyUserId() {
        List<Long> ids=jdbc.query("SELECT legacy_user_id FROM medical_user_link WHERE platform_user_id=? AND enabled=1",
                (rs,n)->rs.getLong(1), SecurityUtils.getUserId());
        if (ids.size()!=1) throw denied("当前账号尚未绑定医疗档案，请联系管理员完成身份核对");
        return ids.get(0);
    }

    @Transactional(transactionManager="medicalTransactionManager")
    public Object dispatch(String method, String path, Map<String,String[]> params, Map<String,Object> body) {
        long owner=legacyUserId();
        if ("GET".equals(method) && "/me".equals(path)) {
            Map<String,Object> me=new LinkedHashMap<>();
            me.put("id",owner); me.put("platformUserId", SecurityUtils.getUserId());
            me.put("name", SecurityUtils.getLoginUser().getUser().getNickName());
            me.put("avatar", SecurityUtils.getLoginUser().getUser().getAvatar());
            me.put("patients", ownPatients(owner));
            return me;
        }
        if ("GET".equals(method)) return read(path, params, owner);
        if ("POST".equals(method)) return write(path, body, owner);
        if ("DELETE".equals(method)) return delete(path, owner);
        throw new ServiceException("不支持的医疗接口",404);
    }

    private Object read(String path, Map<String,String[]> params, long owner) {
        if(path.equals("/admin/system/sysCategory/findAll")) throw unavailable("原工程未包含此分类接口的控制器与权威分类数据，待补齐业务定义");
        Map<String,String> catalog=Map.ofEntries(
                Map.entry("/admin/dept/all","Dept"),
                Map.entry("/system/sysMovie/findAll","Movie"),Map.entry("/hpv-category/getAll","HpvCategory"),
                Map.entry("/hpv/getAll","Hpv"),Map.entry("/physicalexamination/findAll","Physicalexamination"),
                Map.entry("/voucher/getAll","Voucher"));
        if (catalog.containsKey(path)) return list(catalog.get(path),new QueryWrapper<Object>().last("LIMIT 500"));
        if (path.startsWith("/admin/Deptdetail/findById/")) return required("DeptDetails",tailId(path));
        if (path.startsWith("/physicalexamination/findById/")) return required("Physicalexamination",tailId(path));
        if (path.equals("/admin/Deptdetail/All")) {
            QueryWrapper<Object> query=new QueryWrapper<>();
            if(parameter(params,"id")!=null) query.eq("dept_id",number(parameter(params,"id")));
            return list("DeptDetails",query.last("LIMIT 500"));
        }
        if (path.startsWith("/article-detail/getByArticleId/")) return required("ArticleDetail",tailId(path));
        if (path.matches("/admin/article/\\d+/\\d+")) {
            String[] parts=path.split("/"); int page=positiveInt(parts[3]),size=Math.min(100,positiveInt(parts[4]));
            IService svc=service("Article");
            return Map.of("records",svc.list(new QueryWrapper<Object>().last("LIMIT "+size+" OFFSET "+((long)(page-1)*size))),"total",svc.count());
        }
        if (path.startsWith("/admin/doctor/findInfo/")) return ((IDoctorInfoService)service("DoctorInfo")).listByDepartmentName(path.substring("/admin/doctor/findInfo/".length()));
        if (path.equals("/admin/doctor/getDoctorSchedule")) {
            QueryWrapper<Object> q=new QueryWrapper<Object>();
            String time=parameter(params,"time");
            if(time==null || !time.matches("\\d{4}-\\d{2}-\\d{2}")) throw invalid("请选择排班日期");
            q.ge("schedule_start",time+" 00:00:00").le("schedule_start",time+" 23:59:59");
            if(parameter(params,"deptId")!=null) q.eq("department_id",number(parameter(params,"deptId")));
            List<?> schedules=list("DoctorSchedule",q);
            List<Long> ids=schedules.stream().map(x->json(x).getLong("doctorId")).filter(Objects::nonNull).distinct().toList();
            return ids.isEmpty()?List.of():list("DoctorInfo",new QueryWrapper<Object>().in("id",ids));
        }
        if (path.equals("/doctor-schedule/getAll")) {
            String time=parameter(params,"time");
            if(time==null || !time.matches("\\d{4}-\\d{2}-\\d{2}")) throw invalid("请选择排班日期");
            return list("DoctorSchedule",new QueryWrapper<Object>().ge("schedule_start",time+" 00:00:00").le("schedule_end",time+" 23:59:59").last("LIMIT 500"));
        }
        if (path.equals("/admin/patient/getInfoByUserId")) return ownPatients(owner);
        if (path.startsWith("/admin/patient/findById/")) return ownedPatient(tailId(path),owner);
        if (path.startsWith("/admin/patient/removeByIdU/")) {
            throw denied("删除就诊人请使用 DELETE 同路径，避免查询操作产生写入");
        }
        if (path.equals("/appointment/findAll")) return list("Appointment",new QueryWrapper<Object>().eq("user_id",owner));
        if (path.equals("/nucleic/getAll")) return list("Nucleic",new QueryWrapper<Object>().eq("user_id",owner));
        if (path.equals("/xinguan/getAll")) return list("Xinguan",new QueryWrapper<Object>().eq("user_id",owner));
        if (path.equals("/admin/appointment/getHpvinfo")) return ((AppointmentInfoMapper)service("AppointmentInfo").getBaseMapper()).getAppointmentsByUserId(owner);
        if (path.matches("/admin/appointment/getAll/\\d+/\\d+")) {
            String[] parts=path.split("/");
            if(number(parts[4])!=owner) throw denied("不能读取其他账号的预约");
            int index=Integer.parseInt(parts[5]);
            if(index<0 || index>2) throw invalid("预约日期筛选参数无效");
            String day=index==0?null:java.time.LocalDate.now().plusDays(index-1).toString();
            return ((IAppointmentInfoService)service("AppointmentInfo")).getbyDocDeptAppointmentInfo(owner,day);
        }
        if(path.equals("/voucher/getByUser")) {
            List<?> orders=list("VoucherOrder",new QueryWrapper<Object>().eq("user_id",owner));
            List<Long> ids=orders.stream().map(x->json(x).getLong("voucherId")).filter(Objects::nonNull).distinct().toList();
            return ids.isEmpty()?List.of():list("Voucher",new QueryWrapper<Object>().in("id",ids));
        }
        if(path.equals("/medical-expense/findAll")) return linkedRecords("MedicalExpense",owner);
        if(path.equals("/medical-record/findAll")) return linkedRecords("MedicalRecord",owner);
        if(path.startsWith("/qr/info/")) throw unavailable("医疗二维码须核对就诊授权后重新接入");
        throw new ServiceException("未开放的患者接口",404);
    }

    private Object write(String path, Map<String,Object> body, long owner) {
        if(path.equals("/admin/doctor/getDoctor")) {
            Object raw=body.get("ids");
            if(!(raw instanceof List<?> ids) || ids.size()>200) throw invalid("医生编号参数无效");
            List<Long> checked=ids.stream().map(this::number).toList();
            return checked.isEmpty()?List.of():list("DoctorInfo",new QueryWrapper<Object>().in("id",checked));
        }
        if(path.equals("/admin/hospitalization/findInfo")) return linkedRecords("Hospitalization",owner);
        if(path.equals("/admin/patient/add")) {
            Map<String,Object> safe=pick(body,"opatientName","ogender","odateOfBirth","ocontactNumber","idCard");
            if(!safe.containsKey("opatientName") || String.valueOf(safe.get("opatientName")).isBlank()) throw invalid("就诊人姓名不能为空");
            safe.put("id",owner); return save("Patient",safe);
        }
        if(path.equals("/admin/consultation/add")) {
            long patientId=number(body.containsKey("patientId")?body.get("patientId"):body.get("userId"));
            ownedPatient(patientId,owner);
            Map<String,Object> safe=pick(body,"consultationContent","consultationImg");
            if(String.valueOf(safe.getOrDefault("consultationContent","")).isBlank()) throw invalid("请填写咨询内容");
            if(safe.get("consultationImg")!=null && !String.valueOf(safe.get("consultationImg")).isBlank())
                safe.put("consultationImg",MedicalUploadController.ownedImageReference(String.valueOf(safe.get("consultationImg")),owner));
            if(body.get("doctorId")!=null) {long doctorId=number(body.get("doctorId"));required("DoctorInfo",doctorId);safe.put("doctorId",doctorId);}
            // 原移动端将所选就诊人ID持久化到consultation.user_id；本轮保留原关联，不能无声改为账号ID。
            safe.put("userId",patientId);safe.put("consultationDate",java.time.LocalDate.now().toString());
            Object record=save("Consultation",safe);
            return Map.of("record",record,"deliveryStatus","未发送","message","咨询记录已保存；原邮件通知通道尚未接入，未发送邮件");
        }
        if(path.equals("/appointment/add")) return createExamination(body,owner);
        if(path.equals("/admin/appointment/addAppointment")) return createRegistration(body,owner);
        if(path.equals("/admin/appointment/add")) return createHpv(body,owner);
        if(path.equals("/nucleic/add") || path.equals("/xinguan/add")) return createScreening(path,body,owner);
        if(path.equals("/appointment/update")) return cancel("Appointment",body,owner,"status",0);
        if(path.equals("/admin/appointment/update")) return cancel("AppointmentInfo",body,owner,"status",0);
        if(path.equals("/nucleic/update")) return cancel("Nucleic",body,owner,"cancel",1);
        if(path.equals("/xinguan/update")) return cancel("Xinguan",body,owner,"cancel",1);
        if(path.startsWith("/voucher-order/buyCoupon/")) return claimVoucher(tailId(path),owner);
        throw new ServiceException("未开放的患者写入接口",404);
    }

    private Object createExamination(Map<String,Object> body,long owner) {
        long patientId=number(body.get("pid")); JSONObject patient=json(ownedPatient(patientId,owner));
        long examinationId=number(body.get("examinationId")); JSONObject product=json(required("Physicalexamination",examinationId));
        Map<String,Object> safe=pick(body,"time");
        safe.put("pid",patientId); safe.put("examinationId",examinationId); safe.put("userId",owner);
        safe.put("name",patient.getString("opatientName")); safe.put("price",product.getString("price"));
        safe.put("imageUrl",product.getString("imageUrl")); safe.put("applicablePeople",product.getString("applicablePeople"));
        safe.put("status",1); safe.put("paymentStatus","未支付");
        requireFutureDate(safe.get("time"));
        list("Physicalexamination",new QueryWrapper<Object>().eq("id",examinationId).last("FOR UPDATE"));
        if(service("Appointment").count(new QueryWrapper<Object>().eq("user_id",owner).eq("pid",patientId).eq("examination_id",examinationId).eq("time",dateOf(safe.get("time")).toString()).eq("status",1))>0)
            throw denied("已有相同就诊人、体检项目和日期的有效预约");
        return save("Appointment",safe);
    }

    private Object createRegistration(Map<String,Object> body,long owner) {
        long patientId=number(body.get("patientId")); JSONObject patient=json(ownedPatient(patientId,owner));
        long doctorId=number(body.get("did")); required("DoctorInfo",doctorId);
        Object when=body.get("app_date"); requireFutureDate(when);
        String day=dateOf(when).toString();
        // 同一医生行锁覆盖重复提交检查与写入；容量仍沿用原项目未建模的事实。
        List doctors=list("DoctorInfo",new QueryWrapper<Object>().eq("id",doctorId).last("FOR UPDATE"));
        if(doctors.isEmpty()) throw invalid("医生不存在");
        if(service("DoctorSchedule").count(new QueryWrapper<Object>().eq("doctor_id",doctorId).le("schedule_start",day+" 23:59:59").ge("schedule_end",day+" 00:00:00"))==0)
            throw invalid("所选医生当天没有排班");
        if(service("AppointmentInfo").count(new QueryWrapper<Object>().eq("user_id",owner).eq("p_id",patientId).eq("d_id",doctorId).eq("time",day).eq("status",1))>0)
            throw denied("已有相同就诊人、医生和日期的有效预约，请查看预约记录");
        Map<String,Object> safe=new LinkedHashMap<>();
        safe.put("pId",patientId);safe.put("dId",doctorId);safe.put("userId",owner);safe.put("time",day);
        safe.put("name",patient.getString("opatientName"));safe.put("type","普通门诊");safe.put("status",1);safe.put("money","待统计");
        String requestedNumber=String.valueOf(body.getOrDefault("number",""));
        if(requestedNumber.length()>32) throw invalid("预约编号格式无效");
        safe.put("number",requestedNumber);
        return save("AppointmentInfo",safe);
    }

    private Object createHpv(Map<String,Object> body,long owner) {
        long hpvId=number(body.get("hpvId")); JSONObject product=json(required("Hpv",hpvId));
        requireFutureDate(body.get("app_date"));
        String idCard=String.valueOf(body.getOrDefault("idCard",""));
        if(idCard.isBlank()) throw invalid("请填写就诊人证件号码");
        // 锁定项目行，避免同一项目的并发重复提交；不编造库存容量或接种资质规则。
        list("Hpv",new QueryWrapper<Object>().eq("id",hpvId).last("FOR UPDATE"));
        List patients=list("Patient",new QueryWrapper<Object>().eq("id",owner).eq("id_card",idCard));
        Object patient;
        if(patients.isEmpty()) {
            Map<String,Object> fields=new LinkedHashMap<>();
            fields.put("opatientName",body.get("name"));fields.put("ogender","男".equals(body.get("gender"))?1:0);
            fields.put("ocontactNumber",body.get("phone"));fields.put("idCard",idCard);fields.put("id",owner);
            if(String.valueOf(fields.get("opatientName")).isBlank()) throw invalid("请填写就诊人姓名");
            patient=save("Patient",fields);
        } else patient=patients.get(0);
        long patientId=json(patient).getLongValue("opatientId");
        String day=dateOf(body.get("app_date")).toString();
        if(service("AppointmentInfo").count(new QueryWrapper<Object>().eq("user_id",owner).eq("p_id",patientId).eq("h_id",hpvId).eq("time",day).eq("status",1))>0)
            throw denied("已有相同就诊人、项目和日期的有效预约");
        Map<String,Object> safe=new LinkedHashMap<>();
        safe.put("pId",patientId);safe.put("hId",hpvId);safe.put("userId",owner);safe.put("time",day);
        safe.put("name",json(patient).getString("opatientName"));safe.put("type",product.getString("name"));safe.put("money",product.getString("price"));safe.put("status",1);
        return save("AppointmentInfo",safe);
    }

    private Object createScreening(String path,Map<String,Object> body,long owner) {
        String type=path.equals("/nucleic/add")?"Nucleic":"Xinguan";
        requireFutureDate(body.get("time"));
        Map<String,Object> safe=pick(body,"name","idCard","phone","time","week","hospital","address","type","crowdCategory","timePeriod","deAddress");
        if(String.valueOf(safe.getOrDefault("name","")).isBlank()) throw invalid("预约人姓名不能为空");
        // 原模型没有权威项目价目表，客户端展示价格不作为计费事实写入。
        safe.put("userId",owner);safe.put("cancel",0);
        if(type.equals("Nucleic")) {safe.put("price",null);safe.put("status","预约中");}
        // 同一绑定行锁将单账号的重复提交串行化，不改变共享平台账号表。
        jdbc.queryForList("SELECT legacy_user_id FROM medical_user_link WHERE platform_user_id=? FOR UPDATE",SecurityUtils.getUserId());
        String day=dateOf(body.get("time")).toString();
        QueryWrapper<Object> duplicate=new QueryWrapper<Object>().eq("user_id",owner).eq("name",safe.get("name")).eq("time",day).eq("cancel",0);
        if(service(type).count(duplicate)>0) throw denied("已有相同姓名和日期的有效预约");
        return save(type,safe);
    }

    private Object cancel(String type,Map<String,Object> body,long owner,String field,int value) {
        long id=number(body.get("id"));
        Object original=owned(type,id,owner);
        int requested=value;
        if(body.containsKey(field)) {
            try {requested=Integer.parseInt(String.valueOf(body.get(field)));}
            catch(NumberFormatException ex) {throw invalid("预约状态参数无效");}
            if(requested!=0 && requested!=1) throw invalid("预约状态参数无效");
        }
        boolean restoring="status".equals(field)?requested==1:requested==0;
        if(restoring) validateRestore(type,original,id,owner);
        QueryWrapper<Object> q=new QueryWrapper<Object>().eq("id",id).eq("user_id",owner);
        Object update=JSON.parseObject(JSON.toJSONString(Map.of(field,requested)),service(type).getEntityClass());
        return service(type).update(update,q);
    }

    private void validateRestore(String type,Object record,long id,long owner) {
        JSONObject data=json(record);
        Object when=data.get("time");requireFutureDate(when);
        String day=dateOf(when).toString();
        QueryWrapper<Object> duplicate=new QueryWrapper<Object>().eq("user_id",owner).eq("time",day).ne("id",id);
        if(type.equals("AppointmentInfo")) {
            AppointmentInfo appointment=(AppointmentInfo)record;
            ownedPatient(appointment.getPId(),owner);
            duplicate.eq("p_id",appointment.getPId()).eq("status",1);
            if(appointment.getDId()!=null) {
                long doctorId=appointment.getDId();
                if(list("DoctorInfo",new QueryWrapper<Object>().eq("id",doctorId).last("FOR UPDATE")).isEmpty()) throw invalid("医生不存在");
                if(service("DoctorSchedule").count(new QueryWrapper<Object>().eq("doctor_id",doctorId).le("schedule_start",day+" 23:59:59").ge("schedule_end",day+" 00:00:00"))==0)
                    throw invalid("所选医生当天没有排班，请重新预约");
                duplicate.eq("d_id",doctorId);
            } else if(appointment.getHId()!=null) {
                if(list("Hpv",new QueryWrapper<Object>().eq("id",appointment.getHId()).last("FOR UPDATE")).isEmpty()) throw invalid("疫苗项目不存在");
                duplicate.eq("h_id",appointment.getHId());
            } else throw invalid("原预约缺少医生或疫苗项目，无法直接恢复");
        } else if(type.equals("Appointment")) {
            Appointment appointment=(Appointment)record;ownedPatient(appointment.getPid(),owner);
            if(list("Physicalexamination",new QueryWrapper<Object>().eq("id",appointment.getExaminationId()).last("FOR UPDATE")).isEmpty()) throw invalid("体检项目不存在");
            duplicate.eq("pid",appointment.getPid()).eq("examination_id",appointment.getExaminationId()).eq("status",1);
        } else {
            jdbc.queryForList("SELECT legacy_user_id FROM medical_user_link WHERE platform_user_id=? FOR UPDATE",SecurityUtils.getUserId());
            duplicate.eq("name",data.getString("name")).eq("cancel",0);
        }
        if(service(type).count(duplicate)>0) throw denied("已有相同就诊人、项目和日期的有效预约，请查看预约记录");
    }

    private Object delete(String path,long owner) {
        if(path.startsWith("/admin/patient/removeByIdU/")) {
            long id=tailId(path); ownedPatient(id,owner);
            return service("Patient").remove(new QueryWrapper<Object>().eq("opatient_id",id).eq("id",owner));
        }
        if(path.startsWith("/medical-record/removeMedicalRecord/") || path.startsWith("/medical-expense/removeMedicalExpense/")) {
            String type=path.startsWith("/medical-record/")?"MedicalRecord":"MedicalExpense";
            long id=tailId(path);JSONObject row=json(required(type,id));
            long patientId=row.getLongValue("opatientId");ownedPatient(patientId,owner);
            // 沿用原@TableLogic移除行为；不修改金额、付款状态，不调用退款。
            return service(type).remove(new QueryWrapper<Object>().eq("id",id).eq("opatient_id",patientId));
        }
        Map<String,String> routes=Map.of("/appointment/removeById/","Appointment","/admin/appointment/removeById/","AppointmentInfo","/nucleic/removeById/","Nucleic");
        for(var route:routes.entrySet()) if(path.startsWith(route.getKey())) {
            long id=tailId(path); owned(route.getValue(),id,owner);
            return service(route.getValue()).remove(new QueryWrapper<Object>().eq("id",id).eq("user_id",owner));
        }
        throw new ServiceException("未开放的患者删除接口",404);
    }

    private Object claimVoucher(long voucherId,long owner) {
        // 锁定券行后检查重复领取和库存；同一事务内落单并扣减，不依赖旧Redis锁。
        List<Map<String,Object>> rows=jdbc.queryForList("SELECT id, number FROM tb_voucher WHERE id=? FOR UPDATE",voucherId);
        if(rows.size()!=1) throw invalid("优惠券不存在");
        Integer existing=jdbc.queryForObject("SELECT COUNT(*) FROM tb_voucher_order WHERE voucher_id=? AND user_id=?",Integer.class,voucherId,owner);
        if(existing!=null && existing>0) throw denied("您已领取过此优惠券");
        if(jdbc.update("UPDATE tb_voucher SET number=number-1 WHERE id=? AND number>0",voucherId)!=1) throw denied("优惠券库存不足");
        long orderId=com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        jdbc.update("INSERT INTO tb_voucher_order(id,user_id,voucher_id,status,create_time,update_time) VALUES(?,?,?,1,NOW(),NOW())",orderId,owner,voucherId);
        return Map.of("id",orderId,"status",1);
    }

    private List ownPatients(long owner) { return list("Patient",new QueryWrapper<Object>().eq("id",owner)); }
    private Object ownedPatient(long id,long owner) {
        List rows=list("Patient",new QueryWrapper<Object>().eq("opatient_id",id).eq("id",owner));
        if(rows.size()!=1) throw denied("就诊人不存在或不属于当前账号"); return rows.get(0);
    }
    private Object owned(String type,long id,long owner) {
        List rows=list(type,new QueryWrapper<Object>().eq("id",id).eq("user_id",owner));
        if(rows.size()!=1) throw denied("记录不存在或不属于当前账号"); return rows.get(0);
    }
    private List linkedRecords(String type,long owner) {
        List<Long> ids=((List<?>)ownPatients(owner)).stream().map(x->json(x).getLong("opatientId")).filter(Objects::nonNull).toList();
        return ids.isEmpty()?List.of():list(type,new QueryWrapper<Object>().in("opatient_id",ids));
    }
    private IService service(String type) {
        IService service=services.get(type);
        if(service==null) throw unavailable("业务模块未就绪："+type);
        return service;
    }
    /** 仅由 medical:legacy:manage 保护的管理附件入口调用；保留原问诊 user_id=就诊人ID 的关联。 */
    public Map<String,Object> consultationAttachment(long recordId) {
        JSONObject consultation=json(required("Consultation",recordId));
        JSONObject patient=json(required("Patient",consultation.getLongValue("userId")));
        long owner=patient.getLongValue("id");
        String reference=MedicalUploadController.ownedImageReference(consultation.getString("consultationImg"),owner);
        return Map.of("owner",owner,"name",reference.substring(reference.lastIndexOf('/')+1));
    }
    /** 管理员已选定就诊人后，私有附件继续使用其原医疗账号目录。 */
    public long patientAttachmentOwner(long patientId) {
        long owner=json(required("Patient",patientId)).getLongValue("id");
        if(owner<=0) throw invalid("就诊人尚无有效的原医疗账号关联");
        return owner;
    }
    private List list(String type,QueryWrapper query) { return service(type).list(query); }
    private Object required(String type,long id) {
        Object value=service(type).getById((Serializable)id);
        if(value==null) throw invalid("记录不存在"); return value;
    }
    private Object save(String type,Map<String,Object> safe) {
        Object value=JSON.parseObject(JSON.toJSONString(safe),service(type).getEntityClass());
        if(!service(type).save(value)) throw new ServiceException("保存失败，请稍后重试");
        return value;
    }
    private static Map<String,Object> pick(Map<String,Object> body,String... fields) {
        Map<String,Object> result=new LinkedHashMap<>();
        for(String field:fields) if(body.containsKey(field)) result.put(field,body.get(field));
        return result;
    }
    private static JSONObject json(Object value) { return (JSONObject)JSON.toJSON(value); }
    private long number(Object value) {
        try {long n=Long.parseLong(String.valueOf(value)); if(n<=0) throw new NumberFormatException(); return n;}
        catch(NumberFormatException ex) {throw invalid("编号参数无效");}
    }
    private long tailId(String path) {return number(path.substring(path.lastIndexOf('/')+1));}
    private int positiveInt(String value) {long n=number(value);if(n>Integer.MAX_VALUE) throw invalid("分页参数无效");return (int)n;}
    private static String parameter(Map<String,String[]> params,String name) {String[] values=params.get(name);return values==null||values.length==0?null:values[0];}
    private static void requireFutureDate(Object value) {
        if(dateOf(value).isBefore(java.time.LocalDate.now())) throw invalid("原预约日期已过，请重新预约");
    }
    private static java.time.LocalDate dateOf(Object value) {
        try {
            if(value instanceof java.sql.Date sqlDate) return sqlDate.toLocalDate();
            if(value instanceof Date date) return date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            if(value instanceof Number epoch) return java.time.Instant.ofEpochMilli(epoch.longValue()).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            return java.time.LocalDate.parse(String.valueOf(value).substring(0,10));
        } catch(java.time.DateTimeException|IndexOutOfBoundsException ex) {throw invalid("预约日期格式无效");}
    }
    private static ServiceException denied(String message) {return new ServiceException(message,403);}
    private static ServiceException invalid(String message) {return new ServiceException(message,400);}
    private static ServiceException unavailable(String message) {return new ServiceException(message,503);}
}
