package com.ruoyi.medical.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.medical.legacy.uniapp.entity.Hpv;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class MedicalHpvPartialUpdateTest {
    private String updateSql(Hpv patch) throws Exception {
        var config=new MedicalConfiguration().medicalSqlSessionFactory(mock(DataSource.class)).getConfiguration();
        return config.getMappedStatement("com.ruoyi.medical.legacy.uniapp.mapper.HpvMapper.updateById")
            .getBoundSql(Map.of("et",patch)).getSql().replaceAll("\\s+","");
    }
    @Test void omittedPriceAndCategoryAreNotWrittenByDescriptionOnlyUpdate() throws Exception {
        Hpv patch=JSON.parseObject("{\"id\":1,\"description2\":\"合成说明更新\"}",Hpv.class);
        String sql=updateSql(patch);
        assertThat(sql).contains("description2=").doesNotContain("price=").doesNotContain("cid=");
    }
    @Test void explicitZeroStillWritesPriceAndCategory() throws Exception {
        Hpv patch=JSON.parseObject("{\"id\":1,\"price\":0,\"cid\":0}",Hpv.class);
        assertThat(patch.getPrice()).isZero();assertThat(patch.getCid()).isZero();
        assertThat(updateSql(patch)).contains("price=").contains("cid=");
    }
}
