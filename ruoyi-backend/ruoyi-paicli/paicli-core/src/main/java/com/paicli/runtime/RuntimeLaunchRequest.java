package com.paicli.runtime;

import java.util.Arrays;
import java.util.Set;

/** 进程运行方式，与对话中的 auto/plan/ask 执行方式分别管理。 */
public record RuntimeLaunchRequest(Mode mode, String[] arguments) {
    // 仅识别现有启动器的取值位置；具体值的合法性仍由原命令解析器检查。
    private static final Set<String> VALUE_OPTIONS = Set.of(
            "--prompt", "--command", "--directory", "--runner", "--session",
            "--port", "--source", "--output", "--prove-directory");
    public enum Mode { LOCAL, CENTER }

    public RuntimeLaunchRequest {
        arguments = arguments.clone();
    }

    @Override
    public String[] arguments() {
        return arguments.clone();
    }

    /** 公共入口要求方式位于参数开头；不从环境或凭据推断。 */
    public static RuntimeLaunchRequest parse(String[] args) {
        if (args == null) throw new IllegalArgumentException("启动参数不能为空");
        if (args.length == 0) return new RuntimeLaunchRequest(null, args);
        int consumed;
        String value;
        if ("--runtime".equals(args[0])) {
            if (args.length < 2) throw new IllegalArgumentException("--runtime 必须指定 local 或 center");
            value = args[1];
            consumed = 2;
        } else if (args[0] != null && args[0].startsWith("--runtime=")) {
            value = args[0].substring("--runtime=".length());
            consumed = 1;
        } else {
            rejectRuntimeArguments(args);
            return new RuntimeLaunchRequest(null, args);
        }
        Mode mode = switch (value == null ? "" : value) {
            case "local" -> Mode.LOCAL;
            case "center" -> Mode.CENTER;
            default -> throw new IllegalArgumentException("运行方式只支持 local 或 center");
        };
        String[] remaining = Arrays.copyOfRange(args, consumed, args.length);
        rejectRuntimeArguments(remaining);
        return new RuntimeLaunchRequest(mode, remaining);
    }

    /** 网页子进程是固定联机入口，旧的无方式参数仅在此处兼容。 */
    public static RuntimeLaunchRequest hosted(String[] args) {
        RuntimeLaunchRequest request = parse(args);
        if (request.mode == Mode.LOCAL) {
            throw new IllegalArgumentException("网页终端只允许若依联机模式");
        }
        return new RuntimeLaunchRequest(Mode.CENTER, request.arguments);
    }

    private static void rejectRuntimeArguments(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg == null) throw new IllegalArgumentException("启动参数不能包含空值");
            if ("--runtime".equals(arg) || arg.startsWith("--runtime=")) {
                throw new IllegalArgumentException("--runtime 只能在参数开头指定一次");
            }
            if (VALUE_OPTIONS.contains(arg) && i + 1 < args.length) {
                if (args[++i] == null) throw new IllegalArgumentException("启动参数不能包含空值");
            }
        }
    }
}
