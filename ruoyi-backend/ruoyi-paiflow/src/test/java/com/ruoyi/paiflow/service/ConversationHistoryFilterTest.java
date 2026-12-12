package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConversationHistoryFilterTest {
    @Test void workflowQuestionAndFollowingReplyAreExcludedWithoutRewritingOtherContent(){
        var source=JSONArray.of(message("user","before"),message("assistant","{\"type\":\"option\",\"content\":\"choose\"}"),message("user","answer"),message("assistant","after"));
        String original=source.toJSONString();var filtered=ConversationHistoryFilter.filter(source);
        assertEquals(2,filtered.size());assertEquals("before",filtered.getJSONObject(0).get("content"));assertEquals("after",filtered.getJSONObject(1).get("content"));assertEquals(original,source.toJSONString());
    }
    @Test void firstTextPartKeepsOriginalRoleAndContentType(){
        var source=JSONArray.of(JSONObject.of("role","user","content_type","image","unused","not-copied","content",JSONArray.of(JSONObject.of("type","image","url","image-one"),JSONObject.of("type","text","text","first"),JSONObject.of("type","text","text","second"))));
        var result=ConversationHistoryFilter.filter(source).getJSONObject(0);assertEquals("first",result.get("content"));assertEquals("user",result.get("role"));assertEquals("image",result.get("content_type"));assertFalse(result.containsKey("unused"));
    }
    @Test void originalListBranchDoesNotResetPendingSkipOfNextScalar(){
        var source=JSONArray.of(message("assistant","{\"type\":\"direct\"}"),message("user",JSONArray.of(JSONObject.of("type","text","text","list-text"))),message("assistant","skip-this-scalar"),message("user","keep-this"));
        var result=ConversationHistoryFilter.filter(source);assertEquals(2,result.size());assertEquals("list-text",result.getJSONObject(0).get("content"));assertEquals("keep-this",result.getJSONObject(1).get("content"));
    }
    @Test void unrelatedOrInvalidJsonRemainsExactTextAndNonTextListsAreNotInventedAsText(){
        String text="{\"type\":\"unknown\",\"message\":\"literal\"}";var result=ConversationHistoryFilter.filter(JSONArray.of(message("user",text),message("assistant","{broken"),message("user",JSONArray.of(JSONObject.of("type","image","url","image-one")))));
        assertEquals(2,result.size());assertEquals(text,result.getJSONObject(0).get("content"));assertEquals("{broken",result.getJSONObject(1).get("content"));
    }
    private static JSONObject message(String role,Object content){return JSONObject.of("role",role,"content",content,"content_type","text");}
}
