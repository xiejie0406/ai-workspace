package com.ruoyi.mixun.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.google.common.collect.Maps;
import com.ruoyi.mixun.common.BaseApi;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.mixun.common.constant.FundSource;
import com.ruoyi.mixun.model.*;
import com.ruoyi.mixun.dto.business.QaAnswerSheetReply;
import com.ruoyi.mixun.dto.business.QaPaperListReply;
import com.ruoyi.mixun.dto.business.QaQuestionListReply;
import com.ruoyi.mixun.exception.CustomException;
import com.ruoyi.mixun.service.business.*;
import com.ruoyi.mixun.util.baidu.BaiduAuditUtil;
import com.ruoyi.mixun.util.baidu.CheckResult;
import com.ruoyi.mixun.vo.business.QaAnswerSaveParam;
import com.ruoyi.mixun.vo.business.QaAnswerSheetSaveParam;
import com.ruoyi.mixun.vo.business.QaPaperSaveParam;
import com.ruoyi.mixun.vo.business.QaQuestionSaveParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Api(tags = "问答管理")
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.api.QaQuestionApi")
@RequestMapping("/mixun/api/qa")
public class QaQuestionApi extends BaseApi {

    @Autowired
    private IUserService userService;
    @Autowired
    private IQaPaperService paperService;
    @Autowired
    private IQaQuestionService qaQuestionService;
    @Autowired
    private IQaAnswerService qaAnswerService;
    @Autowired
    private IQaAnswerSheetService qaAnswerSheetService;
    @Autowired
    private IUserWalletBalanceService userWalletBalanceService;
    @Autowired
    private BaiduAuditUtil baiduAuditUtil;
    @Autowired
    private IEventTrackLogService eventTrackLogService;


    @ApiOperation("问答添加")
    @PostMapping("/save")
    public Result<Void> save(@RequestHeader Map<String, String> headers,
                             @RequestBody @Valid QaPaperSaveParam param) throws Exception {
        log.info("QaQuestionApi.save param={}", param);
        CommonParam commonParam = getCommonParam(headers);
        Long uid = userService.getUidByToken(getToken(headers));

        Long paperId = param.getId();
        Integer status = param.getStatus();
        Integer passRate = param.getPassRate();
        List<QaQuestionSaveParam> qaQuestionSaveParams = param.getQaQuestionSaveParams();
        if (CollUtil.isEmpty(qaQuestionSaveParams)) {
            //清空题目
            LambdaQueryWrapper<QaPaper> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.eq(QaPaper::getUid, uid);
            paperService.remove(queryWrapper);

            LambdaQueryWrapper<QaQuestion> queryWrapper2 = Wrappers.lambdaQuery();
            queryWrapper2.eq(QaQuestion::getUid, uid);
            qaQuestionService.remove(queryWrapper2);

            LambdaQueryWrapper<QaAnswer> queryWrapper3 = Wrappers.lambdaQuery();
            queryWrapper3.eq(QaAnswer::getUid, uid);
            qaAnswerService.remove(queryWrapper3);
            return Result.success();
        } else {
            if (Objects.isNull(passRate)) {
                return Result.failure("通过达标率不能为空");
            }
        }

        Map<String, String> auditMsgMap = Maps.newHashMap();
        int questionStatus = 1;//提交待审核
        Map<String, Integer> checkMap = Maps.newHashMap();
        if (status.equals(1)) {
            questionStatus = 2;
            for (int i = 0; i < qaQuestionSaveParams.size(); i++) {
                QaQuestionSaveParam qaQuestionSaveParam = qaQuestionSaveParams.get(i);
                String title = qaQuestionSaveParam.getTitle();
                String questionImg = qaQuestionSaveParam.getQuestionImg();
                CheckResult checkResult = baiduAuditUtil.textCheck(title);
                if (!checkResult.getIsPass()) {
                    questionStatus = 1;
                    if (Objects.isNull(auditMsgMap.get(title))) auditMsgMap.put(title, checkResult.getMsg());
                }
                if (StringUtils.isNotBlank(questionImg)) {
                    CheckResult checkResult1 = baiduAuditUtil.textImg(questionImg);
                    if (!checkResult1.getIsPass()) {
                        questionStatus = 1;
                        if (Objects.isNull(auditMsgMap.get(title))) auditMsgMap.put(title, checkResult1.getMsg());
                    }
                }
                List<QaAnswerSaveParam> qaAnswerSaveParams = qaQuestionSaveParam.getQaAnswerSaveParams();
                for (int i1 = 0; i1 < qaAnswerSaveParams.size(); i1++) {
                    QaAnswerSaveParam qaAnswerSaveParam = qaAnswerSaveParams.get(i1);
                    CheckResult checkResult1 = baiduAuditUtil.textCheck(qaAnswerSaveParam.getOptionContent());
                    if (!checkResult1.getIsPass()) {
                        questionStatus = 1;
                        if (Objects.isNull(auditMsgMap.get(title))) auditMsgMap.put(title, checkResult1.getMsg());
                    }
                }
                checkMap.put(qaQuestionSaveParam.getTitle(), questionStatus);
            }
        }

        if (Objects.isNull(paperId)) {
            //添加问卷
            QaPaper qaPaper = new QaPaper();
            qaPaper.setUid(uid);
            qaPaper.setPassRate(param.getPassRate());
            qaPaper.setStatus(questionStatus);
            qaPaper.setCreateTime(new Date());
            paperService.save(qaPaper);

            paperId = qaPaper.getId();
        } else {
            //更新
            QaPaper qaPaper = paperService.getById(paperId);
            qaPaper.setPassRate(param.getPassRate());
            qaPaper.setStatus(questionStatus);
            paperService.updateById(qaPaper);
        }
        //循环更新题目
        int updateCount = 0;//更新个数
        List<Long> newQuestionIdList = new ArrayList<>();

        for (int i = 0; i < qaQuestionSaveParams.size(); i++) {
            QaQuestionSaveParam qaQuestionSaveParam = qaQuestionSaveParams.get(i);
            Long questionId = qaQuestionSaveParam.getId();
            if (Objects.isNull(questionId)) {
                //添加题目
                if (status.equals(1) && Objects.nonNull(checkMap)) {
                    String title = qaQuestionSaveParam.getTitle();
                    questionStatus = checkMap.get(title);
                }

                QaQuestion qaQuestion = new QaQuestion();
                qaQuestion.setUid(uid);
                qaQuestion.setPaperId(paperId);
                qaQuestion.setTitle(qaQuestionSaveParam.getTitle());
                qaQuestion.setQuestionType(qaQuestionSaveParam.getQuestionType());
                qaQuestion.setQuestionImg(qaQuestionSaveParam.getQuestionImg());
                qaQuestion.setSort(i);
                qaQuestion.setStatus(questionStatus);
                qaQuestion.setCreateTime(new Date());
                qaQuestion.setRemark(auditMsgMap.get(qaQuestionSaveParam.getTitle()));
                boolean save = qaQuestionService.save(qaQuestion);
                questionId = qaQuestion.getId();
                if (save) {
                    //添加答案
                    List<QaAnswerSaveParam> qaAnswerSaveParams = qaQuestionSaveParam.getQaAnswerSaveParams();
                    for (int i1 = 0; i1 < qaAnswerSaveParams.size(); i1++) {
                        QaAnswerSaveParam qaAnswerSaveParam = qaAnswerSaveParams.get(i1);
                        QaAnswer qaAnswer = new QaAnswer();
                        qaAnswer.setUid(uid);
                        qaAnswer.setPaperId(paperId);
                        qaAnswer.setQuestonId(questionId);
                        qaAnswer.setOptionNo(i1 + 1);
                        qaAnswer.setOptionContent(qaAnswerSaveParam.getOptionContent());
                        qaAnswer.setIsAnswer(qaAnswerSaveParam.getIsAnswer());
                        qaAnswer.setCreateTime(new Date());
                        qaAnswerService.save(qaAnswer);
                    }
                }
                newQuestionIdList.add(qaQuestion.getId());
                updateCount++;
            } else {
                //更新题目
                String titleParam = qaQuestionSaveParam.getTitle();
                if (status.equals(1) && Objects.nonNull(checkMap)) {
                    questionStatus = checkMap.get(titleParam);
                }
                //判断是否修改了内容
                QaQuestion qaQuestion = qaQuestionService.getById(questionId);
                String title = qaQuestion.getTitle();
                String questionImg = qaQuestion.getQuestionImg();

                qaQuestion.setTitle(qaQuestionSaveParam.getTitle());
                qaQuestion.setQuestionImg(qaQuestionSaveParam.getQuestionImg());
                qaQuestion.setUpdateTime(new Date());
                qaQuestion.setStatus(questionStatus);
                qaQuestion.setRemark(auditMsgMap.get(qaQuestionSaveParam.getTitle()));
                qaQuestionService.updateById(qaQuestion);
                newQuestionIdList.add(qaQuestion.getId());

                //更新答案选项
                Boolean isEdit = false;
                List<QaAnswerSaveParam> qaAnswerSaveParams = qaQuestionSaveParam.getQaAnswerSaveParams();
                List<Long> newQaAnswerIdList = new ArrayList<>();
                for (int i1 = 0; i1 < qaAnswerSaveParams.size(); i1++) {
                    QaAnswerSaveParam qaAnswerSaveParam = qaAnswerSaveParams.get(i1);
                    Long answerId = qaAnswerSaveParam.getId();
                    if (Objects.isNull(answerId)) {
                        //老题增加选项
                        QaAnswer qaAnswer = new QaAnswer();
                        qaAnswer.setUid(uid);
                        qaAnswer.setPaperId(paperId);
                        qaAnswer.setQuestonId(questionId);
                        qaAnswer.setOptionNo(i1 + 1);
                        qaAnswer.setOptionContent(qaAnswerSaveParam.getOptionContent());
                        qaAnswer.setIsAnswer(qaAnswerSaveParam.getIsAnswer());
                        qaAnswer.setCreateTime(new Date());
                        qaAnswerService.save(qaAnswer);
                        newQaAnswerIdList.add(qaAnswer.getId());
                        isEdit = true;
                    } else {
                        QaAnswer qaAnswer = qaAnswerService.getById(answerId);
                        Integer optionNo = qaAnswer.getOptionNo();
                        String optionContent = qaAnswer.getOptionContent();
                        Integer isAnswer = qaAnswer.getIsAnswer();
                        if (!optionContent.equals(qaAnswerSaveParam.getOptionContent()) ||
                                !isAnswer.equals(qaAnswerSaveParam.getIsAnswer())) {
                            isEdit = true;
                        }
                        qaAnswer.setOptionNo(i1 + 1);
                        qaAnswer.setOptionContent(qaAnswerSaveParam.getOptionContent());
                        qaAnswer.setIsAnswer(qaAnswerSaveParam.getIsAnswer());
                        qaAnswerService.updateById(qaAnswer);
                        newQaAnswerIdList.add(qaAnswer.getId());
                    }
                }
                //删除选项
                LambdaQueryWrapper<QaAnswer> queryWrapper1 = Wrappers.lambdaQuery();
                queryWrapper1.eq(QaAnswer::getUid, uid);
                queryWrapper1.eq(QaAnswer::getPaperId, paperId);
                queryWrapper1.eq(QaAnswer::getQuestonId, questionId);
                queryWrapper1.notIn(QaAnswer::getId, newQaAnswerIdList);
                boolean remove = qaAnswerService.remove(queryWrapper1);
                //是否修改了题目或者选择
                if (!qaQuestionSaveParam.getTitle().equals(title) ||
                        !qaQuestionSaveParam.getQuestionImg().equals(questionImg)
                        || isEdit || remove) {
                    updateCount++;
                }
            }
        }
        //删除删除的题目和题目选项
        LambdaQueryWrapper<QaQuestion> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaQuestion::getUid, uid);
        queryWrapper.eq(QaQuestion::getPaperId, paperId);
        queryWrapper.notIn(QaQuestion::getId, newQuestionIdList);
        boolean remove = qaQuestionService.remove(queryWrapper);
        if (remove) updateCount++;

        LambdaQueryWrapper<QaAnswer> queryWrapper1 = Wrappers.lambdaQuery();
        queryWrapper1.eq(QaAnswer::getUid, uid);
        queryWrapper1.eq(QaAnswer::getPaperId, paperId);
        queryWrapper1.notIn(QaAnswer::getQuestonId, newQuestionIdList);
        qaAnswerService.remove(queryWrapper1);
        //扣费，把之前回答错的人置为失效
        if (updateCount > 0) {
            Integer consumePints = 10 * updateCount;
            UserWalletBalance userWallet = userWalletBalanceService.getUserWallet(uid, true);
            Integer freePointsBalance = userWallet.getFreePoints();
            Integer rechargePointsBalance = userWallet.getRechargePoints();
            Integer revenuePointsBalance = userWallet.getRevenuePoints();
            if (freePointsBalance + rechargePointsBalance + revenuePointsBalance < consumePints) {
                throw new CustomException("积分余额不足，请先去充值！");
            }
            Integer freePointsConsume = userWallet.getFreePoints();
            Integer rechargePointsConsume = userWallet.getRechargePoints();
            Integer revenuePointsConsume = userWallet.getRevenuePoints();
            //汇合支付，先扣免费 再扣充值 再提现
            if (freePointsBalance >= consumePints) {
                freePointsConsume = consumePints;
                rechargePointsConsume = 0;
                revenuePointsConsume = 0;
            } else if (freePointsBalance + rechargePointsBalance >= consumePints) {
                freePointsConsume = freePointsBalance;
                rechargePointsConsume = consumePints - freePointsBalance;
                revenuePointsConsume = 0;
            } else {
                freePointsConsume = freePointsBalance;
                rechargePointsConsume = rechargePointsConsume;
                revenuePointsConsume = consumePints - freePointsBalance - rechargePointsBalance;
            }
            if (freePointsConsume < 0 || rechargePointsConsume < 0 || revenuePointsConsume < 0) {
                log.error("设置问答，扣积分出现负数,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                        uid, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
                throw new RuntimeException("设置问答，出现负数!");
            }
            if (!userWalletBalanceService.doRecharge(uid, paperId, FundSource.SET_QA_EXPIRED, -rechargePointsConsume, -freePointsConsume, -revenuePointsConsume)) {
                log.error("更新钱包失败,uid:{}, freePointsConsume:{}, rechargePointsConsume:{}, revenuePointsConsume:{}",
                        uid, freePointsConsume, rechargePointsConsume, revenuePointsConsume);
                throw new RuntimeException("设置问答，消费更新钱包失败!");
            }
            LambdaUpdateWrapper<QaAnswerSheet> updateWrapper = Wrappers.lambdaUpdate();
            updateWrapper.eq(QaAnswerSheet::getPaperId, paperId);
            updateWrapper.eq(QaAnswerSheet::getStatus, 0);
            updateWrapper.set(QaAnswerSheet::getStatus, 2);
            qaAnswerSheetService.update(updateWrapper);
        }
        if (status.equals(1) && questionStatus == 1) {
            return Result.failure("问答题目存在敏感词，进入人工审核");
        }
        return Result.success();
    }


    @ApiOperation("我的问答列表")
    @PostMapping("/list")
    public Result<QaPaperListReply> list(@RequestHeader Map<String, String> headers) throws Exception {

        Long uid = userService.getUidByToken(getToken(headers));

        LambdaQueryWrapper<QaPaper> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaPaper::getUid, uid);
        queryWrapper.last("limit 1");
        QaPaper one = paperService.getOne(queryWrapper);
        QaPaperListReply dto = new QaPaperListReply();
        if (Objects.isNull(one)) {
            return Result.success(dto);
        }
        BeanUtils.copyProperties(one, dto);

        LambdaQueryWrapper<QaQuestion> queryWrapper1 = Wrappers.lambdaQuery();
        queryWrapper1.eq(QaQuestion::getUid, uid);
        queryWrapper1.eq(QaQuestion::getPaperId, one.getId());
        List<QaQuestion> list = qaQuestionService.list(queryWrapper1);

        List<QaQuestionListReply> qaQuestionListReplies = new ArrayList<>();
        for (QaQuestion qaQuestion : list) {
            QaQuestionListReply reply = new QaQuestionListReply();
            BeanUtils.copyProperties(qaQuestion, reply);

            LambdaQueryWrapper<QaAnswer> queryWrapper2 = Wrappers.lambdaQuery();
            queryWrapper2.eq(QaAnswer::getUid, uid);
            queryWrapper2.eq(QaAnswer::getPaperId, one.getId());
            queryWrapper2.eq(QaAnswer::getQuestonId, qaQuestion.getId());
            List<QaAnswer> list1 = qaAnswerService.list(queryWrapper2);
            reply.setQaAnswers(list1);
            qaQuestionListReplies.add(reply);
        }

        dto.setQaQuestionListReplies(qaQuestionListReplies);

        return Result.success(dto);

    }


    @ApiOperation("对方问答列表")
    @PostMapping("/listOther")
    public Result<QaPaperListReply> listOther(@RequestHeader Map<String, String> headers, @RequestBody UidParam uidParam) throws Exception {

        Long uidMy = userService.getUidByToken(getToken(headers));

        //积分不够，不给获取题目
//        UserWalletBalance userWallet = userWalletBalanceService.getUserWallet(uidMy);


        Long uid = uidParam.getUid();
        LambdaQueryWrapper<QaPaper> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaPaper::getUid, uid);
        queryWrapper.eq(QaPaper::getStatus, 2);
        queryWrapper.last("limit 1");
        QaPaper one = paperService.getOne(queryWrapper);
        QaPaperListReply dto = new QaPaperListReply();
        if (Objects.isNull(one)) {
            return Result.success(dto);
        }

        BeanUtils.copyProperties(one, dto);

        LambdaQueryWrapper<QaQuestion> queryWrapper1 = Wrappers.lambdaQuery();
        queryWrapper1.eq(QaQuestion::getUid, uid);
        queryWrapper1.eq(QaQuestion::getPaperId, one.getId());
        List<QaQuestion> list = qaQuestionService.list(queryWrapper1);

        List<QaQuestionListReply> qaQuestionListReplies = new ArrayList<>();
        for (QaQuestion qaQuestion : list) {
            QaQuestionListReply reply = new QaQuestionListReply();
            BeanUtils.copyProperties(qaQuestion, reply);

            LambdaQueryWrapper<QaAnswer> queryWrapper2 = Wrappers.lambdaQuery();
            queryWrapper2.eq(QaAnswer::getUid, uid);
            queryWrapper2.eq(QaAnswer::getPaperId, one.getId());
            queryWrapper2.eq(QaAnswer::getQuestonId, qaQuestion.getId());
            List<QaAnswer> list1 = qaAnswerService.list(queryWrapper2);
            reply.setQaAnswers(list1);
            qaQuestionListReplies.add(reply);
        }

        dto.setQaQuestionListReplies(qaQuestionListReplies);

        return Result.success(dto);

    }


    @ApiOperation("提交答题")
    @PostMapping("/answer")
    public Result<QaAnswerSheetReply> answer(@RequestHeader Map<String, String> headers,
                                             @RequestBody @Valid QaAnswerSheetSaveParam param) throws Exception {
        log.info("QaQuestionApi.answer param={}", param);

        Long uid = userService.getUidByToken(getToken(headers));
        Long qaPaperId = param.getQaPaperId();

        QaPaper qaPaper = paperService.getById(qaPaperId);

        //正确答案
        LambdaQueryWrapper<QaAnswer> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(QaAnswer::getUid, qaPaper.getUid());
        queryWrapper.eq(QaAnswer::getPaperId, qaPaperId);
        queryWrapper.eq(QaAnswer::getIsAnswer, 1);
        List<QaAnswer> list = qaAnswerService.list(queryWrapper);
        Map<Long, QaAnswer> map = list.stream().collect(Collectors.toMap(QaAnswer::getId, i -> i));


        List<QaAnswerSheetSaveParam.QaQuestionParam> qaQuestionParams = param.getQaQuestionParamList();
        if (CollUtil.isEmpty(qaQuestionParams)) {
            return Result.failure("题目集合不能为空");
        }
        int questionCount = qaQuestionParams.size();//题目总数
        int correctCount = 0;
        for (QaAnswerSheetSaveParam.QaQuestionParam qaQuestionParam : qaQuestionParams) {
            Long qaQuestionId = qaQuestionParam.getQaQuestionId();
            List<QaAnswerSheetSaveParam.QaQuestionParam.QaAnswerParam> qaAnswerParamList = qaQuestionParam.getQaAnswerParamList();
            for (QaAnswerSheetSaveParam.QaQuestionParam.QaAnswerParam qaAnswerParam : qaAnswerParamList) {
                Long qaAnswerId = qaAnswerParam.getQaAnswerId();
                if (Objects.nonNull(map.get(qaAnswerId))) {
                    correctCount++;
                }
            }
        }

        int precisionRate = new BigDecimal(correctCount).divide(
                new BigDecimal(questionCount), 2, RoundingMode.HALF_UP).multiply(new BigDecimal(100)).intValue();

        log.info("questionCount:{} correctCount:{} precisionRate:{}", questionCount, correctCount, precisionRate);
        //保存答题卡
        QaAnswerSheet qaAnswerSheet = new QaAnswerSheet();
        qaAnswerSheet.setUid(uid);
        qaAnswerSheet.setPaperId(qaPaper.getId());
        qaAnswerSheet.setTargetUid(qaPaper.getUid());
        qaAnswerSheet.setPrecisionRate(precisionRate);
        qaAnswerSheet.setStatus(precisionRate >= qaPaper.getPassRate() ? 1 : 0);
        qaAnswerSheet.setCreateTime(new Date());
        qaAnswerSheetService.save(qaAnswerSheet);

        QaAnswerSheetReply qaAnswerSheetReply = new QaAnswerSheetReply();
        qaAnswerSheetReply.setPrecisionRate(precisionRate);
        return Result.success(qaAnswerSheetReply);

    }

}
