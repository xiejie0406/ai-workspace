package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import java.util.HashSet;
import java.util.Set;

class MedicalIsolationTest {
    @Test
    void disabledModuleRegistersNoDatabaseOrBusinessBeans() {
        try (var context=new AnnotationConfigApplicationContext()) {
            context.scan("com.ruoyi.medical");
            context.refresh();
            assertThat(context.getBeansOfType(DataSource.class)).isEmpty();
            assertThat(context.containsBean("medicalPatientController")).isFalse();
            assertThat(context.containsBean("medicalUploadController")).isFalse();
            assertThat(context.containsBean("medicalRuntimeWarmup")).isFalse();
            assertThat(context.containsBean("deptController")).isFalse();
        }
    }
    @Test
    void dedicatedFactoryParsesBusinessMappersWithoutOpeningDatabaseAndHasPagination() throws Exception {
        DataSource source=mock(DataSource.class);
        var factory=new MedicalConfiguration().medicalSqlSessionFactory(source);
        var config=factory.getConfiguration();
        assertThat(config.getInterceptors()).anyMatch(p->p instanceof MybatisPlusInterceptor);
        assertThat(config.getMappedStatementNames()).anyMatch(n->n.contains("DeptMapper.selectPage"));
        assertThat(config.getMappedStatementNames()).noneMatch(n->n.contains(".sys.mapper."));
        verifyNoInteractions(source);
    }
    @Test
    void rejectsNonMysqlConnectionBeforeConstructingDataSource() {
        assertThatThrownBy(()->new MedicalConfiguration().medicalDataSource("jdbc:h2:mem:platform","x","x"))
            .isInstanceOf(IllegalArgumentException.class);
    }
    @Test
    void enablingMedicalKeepsPlatformDefaultTransactionManagerAndUsesQualifiedMedicalManager() {
        DataSource platform=mock(DataSource.class);
        new ApplicationContextRunner()
            .withBean("platformDataSource",DataSource.class,()->platform,bean->bean.setPrimary(true))
            .withUserConfiguration(MedicalConfiguration.class)
            .withConfiguration(AutoConfigurations.of(DataSourceTransactionManagerAutoConfiguration.class))
            .withPropertyValues("medical.enabled=true","medical.datasource.url=jdbc:mysql://127.0.0.1:1/never-connect",
                "medical.datasource.username=fixture","medical.datasource.password=fixture")
            .run(context->{
                assertThat(context).hasNotFailed();
                var ordinary=context.getBean("transactionManager",DataSourceTransactionManager.class);
                var medical=context.getBean("medicalTransactionManager",DataSourceTransactionManager.class);
                assertThat(ordinary.getDataSource()).isSameAs(platform);
                assertThat(medical.getDataSource()).isSameAs(context.getBean("medicalDataSource"));
                assertThat(context.getBeanProvider(PlatformTransactionManager.class).getObject()).isSameAs(ordinary);
                assertThat(((com.alibaba.druid.pool.DruidDataSource)medical.getDataSource()).getConnectCount()).isZero();
                verifyNoInteractions(platform);
            });
    }
    @Test
    void proposedDevelopmentColumnsMatchActualMybatisPlusMetadataWithoutClaimingOriginalSchema() throws Exception {
        new MedicalConfiguration().medicalSqlSessionFactory(mock(DataSource.class));
        try(var stream=getClass().getResourceAsStream("/db/manual/medical-development-schema.metadata.json")) {
            assertThat(stream).isNotNull();
            var metadata=JSON.parseObject(stream.readAllBytes());
            assertThat(metadata.getBooleanValue("originalDatabaseSchemaVerified")).isFalse();
            assertThat(metadata.getBooleanValue("databaseExecutionPerformed")).isFalse();
            var tables=metadata.getJSONArray("tables");assertThat(tables).hasSize(21);
            for(int n=0;n<tables.size();n++) {
                var table=tables.getJSONObject(n);
                var actual=TableInfoHelper.getTableInfo(Class.forName(table.getString("entityClass")));
                assertThat(actual).as(table.getString("table")).isNotNull();
                assertThat(actual.getTableName()).isEqualTo(table.getString("table"));
                Set<String> expected=new HashSet<>();expected.add(actual.getKeyColumn());
                for(var field:actual.getFieldList())expected.add(field.getColumn());
                Set<String> proposed=new HashSet<>();
                for(var item:table.getJSONArray("columns"))proposed.add(((com.alibaba.fastjson2.JSONObject)item).getString("column"));
                assertThat(proposed).as(table.getString("table")).containsExactlyInAnyOrderElementsOf(expected);
                assertThat(table.getJSONArray("xmlUnresolvedColumns")).isEmpty();
            }
        }
    }
}
