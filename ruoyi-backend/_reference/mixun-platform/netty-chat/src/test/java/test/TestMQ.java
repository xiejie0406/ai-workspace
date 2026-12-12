//package test;
//
//import com.qipa.PlacePoliceApplication;
//import com.qipa.rabbitMq.MsgProducer;
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
//
////加上这两个注解，运行测试方法的时候就会启动SpringBoot
//@RunWith(SpringJUnit4ClassRunner.class)
//@SpringBootTest(classes = PlacePoliceApplication.class)
//public class TestMQ {
//
//    @Autowired
//    MsgProducer msgProducer;
//
//    @Test
//    public void testMQ() {
//        //直连消息
//        msgProducer.helloWorldSend("liuyunjie");
//
//        msgProducer.sendTopicA("sendTopicA");
//    }
//}
