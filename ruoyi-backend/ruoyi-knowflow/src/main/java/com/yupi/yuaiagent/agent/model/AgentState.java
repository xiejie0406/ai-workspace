package com.yupi.yuaiagent.agent.model;



/**

 * Agent 执行状态枚举 - 定义 Agent 的生命周期状态

 *

 * 【状态说明】

 * | 状态 | 含义 | 可转换到 |

 * | IDLE | 空闲，等待任务 | RUNNING |

 * | RUNNING | 执行中，正在处理 | FINISHED, ERROR |

 * | FINISHED | 已完成，任务结束 | IDLE（reset后） |

 * | ERROR | 异常，执行失败 | IDLE（reset后） |

 *

 * 【状态转换图】

 *                    +-------------------------+

 *                    |                         |

 *                    |         step()          |

 *                    |         循环            |

 *                    v                         |

 *   +----------+  run()  +-----------+        |

 *   |   IDLE   | ------> |  RUNNING  |<-------+

 *   +----------+         +-----+-----+

 *        ^                     |

 *        |                  完成或异常

 *        |                     |

 *     reset()          +-------+-------+

 *        |             v               v

 *        |      +----------+     +---------+

 *        +----- | FINISHED |     |  ERROR  |

 *               +----------+     +---------+

 *

 * @author yupi

 * @see com.yupi.yuaiagent.agent.BaseAgent Agent 基类

 */

public enum AgentState {



    /**

     * 空闲状态 - Agent 等待接收新任务

     *

     * 初始状态，Agent 创建后的默认状态。

     * 只有在 IDLE 状态下才能调用 run() 方法启动任务。

     *

     * 【进入条件】

     * - Agent 刚创建

     * - 调用 reset() 方法重置（如果实现了）

     *

     * 【可转换到】

     * - RUNNING - 调用 run() 方法时

     */

    IDLE,



    /**

     * 运行中状态 - Agent 正在执行任务

     *

     * 任务执行过程中的状态，此时 Agent 正在循环执行 step() 方法。

     * 在此状态下不能接收新任务。

     *

     * 【进入条件】

     * - 调用 run() 或 runStream() 方法时

     *

     * 【可转换到】

     * - FINISHED - 任务正常完成或达到最大步骤

     * - ERROR - 执行过程中发生异常

     */

    RUNNING,



    /**

     * 已完成状态 - Agent 成功完成任务

     *

     * 任务正常结束的状态，可能因为：

     * - 调用了终止工具（doTerminate）

     * - 达到最大执行步骤数

     * - Agent 判断任务已完成（think 返回 false）

     *

     * 【进入条件】

     * - 任务正常完成

     * - 达到 maxSteps 限制

     *

     * 【后续操作】

     * - 需要调用 reset() 才能再次使用（如果实现了）

     * - 可以获取执行结果

     */

    FINISHED,



    /**

     * 错误状态 - Agent 执行过程中发生异常

     *

     * 任务异常终止的状态，可能因为：

     * - 工具调用失败

     * - LLM 调用失败

     * - SSE 连接超时

     * - 其他运行时异常

     *

     * 【进入条件】

     * - 执行过程中抛出异常

     * - SSE 连接超时

     *

     * 【后续操作】

     * - 需要调用 reset() 才能再次使用（如果实现了）

     * - 可以检查错误信息

     */

    ERROR;



    /*

     * ==================== 扩展优化建议 ====================

     *

     * 1. 【状态描述】添加中文描述方法

     *

     *    public String getDescription() {

     *        return switch (this) {

     *            case IDLE -> "空闲";

     *            case RUNNING -> "运行中";

     *            case FINISHED -> "已完成";

     *            case ERROR -> "错误";

     *        };

     *    }

     *

     * 2. 【状态转换验证】

     *

     *    public boolean canTransitionTo(AgentState target) {

     *        return switch (this) {

     *            case IDLE -> target == RUNNING;

     *            case RUNNING -> target == FINISHED || target == ERROR;

     *            case FINISHED, ERROR -> target == IDLE;  // 需要 reset

     *        };

     *    }

     *

     * 3. 【终止状态判断】

     *

     *    public boolean isTerminal() {

     *        return this == FINISHED || this == ERROR;

     *    }

     *

     *    public boolean isActive() {

     *        return this == RUNNING;

     *    }

     *

     * 4. 【扩展状态】支持更复杂的场景

     *

     *    PAUSED,     // 暂停状态，支持任务暂停/恢复

     *    CANCELLED,  // 取消状态，用户主动取消任务

     *    TIMEOUT     // 超时状态，与 ERROR 区分

     *

     * 5. 【状态变更事件】

     *

     *    public interface StateChangeListener {

     *        void onStateChange(AgentState from, AgentState to);

     *    }

     */

}

