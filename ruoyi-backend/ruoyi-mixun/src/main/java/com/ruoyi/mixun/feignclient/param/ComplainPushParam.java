package com.ruoyi.mixun.feignclient.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class ComplainPushParam {
    private Long  myUid;
    private Long  myBid;
    private Long  reportedUid;
    private String reasonIds;
    private String  reason;
    private List<String>  imageUrls;
    private String  detail;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date  reportTime;
    private ReportUserInfo  reportUserInfo;


    @Data
    public static class ReportUserInfo{
        private String sex;
        private Long user_id;
        private String nickname;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date reg_time;

    }
}
