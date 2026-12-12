package com.yupi.yuaiagent.controller;



import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.RestController;



import java.lang.management.ManagementFactory;

import java.lang.management.MemoryMXBean;

import java.lang.management.RuntimeMXBean;

import java.util.HashMap;

import java.util.Map;



/**

 * 健康检查控制器

 *

 * 提供应用健康状态检查接口，用于：

 * - 负载均衡器健康探测 - Nginx、云厂商 SLB 等

 * - Kubernetes 探针 - 存活探针（Liveness）、就绪探针（Readiness）

 * - 运维监控 - 监控系统定期检查服务状态

 * - 服务注册中心 - Nacos、Eureka 等心跳检测

 *

 * 【接口说明】

 * - /health - 完整健康检查，返回状态、时间戳、内存等

 * - /health/liveness - 存活探针，返回简单的 OK

 * - /health/readiness - 就绪探针，返回简单的 OK

 *

 * 【Kubernetes 配置示例】

 * livenessProbe:

 *   httpGet:

 *     path: /api/health/liveness

 *     port: 8123

 *   initialDelaySeconds: 30

 *   periodSeconds: 10

 *

 * readinessProbe:

 *   httpGet:

 *     path: /api/health/readiness

 *     port: 8123

 *   initialDelaySeconds: 5

 *   periodSeconds: 5

 *

 * @author yupi

 */

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@org.springframework.web.bind.annotation.RequestMapping("/knowflow")

@Tag(name = "健康检查", description = "应用健康状态检查接口")

public class HealthController {



    /**

     * 应用启动时间（毫秒时间戳）

     *

     * 用于计算应用运行时长

     */

    private static final long START_TIME = System.currentTimeMillis();



    /**

     * 完整健康检查

     *

     * 返回应用的详细健康状态信息，包括：

     * - status: 运行状态（UP/DOWN）

     * - timestamp: 当前时间戳

     * - uptime: 运行时长（秒）

     * - memory: 内存使用情况

     * - jvm: JVM 信息

     *

     * 适用于监控系统采集详细指标，如 Prometheus、Grafana 等

     *

     * @return 健康状态详情 Map

     */

    @Operation(summary = "完整健康检查", description = "返回应用详细健康状态，包括内存、运行时长等")

    @GetMapping("/health")

    public Map<String, Object> health() {

        Map<String, Object> result = new HashMap<>(8);



        // 基础状态信息

        result.put("status", "UP");

        result.put("timestamp", System.currentTimeMillis());



        // 运行时长（秒）

        long uptimeSeconds = (System.currentTimeMillis() - START_TIME) / 1000;

        result.put("uptime", uptimeSeconds);



        // 内存使用信息

        result.put("memory", getMemoryInfo());



        // JVM 信息

        result.put("jvm", getJvmInfo());



        return result;

    }



    /**

     * 存活探针（Liveness Probe）

     *

     * 用于 Kubernetes 或负载均衡器判断容器/实例是否需要重启。

     *

     * 【设计原则】

     * - 只要应用进程存活，就返回成功

     * - 不检查外部依赖（数据库、Redis 等）

     * - 响应要快，避免超时

     *

     * 【何时返回失败】

     * - 应用陷入死锁

     * - 内存溢出导致无法响应

     * - 其他需要重启才能恢复的故障

     *

     * @return 固定返回 "OK"

     */

    @Operation(summary = "存活探针", description = "Kubernetes Liveness Probe，判断容器是否需要重启")

    @GetMapping("/health/liveness")

    public String liveness() {

        return "OK";

    }



    /**

     * 就绪探针（Readiness Probe）

     *

     * 用于 Kubernetes 或负载均衡器判断容器/实例是否可以接收流量。

     *

     * 【设计原则】

     * - 应用已完成初始化

     * - 关键依赖（如数据库）可用

     * - 可以正常处理请求

     *

     * 【可扩展检查项】

     * - 数据库连接是否正常

     * - Redis 连接是否正常

     * - 外部 API 是否可达

     * - AI 模型服务（DashScope）是否可用

     *

     * 当前实现：简单返回 OK，可根据需要扩展检查逻辑

     *

     * @return 固定返回 "OK"

     */

    @Operation(summary = "就绪探针", description = "Kubernetes Readiness Probe，判断容器是否可以接收流量")

    @GetMapping("/health/readiness")

    public String readiness() {

        // TODO: 可在此添加依赖服务检查，例如：

        // - 数据库连接检查

        // - AI 服务可用性检查

        // - 向量数据库（PgVector）连接检查

        //

        // 示例：

        // if (!checkDatabaseConnection()) {

        //     throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Database not available");

        // }

        return "OK";

    }



    /**

     * 获取内存使用信息

     *

     * 通过 JMX（Java Management Extensions）获取 JVM 内存使用详情

     *

     * @return 内存信息 Map，包含：

     *         - heapUsed: 已使用堆内存

     *         - heapMax: 最大堆内存

     *         - heapUsage: 堆内存使用率

     *         - nonHeapUsed: 已使用非堆内存

     */

    private Map<String, Object> getMemoryInfo() {

        Map<String, Object> memory = new HashMap<>(4);

        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();



        // 堆内存（用于存放对象实例）

        long heapUsed = memoryBean.getHeapMemoryUsage().getUsed();

        long heapMax = memoryBean.getHeapMemoryUsage().getMax();

        memory.put("heapUsed", formatBytes(heapUsed));

        memory.put("heapMax", formatBytes(heapMax));

        memory.put("heapUsage", String.format("%.1f%%", (double) heapUsed / heapMax * 100));



        // 非堆内存（用于存放类元数据、JIT 编译代码等）

        long nonHeapUsed = memoryBean.getNonHeapMemoryUsage().getUsed();

        memory.put("nonHeapUsed", formatBytes(nonHeapUsed));



        return memory;

    }



    /**

     * 获取 JVM 信息

     *

     * @return JVM 信息 Map，包含：

     *         - name: JVM 名称

     *         - version: JVM 规范版本

     *         - vendor: JVM 厂商

     */

    private Map<String, Object> getJvmInfo() {

        Map<String, Object> jvm = new HashMap<>(4);

        RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();



        jvm.put("name", runtimeBean.getVmName());

        jvm.put("version", runtimeBean.getSpecVersion());

        jvm.put("vendor", runtimeBean.getVmVendor());



        return jvm;

    }



    /**

     * 格式化字节数为人类可读字符串

     *

     * 自动选择合适的单位（B、KB、MB、GB）

     *

     * @param bytes 字节数

     * @return 格式化后的字符串，如 "256.5 MB"

     */

    private String formatBytes(long bytes) {

        if (bytes < 1024) {

            return bytes + " B";

        } else if (bytes < 1024 * 1024) {

            return String.format("%.1f KB", bytes / 1024.0);

        } else if (bytes < 1024 * 1024 * 1024) {

            return String.format("%.1f MB", bytes / (1024.0 * 1024));

        } else {

            return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));

        }

    }

}

