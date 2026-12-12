package com.ruoyi.paiagent.service;

import com.ruoyi.system.secret.ManagedSecretService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 内部托管用途校验；调用方先核对模型或 MCP 自身权限，不在这里扩授业务能力。 */
@Service("paiagentSecretResolver")
@ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class PaiAgentSecretResolver {
    private final ManagedSecretService managedSecrets;

    public PaiAgentSecretResolver(ManagedSecretService managedSecrets) {
        this.managedSecrets = managedSecrets;
    }

    public String resolve(String alias) {
        if (alias == null || !alias.startsWith("ai.paiagent."))
            throw new IllegalArgumentException("请选择 PaiAgent 托管密钥用途");
        var resolved = managedSecrets.resolve("AI", alias);
        if (!"paiagent".equals(resolved.metadata().projectCode()))
            throw new IllegalArgumentException("密钥用途不属于 PaiAgent");
        return resolved.value();
    }
}
