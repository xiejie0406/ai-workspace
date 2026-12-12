package com.ruoyi.knowflow;

import com.yupi.yuaiagent.knowflow.erp.finance.config.FinanceProductionProperties;
import com.yupi.yuaiagent.knowflow.erp.finance.config.FinanceWebConfig;
import com.yupi.yuaiagent.knowflow.erp.finance.controller.FinanceAssistantController;
import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceUserContextInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.util.ServletRequestPathUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

/** 扫描映射元数据，不实例化Controller/业务服务，不连接数据库或模型。 */
class KnowFlowRouteNamespaceMigrationTest {
    private record Route(String verb, String path) { }

    @Test void everyControllerFinalRouteBelongsToKnowFlow() throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        var candidates = scanner.findCandidateComponents("com.yupi.yuaiagent");
        assertFalse(candidates.isEmpty());
        var escaped = new ArrayList<String>();
        int routeCount = 0;
        for (var candidate : candidates) {
            Class<?> type = Class.forName(candidate.getBeanClassName(), false, getClass().getClassLoader());
            for (Route route : routes(type)) {
                routeCount++;
                if (!(route.path().equals("/knowflow") || route.path().startsWith("/knowflow/"))) {
                    escaped.add(type.getName() + " " + route.verb() + " " + route.path());
                }
            }
        }
        assertTrue(routeCount > 100, "扫描应覆盖实际业务端点，不能因扫描为空误通过");
        System.out.printf("KnowFlow namespace metadata: controllers=%d routes=%d%n", candidates.size(), routeCount);
        assertEquals(List.of(), escaped, "存在脱离模块命名空间的接口");
    }

    @Test void financeFrontendRequestsMatchBothBackendRouteGroups() throws Exception {
        Path workspace = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (workspace != null && !Files.isRegularFile(workspace.resolve("frontend/admin-web/src/api/knowflow/erpFinanceAssistant.js"))) {
            workspace = workspace.getParent();
        }
        assertNotNull(workspace, "需在完整工作区核对真实前端消费者");
        String frontend = Files.readString(workspace.resolve("frontend/admin-web/src/api/knowflow/erpFinanceAssistant.js"));
        String adapter = Files.readString(workspace.resolve("frontend/admin-web/src/api/knowflow/index.js"));
        adapter += Files.readString(workspace.resolve("frontend/admin-web/src/api/knowflow/stream.js"));
        assertTrue(adapter.contains("url: modulePath(url)"), "普通请求必须委托现有modulePath适配");
        assertTrue(adapter.contains("/knowflow"), "消费者适配层必须保留模块前缀");
        var requests = Pattern.compile("request\\.(get|post|put|delete)\\(\\s*(['`])([^'`]+)\\2").matcher(frontend);
        Set<Route> backend = routes(FinanceAssistantController.class);
        Set<String> riskActions = Set.of("assign", "process", "resolve", "close", "ignore", "reopen");
        Set<String> declaredActions = new TreeSet<>();
        var riskPattern = Pattern.compile("/knowflow/erp/finance/risks/\\{[^}]+}/([a-z]+)");
        for (Route route : backend) {
            var action = riskPattern.matcher(route.path());
            if (route.verb().equals("POST") && action.matches()) declaredActions.add(action.group(1));
        }
        assertEquals(riskActions, declaredActions, "风险动作必须是既有六个固定POST路径，不能放宽为任意动态段");
        assertFalse(backend.stream().anyMatch(route -> route.verb().equals("POST")
                        && route.path().matches("/knowflow/erp/finance/risks/\\{[^}]+}/\\{[^}]+}")),
                "风险动作不能额外注册接收任意action的动态路径");
        String financePage = Files.readString(workspace.resolve("frontend/admin-web/src/views/knowflow/pages/ErpFinance.vue"));
        var pageCalls = Pattern.compile("handleFinanceRisk\\(\\{[^}]*?action:\\s*'([^']+)'").matcher(financePage);
        Set<String> pageActions = new TreeSet<>();
        while (pageCalls.find()) pageActions.add(pageCalls.group(1));
        assertFalse(pageActions.isEmpty(), "必须核对真实页面使用的风险动作");
        assertTrue(riskActions.containsAll(pageActions), "页面风险动作超出当前后端固定动作协议");
        int consumers = 0;
        boolean erp = false, ai = false;
        Set<Route> expectedRoutes = new LinkedHashSet<>();
        while (requests.find()) {
            String rawSuffix = requests.group(3);
            String suffix = rawSuffix.replaceAll("\\$\\{[^}]+}", "{}");
            if (!(suffix.startsWith("/erp/finance/") || suffix.startsWith("/erp-ai/finance/"))) continue;
            consumers++;
            erp |= suffix.startsWith("/erp/finance/"); ai |= suffix.startsWith("/erp-ai/finance/");
            String verb = requests.group(1).toUpperCase(Locale.ROOT);
            if (rawSuffix.contains("${action}")) {
                for (String action : riskActions) {
                    String fixedActionPath = rawSuffix.replace("${action}", action).replaceAll("\\$\\{[^}]+}", "{}");
                    expectedRoutes.add(new Route(verb, "/knowflow" + fixedActionPath));
                }
            } else expectedRoutes.add(new Route(verb, "/knowflow" + suffix));
        }
        // 第37个调用使用显式pathMap；展开其五种已有报表，不遗漏变量形式的消费者。
        assertTrue(frontend.contains("request.post(pathMap[reportType] || pathMap.finance_daily"));
        var reportPaths = Pattern.compile("\\b\\w+\\s*:\\s*'(/erp/finance/reports/[^']+)'").matcher(frontend);
        int reports = 0;
        while (reportPaths.find()) { reports++; expectedRoutes.add(new Route("POST", "/knowflow" + reportPaths.group(1))); }
        assertEquals(5, reports, "必须覆盖当前报表映射的全部固定路径");
        consumers++;
        var allCalls = Pattern.compile("request\\.(get|post|put|patch|delete)\\(").matcher(frontend);
        int actualCalls = 0;
        while (allCalls.find()) actualCalls++;
        assertEquals(actualCalls, consumers, "存在未解析的财务API调用表达式");
        var unmatched = new ArrayList<Route>();
        for (Route expected : expectedRoutes) {
            boolean found = backend.stream().anyMatch(route -> route.verb().equals(expected.verb())
                    && route.path().replaceAll("\\{[^}]+}", "{}").equals(expected.path()));
            if (!found) unmatched.add(expected);
        }
        assertTrue(consumers >= 30, "必须核对实际全部财务请求，不能只检查示例URL");
        assertTrue(erp && ai, "必须覆盖财务业务与AI两组接口");
        System.out.printf("KnowFlow finance contract: frontendRequests=%d expandedRoutes=%d backendRoutes=%d pageRiskActions=%s%n", consumers, expectedRoutes.size(), backend.size(), pageActions);
        assertEquals(List.of(), unmatched, "前端财务请求与后端最终映射不匹配");
    }

    @Test void bothFinanceGroupsRemainCoveredByIdentityInterceptor() {
        class InspectableRegistry extends InterceptorRegistry {
            List<Object> entries() { return getInterceptors(); }
        }
        var registry = new InspectableRegistry();
        new FinanceWebConfig(new FinanceUserContextInterceptor(new FinanceProductionProperties())).addInterceptors(registry);
        var interceptors = registry.entries().stream().filter(MappedInterceptor.class::isInstance)
                .map(MappedInterceptor.class::cast).toList();
        assertEquals(1, interceptors.size());
        for (String path : List.of("/knowflow/erp/finance/receivables", "/knowflow/erp-ai/finance/overview")) {
            var request = new MockHttpServletRequest("GET", path);
            ServletRequestPathUtils.parseAndCache(request);
            assertTrue(interceptors.get(0).matches(request), "缺少财务身份拦截：" + path);
        }
    }

    private Set<Route> routes(Class<?> type) {
        RequestMapping classMapping = AnnotatedElementUtils.findMergedAnnotation(type, RequestMapping.class);
        String[] prefixes = classMapping == null ? new String[]{""} : paths(classMapping);
        var result = new LinkedHashSet<Route>();
        for (var method : type.getMethods()) {
            RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            if (mapping == null) continue;
            RequestMappingInfo combined = RequestMappingInfo.paths(prefixes).build()
                    .combine(RequestMappingInfo.paths(paths(mapping)).build());
            String[] verbs = mapping.method().length == 0 ? new String[]{"ANY"}
                    : Arrays.stream(mapping.method()).map(Enum::name).toArray(String[]::new);
            for (String path : combined.getPatternValues()) for (String verb : verbs) result.add(new Route(verb, path));
        }
        return result;
    }
    private String[] paths(RequestMapping mapping) {
        if (mapping.path().length != 0) return mapping.path();
        if (mapping.value().length != 0) return mapping.value();
        return new String[]{""};
    }
}
