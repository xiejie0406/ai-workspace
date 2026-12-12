package com.ruoyi.mixun.util.sms.provider;

import com.ruoyi.mixun.util.sms.exception.SmsException;

public interface SmsProvider {
    void send(String mobile, String data, Integer type) throws SmsException;
}
