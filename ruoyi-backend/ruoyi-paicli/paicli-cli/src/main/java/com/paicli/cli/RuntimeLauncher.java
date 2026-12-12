package com.paicli.cli;

import com.paicli.runtime.RuntimeLaunchRequest;

import java.io.PrintStream;
import java.util.Map;
import java.util.function.ToIntFunction;

/** 在读取模型配置或启动终端前确定唯一的运行入口。 */
final class RuntimeLauncher {
    private RuntimeLauncher() { }

    static int run(String[] args, Map<String, String> environment,
                   ToIntFunction<String[]> center, ToIntFunction<String[]> local,
                   PrintStream out, PrintStream err) {
        final RuntimeLaunchRequest request;
        try {
            request = RuntimeLaunchRequest.parse(args);
            boolean hosted = "true".equalsIgnoreCase(environment.get("PAICLI_WEB_TERMINAL"))
                    || hasValue(environment.get("PAICLI_TERMINAL_CAPABILITY_FILE"));
            if (hosted && request.mode() == RuntimeLaunchRequest.Mode.LOCAL) {
                throw new IllegalArgumentException("网页终端只允许若依联机模式");
            }
        } catch (IllegalArgumentException invalid) {
            err.println(invalid.getMessage());
            return 2;
        }
        if (request.mode() == null) {
            out.println("PaiCLI 运行方式：");
            out.println("  java -jar paicli-cli.jar --runtime local   独立命令行（当前安全装配尚未开放）");
            out.println("  java -jar paicli-cli.jar --runtime center  若依联机（中心身份、权限与记录）");
            out.println("Windows paicli.ps1 是固定联机入口，不需要再传 --runtime。");
            out.println("任务方式 /mode auto|plan|ask 与运行方式无关。联机失败不会自动切换本地。");
            String[] remaining = request.arguments();
            if (remaining.length == 0 || remaining.length == 1
                    && ("--help".equals(remaining[0]) || "-h".equals(remaining[0]))) return 0;
            err.println("请在命令开头明确指定 --runtime local 或 --runtime center。");
            return 2;
        }
        // 单次派发；即使联机返回失败，也不调用另一个入口。
        return request.mode() == RuntimeLaunchRequest.Mode.CENTER
                ? center.applyAsInt(request.arguments()) : local.applyAsInt(request.arguments());
    }

    private static boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }
}
