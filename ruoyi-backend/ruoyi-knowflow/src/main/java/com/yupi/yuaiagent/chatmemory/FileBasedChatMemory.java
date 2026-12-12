package com.yupi.yuaiagent.chatmemory;



import com.esotericsoftware.kryo.Kryo;

import com.esotericsoftware.kryo.io.Input;

import com.esotericsoftware.kryo.io.Output;

import lombok.extern.slf4j.Slf4j;

import org.objenesis.strategy.StdInstantiatorStrategy;

import cn.knowflow.vendor.springai.chat.memory.ChatMemory;

import cn.knowflow.vendor.springai.chat.messages.Message;



import java.io.File;

import java.io.FileInputStream;

import java.io.FileOutputStream;

import java.io.IOException;

import java.util.ArrayList;

import java.util.List;



/**

 * 基于文件持久化的对话记忆 - 使用 Kryo 序列化

 *

 * 实现 Spring AI 的 ChatMemory 接口，将对话历史持久化到本地文件系统。

 *

 * 【重要警告】

 * 1. 线程安全: 当前 Kryo 为静态单例，非线程安全！

 * 2. 并发写入: 多线程同时写入可能导致数据损坏

 *

 * TODO: 使用 ThreadLocal 或对象池解决线程安全问题

 * TODO: 添加同步控制防止并发写入

 * TODO: 限制历史消息数量，避免文件过大

 * TODO: 添加过期会话清理机制

 *

 * @author yupi

 * @see ChatMemory Spring AI 对话记忆接口

 * @see Kryo 高性能序列化框架

 */

@Slf4j

public class FileBasedChatMemory implements ChatMemory {



    /**

     * 对话历史文件存储目录

     */

    private final String BASE_DIR;



    /**

     * Kryo 序列化器实例

     *

     * 【严重警告：线程不安全】

     * Kryo 实例不是线程安全的！当前使用静态实例会导致：

     * - 多线程同时序列化时数据错乱

     * - 偶发的 NullPointerException

     * - 序列化结果损坏

     *

     * TODO: 使用 ThreadLocal 或对象池解决线程安全问题

     */

    private static final Kryo kryo = new Kryo();



    /**

     * Kryo 静态初始化配置

     */

    static {

        kryo.setRegistrationRequired(false);

        kryo.setInstantiatorStrategy(new StdInstantiatorStrategy());

    }



    /**

     * 构造函数 - 初始化文件存储目录

     *

     * @param dir 对话历史文件存储目录

     */

    public FileBasedChatMemory(String dir) {

        this.BASE_DIR = dir;

        File baseDir = new File(dir);

        if (!baseDir.exists()) {

            baseDir.mkdirs();

        }

    }



    /**

     * 添加消息到对话历史

     *

     * 【并发警告】

     * 多线程同时调用此方法可能导致消息丢失：

     * - 线程 A 读取文件（5条消息）

     * - 线程 B 读取文件（5条消息）

     * - 线程 A 添加并保存（6条消息）

     * - 线程 B 添加并保存（6条消息）← 覆盖了 A 的消息！

     *

     * TODO: 添加同步控制防止并发写入

     * TODO: 限制最大消息数量，避免文件过大

     *

     * @param conversationId 会话 ID

     * @param messages       要添加的消息列表

     */

    @Override

    public void add(String conversationId, List<Message> messages) {

        List<Message> conversationMessages = getOrCreateConversation(conversationId);

        conversationMessages.addAll(messages);

        saveConversation(conversationId, conversationMessages);

    }



    /**

     * 获取对话历史

     *

     * @param conversationId 会话 ID

     * @return 对话历史消息列表

     */

    @Override

    public List<Message> get(String conversationId) {

        return getOrCreateConversation(conversationId);

    }



    /**

     * 清除对话历史

     *

     * @param conversationId 会话 ID

     */

    @Override

    public void clear(String conversationId) {

        File file = getConversationFile(conversationId);

        if (file.exists()) {

            file.delete();

        }

    }



    /**

     * 获取或创建对话历史

     *

     * TODO: 使用 log.error() 替代 e.printStackTrace()

     * TODO: 考虑数据损坏时的处理策略

     *

     * @param conversationId 会话 ID

     * @return 对话历史消息列表

     */

    private List<Message> getOrCreateConversation(String conversationId) {

        File file = getConversationFile(conversationId);

        List<Message> messages = new ArrayList<>();

        if (file.exists()) {

            try (Input input = new Input(new FileInputStream(file))) {

                messages = kryo.readObject(input, ArrayList.class);

            } catch (IOException e) {

                e.printStackTrace();

            }

        }

        return messages;

    }



    /**

     * 保存对话历史到文件

     *

     * TODO: 使用 log.error() 替代 e.printStackTrace()

     * TODO: 实现原子写入防止数据损坏

     *

     * @param conversationId 会话 ID

     * @param messages       要保存的消息列表

     */

    private void saveConversation(String conversationId, List<Message> messages) {

        File file = getConversationFile(conversationId);

        try (Output output = new Output(new FileOutputStream(file))) {

            kryo.writeObject(output, messages);

        } catch (IOException e) {

            e.printStackTrace();

        }

    }



    /**

     * 获取对话文件对象

     *

     * @param conversationId 会话 ID

     * @return 对话文件对象

     */

    private File getConversationFile(String conversationId) {

        return new File(BASE_DIR, conversationId + ".kryo");

    }

}

