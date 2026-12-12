package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.system.secret.ManagedSecretService;
import java.util.*;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ManagedMcpAgentPortTest {
 @Test void actualNonzeroPacketRetainsKnownClosedAndOriginalFailure()throws Exception{try(var server=new MockWebServer()){server.enqueue(new MockResponse().setBody("{\"code\":7,\"message\":\"original rejection\",\"data\":null}"));var client=new ManagedMcpClient(new ModelPrivateTransport(),mock(ManagedSecretService.class));var result=client.invokeAgent(profile(server),JSONObject.of("tool_name","lookup"),2,()->true);assertEquals("FAILED",result.state());assertTrue(result.knownClosed());assertTrue(result.sendAttempted());assertEquals(7,result.originalPacket().getIntValue("code"));assertEquals("/gateway/api/v1/mcp/call_tool",server.takeRequest().getPath());}}
 @Test void closedGateDoesNotSendAndDisconnectDoesNotClaimPhysicalClosure()throws Exception{try(var server=new MockWebServer()){var client=new ManagedMcpClient(new ModelPrivateTransport(),mock(ManagedSecretService.class));var stopped=client.invokeAgent(profile(server),new JSONObject(),2,()->false);assertFalse(stopped.sendAttempted());assertFalse(stopped.knownClosed());assertEquals(0,server.getRequestCount());server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST));var unknown=client.invokeAgent(profile(server),new JSONObject(),2,()->true);assertEquals("EFFECT_UNKNOWN",unknown.state());assertFalse(unknown.knownClosed());assertTrue(unknown.sendAttempted());}}
 @Test void managedCredentialPreflightRejectionIsKnownNotSentAndLegacyInvokeStillThrows()throws Exception{try(var server=new MockWebServer()){var secrets=mock(ManagedSecretService.class);when(secrets.resolve(anyString(),anyString())).thenThrow(new com.ruoyi.common.exception.ServiceException("disabled",503));var client=new ManagedMcpClient(new ModelPrivateTransport(),secrets);var p=profile(server);p.setSecretAlias("ai.mcp");var result=client.invokeAgent(p,new JSONObject(),2,()->true);assertFalse(result.sendAttempted());assertFalse(result.knownClosed());assertEquals(0,server.getRequestCount());p.setInvocationAllowed(false);assertThrows(RuntimeException.class,()->client.invoke(p,new JSONObject()));}}
 private static McpRuntimeProperties.Profile profile(MockWebServer server){var p=new McpRuntimeProperties.Profile();p.setInvocationAllowed(true);p.setGatewayUrl(server.url("/gateway").toString());p.setAllowedAddresses(List.of("127.0.0.1","0:0:0:0:0:0:0:1"));return p;}
}
