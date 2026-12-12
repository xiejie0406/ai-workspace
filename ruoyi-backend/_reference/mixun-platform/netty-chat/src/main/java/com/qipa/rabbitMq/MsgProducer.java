//package com.qipa.rabbitMq;
//
//
//import com.qipa.config.RabbitConfig;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.amqp.core.Message;
//import org.springframework.amqp.core.MessageProperties;
//import org.springframework.amqp.rabbit.connection.CorrelationData;
//import org.springframework.amqp.rabbit.core.RabbitTemplate;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//import org.springframework.web.bind.annotation.GetMapping;
//
//import java.nio.charset.StandardCharsets;
//import java.util.UUID;
//
//@Component
//public class MsgProducer implements RabbitTemplate.ConfirmCallback {
//
//    private final Logger logger = LoggerFactory.getLogger(this.getClass());
//
//    //由于rabbitTemplate的scope属性设置为ConfigurableBeanFactory.SCOPE_PROTOTYPE，所以不能自动注入
//    private RabbitTemplate rabbitTemplate;
//
//
//    /**
//     * 构造方法注入rabbitTemplate
//     */
//    @Autowired
//    public MsgProducer(RabbitTemplate rabbitTemplate) {
//        this.rabbitTemplate = rabbitTemplate;
//        rabbitTemplate.setConfirmCallback(this); //rabbitTemplate如果为单例的话，那回调就是最后设置的内容
//    }
//
//
//    // 直连模式
//    @GetMapping(value = "/helloWorldSend")
//    public Object helloWorldSend(String message) {
//        MessageProperties messageProperties = new MessageProperties();
//        messageProperties.setContentType(MessageProperties.CONTENT_TYPE_TEXT_PLAIN);
//
//        //todo 手动设置回调函数
//        rabbitTemplate.setConfirmCallback(this);
//        rabbitTemplate.send("HelloWorldQueue", new Message(message.getBytes(StandardCharsets.UTF_8), messageProperties));
//        return "message sended: " + message;
//    }
//
//
//    //【测试两个队列 连接到同一个交换器】
//    //交换器EXCHANGE_A，ROUTINGKEY_A， Topic消息
//    public void sendTopicA(String content) {
//        CorrelationData correlationId = new CorrelationData(UUID.randomUUID().toString());
//        //把消息放入ROUTINGKEY_A对应的队列当中去，对应的是队列A
//        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_A, RabbitConfig.ROUTINGKEY_A, content, correlationId);
//    }
//
//    //交换器EXCHANGE_A，ROUTINGKEY_B， Topic消息
//    public void sendTopicB(String content) {
//        CorrelationData correlationId = new CorrelationData(UUID.randomUUID().toString());
//        //把消息放入ROUTINGKEY_A对应的队列当中去，对应的是队列A
//        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_A, RabbitConfig.ROUTINGKEY_B, content, correlationId);
//    }
//
//    /**
//     * 回调函数
//     */
//    @Override
//    public void confirm(CorrelationData correlationData, boolean ack, String cause) {
//        logger.info(" 回调id:" + correlationData);
//        if (ack) {
//            logger.info("消息成功消费");
//        } else {
//            logger.info("消息消费失败:" + cause);
//        }
//    }
//
//
//}
