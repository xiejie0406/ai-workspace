package com.ruoyi.mixun.util;

public interface Lock {

    Boolean acquire(String lockName, Long expireTime);

    Boolean release(String lockName);

}
