package com.ruoyi.mixun.common;

import com.ruoyi.mixun.common.utils.StringUtils;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import io.swagger.annotations.ApiModelProperty;

import java.io.Serializable;

/**
 * API接口返回对象
 *
 * @author junjay
 */
public class Result<T> implements Serializable {
    private static final long serialVersionUID = -3698284193730492825L;

    @ApiModelProperty(value = "返回状态码,code=0(成功)/否则错误")
    private Integer code;
    @ApiModelProperty(value = "返回消息提示")
    private String msg;
    @ApiModelProperty(value = "返回Data结果")
    private T data;

    private long total;

    public static Result<Void> success() {
        Result<Void> result = new Result<>();
        result.code = ResultStatusEnum.SUCCESS.getCode();
        result.msg = ResultStatusEnum.SUCCESS.getMessage();
        return result;
    }

    public static <T> Result<T> success(int code, String msg, T data) {
        Result<T> result = new Result<>();
        result.code = code;
        result.msg = msg;
        result.data = data;
        return result;
    }

    public static <T> Result<T> success(int code, String msg) {
        return success(ResultStatusEnum.SUCCESS.getCode(), ResultStatusEnum.SUCCESS.getMessage(), null);
    }

    public static <T> Result<T> success(T data) {
        return success(ResultStatusEnum.SUCCESS.getCode(), ResultStatusEnum.SUCCESS.getMessage(), data);
    }

    public static <T> Result<T> failure(int code, String msg) {
        Result<T> result = new Result<>();
        result.code = code;
        result.msg = msg;
        result.data = null;
        return result;
    }

    public static <T> Result<T> failure(String msg) {
        if(StringUtils.isBlank(msg)){
            return failure();
        }
        return failure(ResultStatusEnum.FAIL.getCode(), msg);
    }

    public static <T> Result<T> failure() {
        return failure(ResultStatusEnum.BAD_REQUEST.getCode(), ResultStatusEnum.BAD_REQUEST.getMessage());
    }


    public Integer getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }


    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    @Override
    public String toString() {
        return JSONObject.toJSONString(this, SerializerFeature.WriteMapNullValue);
    }
}
