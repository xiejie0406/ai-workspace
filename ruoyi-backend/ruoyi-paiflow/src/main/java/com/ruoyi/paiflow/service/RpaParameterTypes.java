package com.ruoyi.paiflow.service;

/** 对应原 VarType：区分大小写，未知类型回退 string。 */
final class RpaParameterTypes {
    private RpaParameterTypes(){}
    static String jsonType(String code){
        if("Float".equals(code))return "number";
        if("Int".equals(code))return "integer";
        return "string";
    }
}
