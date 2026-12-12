package com.ruoyi.mixun.service.kafka;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Maps;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.constant.UidConfig;
import com.ruoyi.mixun.common.utils.DateUtil;
import com.ruoyi.mixun.common.utils.ip.IpInfo;
import com.ruoyi.mixun.common.utils.ip.IpLocationUtil;
import com.ruoyi.mixun.common.utils.uuid.IdUtils;
import com.ruoyi.mixun.config.kafka.KafkaConfig;
import com.ruoyi.mixun.model.RechargeOrder;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.dto.ApiUserInfoDTO;
import com.ruoyi.mixun.util.kafka.KafkaSender;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

/**
 * 渠道kafka发送服务
 */
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.kafka.ChannelKafkaSendFacadeService")
@Slf4j
public class ChannelKafkaSendFacadeService {

    public static final int ACTIVATE = 0;
    public static final int REGISTER = 1;
    public static final int RECHARGE = 2;
    public static final int UN_ACTIVATE = 3;
    public static final int WITHDRAW= 4;


    @Autowired
    private KafkaSender kafkaSender;
    @Autowired(required=false)
    private IpLocationUtil ipLocationUtil;
//    @Autowired
//    private UserAppService userAppService;


    public static final int ONLINE = 0;
    public static final int OFFLINE = 1;

    /**
     * 发送埋点数据到数据查看
     *
     * @param uid
     * @param eventType
     * @param event
     * @param extParam
     */
    public void sendKafkaChannelEventTracking(Long uid, String eventType, String event, String extParam) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("uid", uid);
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("event_type", eventType);
        map.put("event", event);
        map.put("ext_param", extParam);
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_EVENT_TRACKING, JSONObject.toJSONString(map));
    }


    /**
     * 启动APP
     *
     * @param uid
     */
    public void sendKafkaChannelStartApp(Long uid, CommonParam commonParam) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("event_type", ACTIVATE);
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("ver", commonParam.getVer());
        map.put("ip", commonParam.getIp());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_START_APP_OR_RECHARGE, JSONObject.toJSONString(map));
    }

    public void sendKafkaChannelTest(Long uid, CommonParam commonParam) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("event_type", ACTIVATE);
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("ver", commonParam.getVer());
        map.put("ip", commonParam.getIp());
        kafkaSender.sendChannelKafka("test", JSONObject.toJSONString(map));
    }

    /**
     * 用户注册
     *
     * @param uid
     * @param user
     * @param userInfoDTO
     */
    public void sendKafkaChannelUserRegister(Long uid, CommonParam commonParam, User user, ApiUserInfoDTO userInfoDTO) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("reg_time", DateUtil.formatDateTime(userInfoDTO.getRegTime()));
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("sex", userInfoDTO.getSex());
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("pkg", commonParam.getPkg());
        map.put("event_type", REGISTER);
        map.put("ver", commonParam.getVer());
        map.put("ip", commonParam.getIp());
        if (StringUtils.isNotBlank(userInfoDTO.getRtCity())) {
            map.put("prov", userInfoDTO.getRtProv());
            map.put("city", userInfoDTO.getRtCity());
        }
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_REGISTER, JSONObject.toJSONString(map));
    }

    /**
     * 用户提现
     * @param uid
     * @param withdrawRmb
     * @param commonParam
     */
    public void sendKafkaUserWithdraw(Long uid, BigDecimal withdrawRmb, CommonParam commonParam) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("money", withdrawRmb);
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("pkg", commonParam.getPkg());
        map.put("event_type", WITHDRAW);
        map.put("ver", commonParam.getVer());
        map.put("ip", commonParam.getIp());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_WITHDRAW, JSONObject.toJSONString(map));
    }

    /**
     * 用户登陆
     *
     * @param uid
     * @param user
     */
    public void sendKafkaChannelUserLogin(Long uid, CommonParam commonParam, User user) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("event_time", DateUtil.formatDateTime(new Date()));
//        map.put("login_time", DateUtil.formatDateTime(new Date()));
//        map.put("sex", getSex(user));
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("event_type", 3);
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_LOGIN, JSONObject.toJSONString(map));
    }

    public void sendKafkaChannelRealNameAuth(Long uid, CommonParam commonParam, User user) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
//        map.put("user_name", user.getNickname());
        map.put("event_time", DateUtil.formatDateTime2(new Date()));
//        map.put("auth_time", DateUtil.formatDateTime2(new Date()));
//        map.put("sex", getSex(user));
        map.put("event_type", 5);
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("ip", commonParam.getIp());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_AUTH, JSONObject.toJSONString(map));
    }

    public void sendKafkaChannelFollow(Long uid, CommonParam commonParam) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("event_time", DateUtil.formatDateTime2(new Date()));
//        map.put("follow_time", DateUtil.formatDateTime2(new Date()));
//        map.put("sex", getSex(user));
        map.put("event_type", 6);
        map.put("money", 2);
        map.put("oaid", commonParam.getOaid());
        map.put("mac", commonParam.getMac());
        map.put("imei", commonParam.getImei());
        map.put("smid", commonParam.getSmid());
        map.put("ch", commonParam.getCh());
        map.put("ip", commonParam.getIp());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_FOLLOW, JSONObject.toJSONString(map));
    }



    /**
     * 用户上下线
     *
     * @param uid
     * @param user
     * @param status
     * @param time
     */
    public void sendKafkaChannelOnline(Long uid, User user, boolean status, long time) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", uid);
        map.put("time", DateUtil.formatDateTime(new Date(time)));
        map.put("unix_time", time);
        map.put("status", status ? ONLINE : OFFLINE);
//        map.put("sex", getSex(user));
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_ONLINE_STATUS, JSONObject.toJSONString(map));
    }


    /**
     * 用户充值
     *
     * @param rechargeOrder
     * @param user
     */
    public void sendKafkaUserRecharge(RechargeOrder rechargeOrder, User user) {
        Map<String, Object> map = Maps.newHashMap();
        map.put("bid", UidConfig.BID);
        map.put("uid", rechargeOrder.getUid());
        map.put("event_time", DateUtil.formatDateTime(new Date()));
        map.put("money", rechargeOrder.getRechargeAmount());
        map.put("oaid", rechargeOrder.getOaid());
        map.put("mac", rechargeOrder.getMac());
        map.put("imei", rechargeOrder.getImei());
        map.put("smid", rechargeOrder.getSmid());
        map.put("ch", rechargeOrder.getCh());
        map.put("event_type", RECHARGE);
//        map.put("sex", getSex(user));
//        map.put("recharge_amount", rechargeOrder.getRechargeAmount());
//        map.put("recharge_time", DateUtil.formatLocalDateTime(rechargeOrder.getPayTime()));
        map.put("recharge_id", rechargeOrder.getRechargeId());
        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_USER_RECHARGE, JSONObject.toJSONString(map));
//        kafkaSender.sendChannelKafka(KafkaConfig.TOPIC_CHANNEL_START_APP_OR_RECHARGE, JSONObject.toJSONString(map));
    }


}
