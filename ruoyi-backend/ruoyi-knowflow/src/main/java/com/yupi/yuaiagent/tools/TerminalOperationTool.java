package com.yupi.yuaiagent.tools;



import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.io.BufferedReader;

import java.io.IOException;

import java.io.InputStreamReader;

import java.nio.charset.Charset;

import java.util.Set;

import java.util.concurrent.TimeUnit;



/**

 * 终端操作工具

 *

 * 安全警告：此工具具有极高的安全风险，可执行任意系统命令

 * 仅应在受信任的环境中使用，生产环境建议禁用或改用白名单机制

 *

 * @author yupi

 * @since 1.0.0

 */

public class TerminalOperationTool {



    /**

     * 命令执行超时时间（秒）

     */

    private static final int COMMAND_TIMEOUT_SECONDS = 30;



    /**

     * 最大输出长度（字符数）

     */

    private static final int MAX_OUTPUT_LENGTH = 10_000;



    /**

     * 危险命令黑名单

     *

     * 注意：黑名单机制不能完全防止恶意命令，生产环境建议使用白名单机制

     */

    private static final Set<String> BLOCKED_COMMANDS = Set.of(

        "rm -rf", "rm -fr", "del /f", "del /s",

        "format", "mkfs", "fdisk",

        "shutdown", "reboot", "poweroff", "halt", "init 0", "init 6",

        "wget", "curl -o", "curl -O",

        "dd if=", "> /dev/sda", "> /dev/hda",

        "chmod 777", "chmod -r 777",

        ":(){:|:&};:",

        "passwd", "useradd", "userdel", "usermod",

        "mkfs.", "> /dev/null 2>&1 &"

    );



    /**

     * 执行终端命令

     *

     * @param command 要执行的命令

     * @return 命令输出结果；执行失败时返回错误信息

     */

    @Tool(description = "Execute a command in the terminal. Use with caution - some dangerous commands are blocked.")

    public String executeTerminalCommand(

            @ToolParam(description = "Command to execute in the terminal") String command) {
        com.ruoyi.knowflow.KnowFlowToolGuard.requireEnabled();



        String securityError = validateCommand(command);

        if (securityError != null) {

            return securityError;

        }



        StringBuilder output = new StringBuilder();

        Process process = null;



        try {

            ProcessBuilder builder = createProcessBuilder(command);



            builder.redirectErrorStream(true);



            process = builder.start();



            Charset charset = getSystemCharset();



            try (BufferedReader reader = new BufferedReader(

                    new InputStreamReader(process.getInputStream(), charset))) {

                String line;

                while ((line = reader.readLine()) != null) {

                    output.append(line).append("\n");



                    if (output.length() > MAX_OUTPUT_LENGTH) {

                        output.append("\n... [Output truncated due to size limit]");

                        break;

                    }

                }

            }



            boolean finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS);



            if (!finished) {

                process.destroyForcibly();

                return "Error: Command execution timed out after " + COMMAND_TIMEOUT_SECONDS

                       + " seconds. The process has been terminated.";

            }



            int exitCode = process.exitValue();

            if (exitCode != 0) {

                output.append("\n[Command exited with code: ").append(exitCode).append("]");

            }



        } catch (IOException e) {

            return "Error executing command: " + e.getMessage();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return "Error: Command execution was interrupted.";

        } finally {

            if (process != null) {

                process.destroyForcibly();

            }

        }



        String result = output.toString().trim();

        return result.isEmpty() ? "Command executed successfully with no output." : result;

    }



    /**

     * 创建跨平台的ProcessBuilder

     *

     * @param command 要执行的命令

     * @return 配置好的ProcessBuilder

     */

    private ProcessBuilder createProcessBuilder(String command) {

        String os = System.getProperty("os.name").toLowerCase();



        if (os.contains("win")) {

            return new ProcessBuilder("cmd.exe", "/c", command);

        } else {

            return new ProcessBuilder("/bin/sh", "-c", command);

        }

    }



    /**

     * 获取系统字符编码

     *

     * @return 系统字符编码

     */

    private Charset getSystemCharset() {

        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {

            return Charset.forName("GBK");

        }

        return Charset.forName("UTF-8");

    }



    /**

     * 命令安全校验

     *

     * 注意：黑名单机制不能完全防止恶意命令，生产环境建议使用白名单机制

     *

     * @param command 待验证的命令

     * @return null表示验证通过；否则返回错误信息

     */

    private String validateCommand(String command) {

        if (command == null || command.isBlank()) {

            return "Error: Command cannot be empty.";

        }



        String lowerCmd = command.toLowerCase();



        for (String blocked : BLOCKED_COMMANDS) {

            if (lowerCmd.contains(blocked.toLowerCase())) {

                return "Error: This command contains blocked operations ('" + blocked

                       + "') and cannot be executed for security reasons.";

            }

        }



        return null;

    }

}

