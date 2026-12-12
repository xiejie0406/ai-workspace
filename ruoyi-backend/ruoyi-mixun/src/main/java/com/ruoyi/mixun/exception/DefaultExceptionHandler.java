package com.ruoyi.mixun.exception;

import cn.hutool.core.date.DateUtil;
import com.google.common.collect.Maps;
import com.ruoyi.mixun.common.Result;
import com.ruoyi.mixun.common.constant.ResultStatusEnum;
import com.ruoyi.mixun.exception.ServiceException;
import com.ruoyi.mixun.config.log.DingDingLogPushHandler;
import com.ruoyi.mixun.constant.OpFunctionType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

@com.ruoyi.mixun.integration.MixunEnabled

@RestControllerAdvice(basePackages="com.ruoyi.mixun")
@Slf4j
public class DefaultExceptionHandler {

    public static final String VALIDATE_JAVA = "Validate.java";
    @Autowired
    private DingDingLogPushHandler dingDingLogPushHandler;

    @ExceptionHandler(RegisterLimitationException.class)
    public Result<Map<String, Object>> handleRegisterLimitationException(RegisterLimitationException e) {
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(AlipayNotBindingException.class)
    public Result<Map<String, Object>> handleAlipayNotBindingException(AlipayNotBindingException e) {
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Object> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        ObjectError objectError = e.getBindingResult().getAllErrors().get(0);
        return Result.failure(objectError.getDefaultMessage());
    }

    @ExceptionHandler(OperationForbiddenException.class)
    @ResponseStatus(code = HttpStatus.OK)
    public Result<Map<String, Object>> handleOperationForbiddenException(OperationForbiddenException e,
                                                                         HttpServletRequest request) {
        Map<String, Object> result = Maps.newHashMap();
        result.put("reason", e.getReason());
        result.put("punishLevel", e.getPunishLevel());
        result.put("punishReasonConfigId", e.getPunishReasonConfigId());
        result.put("title", e.getTitle());

        if (e.getEndTime() != null) {
            result.put("endTime", DateUtil.formatDateTime(e.getEndTime()));
        }

        if (e.getOpType() == OpFunctionType.LOGIN) {
            result.put("token", "");
        }
        return Result.success(result);
    }

    @ExceptionHandler(InvalidRongCloudSignatureException.class)
    @ResponseStatus(code = HttpStatus.BAD_REQUEST)
    public void handleRongCloudOnlineStatusCallbackException(Exception e, HttpServletRequest request) {
    }

    @ExceptionHandler(DeviceExistException.class)
    public Result<String> handleDeviceExistException(DeviceExistException e, HttpServletRequest request) {
        log.error("请求URL: {}, 异常信息: {}", request.getRequestURI(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(VerificationCodeNotMatchException.class)
    public Result<String> handleVerificationCodeNotMatchException(VerificationCodeNotMatchException e,
                                                                  HttpServletRequest request) {
        log.error("请求URL: {}, 异常信息: {}", request.getRequestURI(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MobileExistException.class)
    public Result<String> handleMobileExistException(MobileExistException e, HttpServletRequest request) {
        log.error("请求URL: {}, 异常信息: {}", request.getRequestURI(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(RandomChatInvalidStatusException.class)
    public Result<String> handleRandomChatInvalidStatusException(RandomChatInvalidStatusException e,
                                                                 HttpServletRequest request) {
        log.error("请求URL: {}, 异常信息: {}", request.getRequestURI(), e.getMessage());
        return Result.failure(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception e, HttpServletRequest request) {
        log.error("请求URL: {}, 异常信息: {}", request.getRequestURI(), e.getMessage());
        log.error("详细异常信息: ", e);
        if (e instanceof ServiceException) {
            //业务主动抛的异常，不发钉钉
            return Result.failure(((ServiceException) e).getCode(), e.getMessage());
        }
        if (VALIDATE_JAVA.equals(e.getStackTrace()[0].getFileName())) {
            return Result.failure(ResultStatusEnum.FAIL.getCode(), e.getMessage());
        }
        dingDingLogPushHandler.push(e, request);
        return Result.failure(e.getMessage());
    }


}
