package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 原Excel批量查人规则；结果不放公开对象存储，短期缓存并再次按当前用户/团队授权下载。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class BatchInvitationSearchService {
    private final MembershipService members;private final SpaceService spaces;private final IdentityMappingService identities;private final RedisCache redis;
    public BatchInvitationSearchService(MembershipService members,SpaceService spaces,IdentityMappingService identities,RedisCache redis) { this.members=members;this.spaces=spaces;this.identities=identities;this.redis=redis; }
    public record Result(List<JSONObject> chatUserVOS,String resultUrl) {}
    private static String key(String id) { return "paiflow:invitation-batch:"+id; }
    public Result search(long teamId,MultipartFile file,boolean mobile) {
        spaces.requireTeam(teamId,"paiflow:space:members",2,false);long actor=identities.current().getUserId();
        if(file==null || file.isEmpty() || file.getSize()>2*1024*1024)throw new ServiceException("上传Excel不能为空且不能超过2MiB",400);
        String filename=file.getOriginalFilename();if(filename==null || !filename.toLowerCase(Locale.ROOT).matches(".*\\.xlsx?"))throw new ServiceException("请上传xls或xlsx文件",400);
        var names=read(file);var quota=members.userLimit(2,teamId);
        if(names.size()>quota.remain())throw new ServiceException("批量导入超过剩余成员容量",409);
        var found=new LinkedHashMap<String,JSONObject>();
        for(String value:new LinkedHashSet<>(names)) {
            if(mobile && !value.matches("[0-9]{11}"))continue;
            for(var user:members.searchUsers(2,teamId,value,mobile))found.put(user.getString("uid"),user);
        }
        if(found.isEmpty())throw new ServiceException("没有找到对应的平台用户",404);
        byte[] report=write(names,new ArrayList<>(found.values()),mobile);
        // 网络/解析后重核权限和当前身份，不能向已退出或已降权用户生成结果。
        spaces.requireTeam(teamId,"paiflow:space:members",2,false);
        if(actor!=identities.current().getUserId())throw new ServiceException("用户身份已变化",409);
        String id=UUID.randomUUID().toString();var cached=JSONObject.of("owner",Long.toString(actor),"team",Long.toString(teamId),"bytes",Base64.getEncoder().encodeToString(report));
        redis.setCacheObject(key(id),cached.toJSONString(),10,TimeUnit.MINUTES);
        return new Result(new ArrayList<>(found.values()),"/paiflow/legacy/invite-record/batch-results/"+id);
    }
    public byte[] download(String id) {
        if(id==null || !id.matches("[0-9a-f-]{36}"))throw new ServiceException("结果不存在",404);
        long actor=identities.current().getUserId();String raw=redis.getCacheObject(key(id));if(raw==null)throw new ServiceException("结果已过期，请重新查询",404);
        var cached=JSON.parseObject(raw);if(!Long.toString(actor).equals(cached.getString("owner")))throw new ServiceException("结果不存在",404);
        spaces.requireTeam(Long.parseLong(cached.getString("team")),"paiflow:space:members",2,false);
        return Base64.getDecoder().decode(cached.getString("bytes"));
    }
    static List<String> read(MultipartFile file) {
        try(var input=file.getInputStream();var book=WorkbookFactory.create(input)) {
            if(book.getNumberOfSheets()<1)throw new ServiceException("Excel没有工作表",400);
            var sheet=book.getSheetAt(0);if(sheet.getLastRowNum()>1001)throw new ServiceException("批量查询最多1000行",400);
            var formatter=new DataFormatter(Locale.ROOT);var out=new ArrayList<String>();
            // 原导入模板前两行为说明和表头。
            for(int i=2;i<=sheet.getLastRowNum();i++) { var row=sheet.getRow(i);if(row==null)continue;var cell=row.getCell(0);if(cell==null)continue;
                if(cell.getCellType()==CellType.FORMULA)throw new ServiceException("用户名或手机号不能使用公式",400);
                String value=formatter.formatCellValue(cell).trim();if(value.isEmpty())continue;if(value.length()>100)throw new ServiceException("用户名或手机号过长",400);out.add(value);
            }
            if(out.isEmpty())throw new ServiceException("请按模板上传用户名或手机号",400);return out;
        } catch(ServiceException ex) { throw ex; } catch(Exception ex) { throw new ServiceException("无法读取Excel文件",400); }
    }
    static byte[] write(List<String> input,List<JSONObject> users,boolean mobile) {
        var byValue=new HashMap<String,JSONObject>();for(var user:users)byValue.put(user.getString(mobile?"mobile":"username"),user);
        try(var book=new XSSFWorkbook();var output=new ByteArrayOutputStream()) {
            var sheet=book.createSheet("查询结果");var header=sheet.createRow(0);header.createCell(0).setCellValue(mobile?"手机号":"用户名");header.createCell(1).setCellValue("结果");
            int index=1;for(String value:input) {var row=sheet.createRow(index++);row.createCell(0,CellType.STRING).setCellValue(value);var found=byValue.get(value);
                String result=found==null?"用户不存在":found.getIntValue("status")==1?"已加入":found.getIntValue("status")==2?"邀请中":"可邀请";
                row.createCell(1,CellType.STRING).setCellValue(result);
            }
            sheet.setColumnWidth(0,30*256);sheet.setColumnWidth(1,20*256);book.write(output);return output.toByteArray();
        } catch(java.io.IOException ex) { throw new ServiceException("生成查询结果失败",500); }
    }
}
