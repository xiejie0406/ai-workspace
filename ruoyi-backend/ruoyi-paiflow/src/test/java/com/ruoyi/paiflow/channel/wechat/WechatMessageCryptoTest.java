package com.ruoyi.paiflow.channel.wechat;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WechatMessageCryptoTest {
    @Test void realOriginalCodecRoundTripRejectsForgedSignatureAndWrongApp()throws Exception{
        String key=Base64.getEncoder().withoutPadding().encodeToString(new byte[32]);String token="fixture-token",app="fixture-component";
        var original=new WXBizMsgCrypt(token,key,app);String input="<xml><AppId>fixture-component</AppId><InfoType>authorized</InfoType><AuthorizerAppid>wx-test</AuthorizerAppid></xml>";
        String envelope=original.encryptMsg(input,"1234567890","nonce");String signature=XMLParse.extract(envelope,new String[]{"MsgSignature"}).get("MsgSignature");
        var crypto=new WechatMessageCrypto(token,key,app);assertEquals(input,crypto.decryptMessage(signature,"1234567890","nonce",envelope));assertThrows(IllegalArgumentException.class,()->crypto.decryptMessage("0".repeat(40),"1234567890","nonce",envelope));assertThrows(IllegalArgumentException.class,()->new WechatMessageCrypto(token,key,"other-app").decryptMessage(signature,"1234567890","nonce",envelope));
    }
    @Test void noSimplifiedAlwaysTrueSignatureOrMockAuthorizationRemains()throws Exception{
        String key=Base64.getEncoder().withoutPadding().encodeToString(new byte[32]);var crypto=new WechatMessageCrypto("token",key,"app");assertFalse(crypto.verifySignature("anything","1","nonce"));assertFalse(crypto.verifySignature("0".repeat(40),"1","nonce"));assertThrows(IllegalArgumentException.class,()->crypto.decryptMessage("0".repeat(40),"1","nonce","<xml/>"));
    }
    @Test void callbackParserRejectsExternalEntities(){String xml="<!DOCTYPE xml [<!ENTITY xxe SYSTEM 'file:///must-not-read'>]><xml><InfoType>&xxe;</InfoType></xml>";assertThrows(RuntimeException.class,()->WechatMessageParser.getInfoType(xml));}
    @Test void malformedOrAmbiguousEncryptedEnvelopeIsRejectedBeforeSignatureCodec()throws Exception {
        String key=Base64.getEncoder().withoutPadding().encodeToString(new byte[32]);var crypto=new WechatMessageCrypto("token",key,"app");
        for(String body:new String[]{"<xml/>","<xml><Encrypt/></xml>","<xml><Encrypt>a</Encrypt><Encrypt>b</Encrypt></xml>","<other><Encrypt>a</Encrypt></other>"})assertThrows(IllegalArgumentException.class,()->crypto.decryptMessage("0".repeat(40),"1","nonce",body));
    }
    @Test void malformedXmlDoesNotPrintPrivateEntityNamesToStderr()throws Exception {
        var original=System.err;var captured=new java.io.ByteArrayOutputStream();String marker="private_callback_material_marker";
        try(var output=new java.io.PrintStream(captured,true,StandardCharsets.UTF_8)){System.setErr(output);
            assertThrows(AesException.class,()->XMLParse.extract("<xml><Encrypt>&"+marker+";</Encrypt></xml>",new String[]{"Encrypt"}));
            var failure=assertThrows(RuntimeException.class,()->WechatMessageParser.getInfoType("<xml><InfoType>&"+marker+";</InfoType></xml>"));assertNull(failure.getCause());
        }finally{System.setErr(original);}
        assertFalse(captured.toString(StandardCharsets.UTF_8).contains(marker));
    }
}
