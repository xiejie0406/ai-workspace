package com.ruoyi.paiflow.service;
/** 原外部OAuth源码未提供。扩展只构造本地授权挑战URL，不外呼、不换令牌、不安装或写Provider。
 * 真正Provider协议/回调实现须另按已有授权台账接入，不能把本端口prepare当作安装完成。
 */
public interface PluginAuthorizationPort {
 String id();Challenge prepare(Binding binding);
 record Binding(String intentId,long actor,long space,long tool,long revision,String version,String configurationHash,String nonce,String returnPath,String authorizationEndpoint,String secretAlias,int secretVersion,long expiresAt){@Override public String toString(){return "插件授权意向[私有]";}}
 record Challenge(String authorizationUrl){@Override public String toString(){return "插件待授权挑战[私有]";}}
}
