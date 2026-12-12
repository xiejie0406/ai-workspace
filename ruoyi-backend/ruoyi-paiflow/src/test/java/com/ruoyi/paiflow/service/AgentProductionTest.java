package com.ruoyi.paiflow.service;
import org.junit.jupiter.api.Test;
public class AgentProductionTest extends AgentProductionTestFixture {
 @Test void actualOriginalAgentUsesCurrentModelPrivateReplayAndOnlyOneRegisteredModelCall()throws Exception{executeAgent("COMPLETED");}
}
