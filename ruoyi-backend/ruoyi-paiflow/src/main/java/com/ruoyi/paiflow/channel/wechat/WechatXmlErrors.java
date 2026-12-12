package com.ruoyi.paiflow.channel.wechat;
import org.xml.sax.*;
/** JAXP默认handler会将异常正文片段打印到stderr；渠道解析只抛无材料的固定错误。 */
final class WechatXmlErrors implements ErrorHandler {
    static final WechatXmlErrors INSTANCE=new WechatXmlErrors();
    private WechatXmlErrors(){}
    @Override public void warning(SAXParseException invalid)throws SAXException{throw new SAXException("Invalid WeChat XML");}
    @Override public void error(SAXParseException invalid)throws SAXException{throw new SAXException("Invalid WeChat XML");}
    @Override public void fatalError(SAXParseException invalid)throws SAXException{throw new SAXException("Invalid WeChat XML");}
}
