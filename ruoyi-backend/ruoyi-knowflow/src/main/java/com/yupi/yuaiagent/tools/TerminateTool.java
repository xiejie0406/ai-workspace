package com.yupi.yuaiagent.tools;



import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



/**

 * 终止信号工具

 * 允许AI Agent主动终止当前任务执行,用于ReAct循环的正常退出机制

 *

 * @author yupi

 * @since 1.0.0

 * @see com.yupi.yuaiagent.agent.ReActAgent

 */

public class TerminateTool {



    /**

     * 默认终止消息

     */

    private static final String DEFAULT_TERMINATION_MESSAGE = "任务结束";



    /**

     * 终止当前任务

     *

     * @param reason 终止原因说明

     * @return 终止确认消息

     */

    @Tool(description = """

            Terminate the interaction when the task is completed OR when unable to proceed further.



            Call this tool when:

            1. All requested tasks have been successfully completed

            2. An unrecoverable error has occurred

            3. Required information is missing and cannot be obtained

            4. Further user input is required before proceeding



            Optionally provide a reason to explain why the task is being terminated.

            """)

    public String doTerminate(

            @ToolParam(description = "Optional reason for termination (e.g., 'All tasks completed' or 'Missing configuration')")

            String reason) {



        // 如果提供了原因，则附加到返回消息中

        if (reason != null && !reason.isBlank()) {

            return DEFAULT_TERMINATION_MESSAGE + ": " + reason;

        }



        return DEFAULT_TERMINATION_MESSAGE;

    }



    /**

     * 终止当前任务(无参数版本)

     *

     * @return 默认终止确认消息

     */

    @Tool(description = "Signal that all tasks have been completed successfully. Use this for simple task completion.")

    public String terminate() {

        return doTerminate(null);

    }

}

