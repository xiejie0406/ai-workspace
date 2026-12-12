package com.ruoyi.paiflow.service;
import java.time.Instant;
/** 原MessageCodeService只有商业版接口。实际供应商由运维装配；不存在时不得跳过验证码。 */
public interface SpaceVerificationPort {
 record Sent(String providerChallengeId,Instant expiresAt,String proofId){@Override public String toString(){return "SpaceVerificationSent[redacted]";}}
 record Verified(boolean verified,String proofId){}
 void requireAvailable();
 Sent send(String operationId,long platformUserId,String platformMobile,String purpose);
 Verified verify(String operationId,String providerChallengeId,long platformUserId,String platformMobile,String code,String purpose);
}
