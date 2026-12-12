package com.ruoyi.mixun.web.controller.business;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.mixun.admin.service.business.IMsgNotifyService;
import com.ruoyi.mixun.admin.service.business.IQaAnswerService;
import com.ruoyi.mixun.admin.service.business.IQaPaperService;
import com.ruoyi.mixun.admin.service.business.IQaQuestionService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.mixun.common.utils.bean.BeanUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.MsgNotify;
import com.ruoyi.mixun.model.QaAnswer;
import com.ruoyi.mixun.model.QaPaper;
import com.ruoyi.mixun.model.QaQuestion;
import com.ruoyi.mixun.dto.QaPaperListReply;
import com.ruoyi.mixun.dto.QaQuestionListReply;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 问答卷Controller
 *
 * @author ruoyi
 * @date 2023-04-03
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.QaPaperController")
@RequestMapping("/mixun/admin/qaPaper")
public class QaPaperController extends BaseController {
    @Autowired
    private IQaPaperService qaPaperService;
    @Autowired
    private IMsgNotifyService msgNotifyService;
    @Autowired
    private IQaQuestionService qaQuestionService;
    @Autowired
    private IQaAnswerService qaAnswerService;

    /**
     * 查询问答卷列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:list')")
    @GetMapping("/list")
    public TableDataInfo list(QaPaper qaPaper) {
        startPage();
        List<QaPaper> list = qaPaperService.selectQaPaperList(qaPaper);
        return getDataTable(list);
    }

    /**
     * 导出问答卷列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:export')")
    @Log(title = "问答卷", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, QaPaper qaPaper) {
//        1、查询分页数据
        List<QaPaper> list = qaPaperService.selectQaPaperList(qaPaper);
//        2、excel对象
        ExcelUtil<QaPaper> util = new ExcelUtil<QaPaper>(QaPaper.class);
//        3、导出
        util.exportExcel(response, list, "问答卷数据");
    }

    /**
     * 获取问答卷详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {

        QaPaper one = qaPaperService.selectQaPaperById(id);
        Long uid = one.getUid();

        QaPaperListReply dto = new QaPaperListReply();

        BeanUtils.copyProperties(one, dto);

        QaQuestion qaQuestionNew = new QaQuestion();
        qaQuestionNew.setUid(uid);
        qaQuestionNew.setPaperId(one.getId());
        List<QaQuestion> list = qaQuestionService.selectQaQuestionList(qaQuestionNew);

        List<QaQuestionListReply> qaQuestionListReplies = new ArrayList<>();
        for (QaQuestion qaQuestion : list) {
            QaQuestionListReply reply = new QaQuestionListReply();
            BeanUtils.copyProperties(qaQuestion, reply);

            QaAnswer qaAnswerNew = new QaAnswer();
            qaAnswerNew.setUid(uid);
            qaAnswerNew.setPaperId(one.getId());
            qaAnswerNew.setQuestonId(qaQuestion.getId());
            List<QaAnswer> list1 = qaAnswerService.selectQaAnswerList(qaAnswerNew);
            reply.setQaAnswers(list1);
            qaQuestionListReplies.add(reply);
        }
        dto.setQaQuestionListReplies(qaQuestionListReplies);
        one.setQaPaperListReply(dto);
        return AjaxResult.success(one);
    }

    /**
     * 新增问答卷
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:add')")
    @Log(title = "问答卷", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody QaPaper qaPaper) {
        return toAjax(qaPaperService.insertQaPaper(qaPaper));
    }


    private static final String AUDIT_PAPER_MSG_NOTIFY_TITLE = "问答审核通知";
    private static final String AUDIT_PAPER_MSG_NOTIFY_CONTENT_1 = "您的问答设置已审核通过！";
    private static final String AUDIT_PAPER_MSG_NOTIFY_CONTENT_2 = "您的问答设置未审核通过！";


    /**
     * 修改问答卷
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:edit')")
    @Log(title = "问答卷", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody QaPaper qaPaper) {
        Integer status = qaPaper.getStatus();
        Long uid = qaPaper.getUid();
        String contentReported = "";
        if(status.equals(2)){
            contentReported = String.format(AUDIT_PAPER_MSG_NOTIFY_CONTENT_1, "");
        }else if(status.equals(3)){
            contentReported = String.format(AUDIT_PAPER_MSG_NOTIFY_CONTENT_2, "");
        }
        String titleReported = AUDIT_PAPER_MSG_NOTIFY_TITLE;;
        if(StringUtils.isNotBlank(contentReported)){
            //消息通知
            MsgNotify msgNotifyReported = new MsgNotify();
            msgNotifyReported.setUid(uid);
            msgNotifyReported.setTitle(titleReported);
            msgNotifyReported.setNotifyType(2);
            msgNotifyReported.setMsgType(1);
            msgNotifyReported.setContent(contentReported);
            msgNotifyReported.setCreateTime(new Date());
            msgNotifyService.insertMsgNotify(msgNotifyReported);
        }
        return toAjax(qaPaperService.updateQaPaper(qaPaper));
    }

    /**
     * 删除问答卷
     */
    @PreAuthorize("@ss.hasPermi('mixun:qaPaper:remove')")
    @Log(title = "问答卷", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(qaPaperService.deleteQaPaperByIds(ids));
    }
}
