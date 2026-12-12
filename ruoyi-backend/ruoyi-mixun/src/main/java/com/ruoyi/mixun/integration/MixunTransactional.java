package com.ruoyi.mixun.integration;
import java.lang.annotation.*;
import org.springframework.transaction.annotation.Transactional;
/** 密询数据写入统一加入密询业务连接的事务，禁止落到平台主库事务。 */
@Target({ElementType.TYPE,ElementType.METHOD}) @Retention(RetentionPolicy.RUNTIME) @Documented
@Transactional(transactionManager="mixunTransactionManager",rollbackFor=Exception.class)
public @interface MixunTransactional {}
