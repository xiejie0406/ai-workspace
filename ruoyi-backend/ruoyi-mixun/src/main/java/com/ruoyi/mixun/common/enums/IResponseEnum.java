/*
 *
 *  * Copyright (C),  若依
 *  * Author:   zhangruiqun@yuliao520.cn
 *  * Description:
 *  * History:
 *  * <author>      <time>      <version>    <desc>
 *  * 修改人姓名    修改时间    版本号       描述
 *
 */

package com.ruoyi.mixun.common.enums;

/**
 * <pre>
 *  异常返回码枚举接口
 * </pre>
 *
 * @author jyw
 * @date 2019/5/2
 */
public interface IResponseEnum {

    /**
     * 获取返回码
     * @return 返回码
     */
    int getCode();

    /**
     * 获取返回信息
     * @return 返回信息
     */
    String getMessage();
}
