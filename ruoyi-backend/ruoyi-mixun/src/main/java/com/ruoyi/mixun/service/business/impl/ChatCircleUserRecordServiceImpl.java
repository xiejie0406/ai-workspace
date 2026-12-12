package com.ruoyi.mixun.service.business.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.mixun.model.ChatCircleUserRecord;
import com.ruoyi.mixun.mapper.ChatCircleUserRecordMapper;
import com.ruoyi.mixun.service.business.IChatCircleUserRecordService;
import com.ruoyi.mixun.service.business.IUserService;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.service.business.IUserinfoService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查看用户Service业务层处理
 *
 * @author ruoyi
 * @date 2022-11-23
 */
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Service("com.ruoyi.mixun.service.business.impl.ChatCircleUserRecordServiceImpl")
public class ChatCircleUserRecordServiceImpl extends ServiceImpl<ChatCircleUserRecordMapper, ChatCircleUserRecord> implements IChatCircleUserRecordService {
    @Autowired
    private ChatCircleUserRecordMapper chatCircleUserRecordMapper;
    @Autowired
    private IUserinfoService userinfoService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private IUserService userService;


    /**
     * 查询查看用户
     *
     * @param bId 查看用户主键
     * @return 查看用户
     */
    @Override
    public ChatCircleUserRecord selectChatCircleUserRecordByBId(Long bId) {
        return chatCircleUserRecordMapper.selectChatCircleUserRecordById(bId);
    }

    /**
     * 查询查看用户列表
     *
     * @param chatCircleUserRecord 查看用户
     * @return 查看用户
     */
    @Override
    public List<ChatCircleUserRecord> selectChatCircleUserRecordList(ChatCircleUserRecord chatCircleUserRecord) {
        return chatCircleUserRecordMapper.selectChatCircleUserRecordList(chatCircleUserRecord);
    }

    /**
     * 新增查看用户
     *
     * @param chatCircleUserRecord 查看用户
     * @return 结果
     */
    @Override
    public int insertChatCircleUserRecord(ChatCircleUserRecord chatCircleUserRecord) {
        return chatCircleUserRecordMapper.insertChatCircleUserRecord(chatCircleUserRecord);
    }

    /**
     * 修改查看用户
     *
     * @param chatCircleUserRecord 查看用户
     * @return 结果
     */
    @Override
    public int updateChatCircleUserRecord(ChatCircleUserRecord chatCircleUserRecord) {
        return chatCircleUserRecordMapper.updateChatCircleUserRecord(chatCircleUserRecord);
    }

    /**
     * 批量删除查看用户
     *
     * @param bIds 需要删除的查看用户主键
     * @return 结果
     */
    @Override
    public int deleteChatCircleUserRecordByBIds(Long[] bIds) {
        return chatCircleUserRecordMapper.deleteChatCircleUserRecordByIds(bIds);
    }

    /**
     * 删除查看用户信息
     *
     * @param bId 查看用户主键
     * @return 结果
     */
    @Override
    public int deleteChatCircleUserRecordByBId(Long bId) {
        return chatCircleUserRecordMapper.deleteChatCircleUserRecordById(bId);
    }


    /*查询被查看的数量*/
    @Override
    public int BuyNumber(Map<String, Object> info) {
        return chatCircleUserRecordMapper.BuyNumber(info);
    }


    /*查询我们的openid*/
    @Override
    public List selectOpenid(Map<String, Object> info) {
        return chatCircleUserRecordMapper.selectOpenid(info);
    }


    /*添加我们的这种绑定的关系*/
    @Override
    public int insertbind(HashMap<String, Object> bind) {
        return chatCircleUserRecordMapper.insertbind(bind);
    }


    /*查询已经被绑定过了*/
    @Override
    public List selectbind(HashMap<String, Object> bind) {
        return chatCircleUserRecordMapper.selectbind(bind);
    }


    /*查询购买人*/
    @Override
    public List<Map> selectUserbybuy(String openid) {
        return chatCircleUserRecordMapper.selectUserbybuy(openid);
    }

    //查询一个月的日期
    @Override
    public List<Map> selectbuy() {
        return chatCircleUserRecordMapper.selectbuy();
    }

    //修改状态
    @Override
    public int updatebuystatus(HashMap<String, Object> bind) {
        return chatCircleUserRecordMapper.updatebuystatus(bind);
    }
}
