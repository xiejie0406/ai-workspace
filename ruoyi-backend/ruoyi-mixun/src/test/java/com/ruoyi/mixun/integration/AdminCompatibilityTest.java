package com.ruoyi.mixun.integration;

import com.ruoyi.mixun.admin.service.business.IRedPackGetService;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.model.User;
import com.ruoyi.mixun.web.controller.business.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import javax.sql.DataSource;
import java.io.IOException;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 无真实数据库/HTTP/红包跳转：验证实际权限元数据、输入失败边界及MyBatis生成SQL。 */
class AdminCompatibilityTest {
    @Test void adminActionsUseTheirOwnBusinessPermissions() {
        for (Class<?> controller : new Class<?>[]{AppDictionaryController.class,
                UserAuthInfoController.class, UserComplainInfoController.class, RedPackGetController.class}) {
            for (var method : controller.getDeclaredMethods()) {
                PreAuthorize annotation = method.getAnnotation(PreAuthorize.class);
                if (annotation != null) assertTrue(annotation.value().contains("hasPermi('mixun:"), method.toString());
            }
        }
        try {
            assertEquals("@ss.hasPermi('mixun:redPackGet:add')", RedPackGetController.class
                    .getMethod("importRedPackUrl", MultipartFile.class).getAnnotation(PreAuthorize.class).value());
            for (String method : new String[]{"changeidCardAuditStatus", "changevideoAuditStatus", "changepictureAuditStatus"}) {
                assertEquals("@ss.hasPermi('mixun:userAuthInfo:edit')", UserAuthInfoController.class
                        .getMethod(method, com.ruoyi.mixun.model.UserAuthInfo.class).getAnnotation(PreAuthorize.class).value());
            }
        } catch (ReflectiveOperationException e) { fail(e); }
    }

    @Test void invalidOrUnreadableImportDoesNotWriteOrReportSuccess() throws Exception {
        var service = mock(IRedPackGetService.class);
        var controller = new RedPackGetController();
        ReflectionTestUtils.setField(controller, "redPackGetService", service);
        assertEquals(500, controller.importRedPackUrl(null).get("code"));
        assertEquals(500, controller.importRedPackUrl(new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0])).get("code"));
        assertEquals(500, controller.importRedPackUrl(new MockMultipartFile("file", "links.csv", "text/plain", "abc".getBytes())).get("code"));
        assertEquals(500, controller.importRedPackUrl(new MockMultipartFile("file", "blank.txt", "text/plain", "  \n\n".getBytes())).get("code"));
        var broken = mock(MultipartFile.class);
        when(broken.getOriginalFilename()).thenReturn("broken.txt");
        when(broken.getInputStream()).thenThrow(new IOException("test"));
        assertEquals(500, controller.importRedPackUrl(broken).get("code"));
        verifyNoInteractions(service);
    }

    @Test void importKeepsNonBlankRowsAndPropagatesSaveFailure() {
        var service = mock(IRedPackGetService.class);
        var controller = new RedPackGetController();
        ReflectionTestUtils.setField(controller, "redPackGetService", service);
        var file = new MockMultipartFile("file", "links.txt", "text/plain", "  fixture-one \n\nfixture-two\n".getBytes());
        when(service.batchInsertRedPackGet(anyList())).thenAnswer(call -> {
            java.util.List<com.ruoyi.mixun.model.RedPackGet> records = call.getArgument(0);
            assertEquals(2, records.size());
            assertEquals("fixture-one", records.get(0).getRedPackUrl());
            assertEquals("fixture-two", records.get(1).getRedPackUrl());
            return false;
        });
        assertEquals(500, controller.importRedPackUrl(file).get("code"));
        doReturn(true).when(service).batchInsertRedPackGet(anyList());
        assertEquals(200, controller.importRedPackUrl(file).get("code"));
    }

    @Test void actualMapperSqlBindsCopyFieldsTimestampAndMixunFilter() throws Exception {
        DataSource source = mock(DataSource.class);
        var config = new MixunModuleConfiguration().mixunSqlSessionFactory(source).getConfiguration();
        Product product = new Product();
        product.setId(1L); product.setDescription("sample"); product.setCornerDesc("label");
        product.setCreateAt(LocalDateTime.of(2026, 12, 6, 0, 0));
        String prefix = "com.ruoyi.mixun.mapper.ProductMapper.";
        var insert = config.getMappedStatement(prefix + "insertProduct").getBoundSql(product);
        assertTrue(insert.getSql().contains("description"));
        assertTrue(insert.getSql().contains("corner_desc"));
        assertTrue(insert.getParameterMappings().stream().anyMatch(m -> m.getProperty().equals("createAt")));
        assertFalse(insert.getParameterMappings().stream().anyMatch(m -> m.getProperty().equals("create_at")));
        var update = config.getMappedStatement(prefix + "updateProduct").getBoundSql(product);
        assertTrue(update.getSql().contains("description = ?"));
        assertTrue(update.getSql().contains("corner_desc = ?"));
        for (String field : new String[]{"description", "cornerDesc"}) {
            assertTrue(config.getResultMap("com.ruoyi.mixun.mapper.ProductMapper.ProductResult").getResultMappings()
                    .stream().anyMatch(mapping -> mapping.getProperty().equals(field)));
        }
        String userStatement = "com.ruoyi.mixun.mapper.UserMapper.selectUserList";
        User user = new User(); user.setMixunId("fixture-id");
        var query = config.getMappedStatement(userStatement).getBoundSql(user);
        assertTrue(query.getSql().contains("mixun_id = ?"));
        assertTrue(query.getParameterMappings().stream().anyMatch(m -> m.getProperty().equals("mixunId")));
        user.setMixunId(null);
        assertFalse(config.getMappedStatement(userStatement).getBoundSql(user).getSql().contains("mixun_id = ?"));
        user.setMixunId("");
        assertFalse(config.getMappedStatement(userStatement).getBoundSql(user).getSql().contains("mixun_id = ?"));
        verify(source, never()).getConnection();
    }
}
