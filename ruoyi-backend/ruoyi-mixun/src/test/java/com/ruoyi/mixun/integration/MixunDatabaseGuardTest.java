package com.ruoyi.mixun.integration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MixunDatabaseGuardTest {
    @Test void runtimeKeepsOnlyPlatformLogbackProvider(){
        var providers=java.util.ServiceLoader.load(org.slf4j.spi.SLF4JServiceProvider.class).stream().map(value->value.type().getName()).toList();
        assertEquals(java.util.List.of("ch.qos.logback.classic.spi.LogbackServiceProvider"),providers);
    }
    @Test void acceptsExplicitExistingBusinessSchema(){assertDoesNotThrow(()->MixunDatabaseConfiguration.verifySchema("jdbc:mysql://localhost:3306/mixun_test?useSSL=false","mixun_test"));}
    @Test void rejectsPlatformDatabaseAndImplicitFallback(){assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifySchema("jdbc:mysql://localhost:3306/ry-vue","mixun"));assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifySchema(null,"mixun"));assertThrows(IllegalStateException.class,()->MixunDatabaseConfiguration.verifySchema("jdbc:mysql://localhost/mixun",null));}
}
