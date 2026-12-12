package com.ruoyi.mixun.common.enums;

import com.ruoyi.mixun.common.exception.CommonExceptionAssert;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * <p>通用返回结果</p>
 * <p>
 * 注意：4000 <= code < 5000，前端会跳转到登录页
 *
 * @author jyw
 * @date 2019 /5/2
 */
@Getter
@AllArgsConstructor
public enum CommonResponseEnum implements CommonExceptionAssert {

    /**
     * 成功
     */
    SUCCESS(0, "SUCCESS"),

    /**
     * 参数错误
     */
    BAD_REQUEST(400, "参数错误"),

    /**
     * 未授权
     */
    UNAUTHORIZED(401, "未授权"),

    /**
     * 禁止访问
     */
    FORBIDDEN(403, "禁止访问"),

    /**
     * 找不到资源
     */
    NOT_FOUND(404, "无法找到资源"),

    /**
     * 服务器的内部错误
     */
    SERVER_ERROR(500, "服务器异常"),
    /**
     * 未实现的方法
     */
    NOT_IMPLEMENTED(501, "Not Implemented"),

    /**
     * 服务器繁忙，请稍后重试
     */
    SERVER_BUSY(9998, "服务器繁忙"),

    /**
     * 5***，一般对应于{@link com.sprainkle.spring.cloud.advance.common.core.exception.ArgumentException}，系统封装的工具出现异常
     */
    DATE_NOT_NULL(5001, "日期不能为空"),

    /**
     * Datetime not null common response enum.
     */
    DATETIME_NOT_NULL(5001, "时间不能为空"),

    /**
     * Time not null common response enum.
     */
    TIME_NOT_NULL(5001, "时间不能为空"),

    /**
     * Date pattern mismatch common response enum.
     */
    DATE_PATTERN_MISMATCH(5002, "日期[%s]与格式[%s]不匹配，无法解析"),

    /**
     * Pattern not null common response enum.
     */
    PATTERN_NOT_NULL(5003, "日期格式不能为空"),

    /**
     * Pattern invalid common response enum.
     */
    PATTERN_INVALID(5003, "日期格式[%s]无法识别"),

    /**
     * Save failed common response enum.
     */
    SAVE_FAILED(5005, "保存失败"),

    /**
     * Data integrity violation common response enum.
     */
    DATA_INTEGRITY_VIOLATION(5006, "数据违反了完整性，例如主键重复，id字段未设置自增或默认值"),

    /**
     * Duplicate entry common response enum.
     */
    DUPLICATE_ENTRY(5007, "数据已存在，请检查。"),

    /**
     * Out of query scope common response enum.
     */
    OUT_OF_QUERY_SCOPE(5008, "查询范围过大，超出限制，请缩小查询范围。");

    /**
     * 返回码
     */
    private final int code;
    /**
     * 返回消息
     */
    private final String message;
}
