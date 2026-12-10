package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.agentarts.v1.model.CoreRunOutboundNetwork;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreRuntimeRequestBody;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * TEMPORARY SUPPLEMENT — update-path {@code network_config} and {@code agent_gateway_id}.
 *
 * <p>Upstream has not yet released these two fields on the generated
 * {@link UpdateCoreRuntimeRequestBody} (3.1.225 carries version, description, artifact_source,
 * environment_variables, invoke_config, observability, storage_config, tags and
 * execution_agency_name), although the create-path body already has both. The CLI's update branch
 * has always sent them, so without this supplement re-deploying an existing runtime would silently
 * detach its outbound network configuration and its gateway. Because this change must go to test
 * (转测) before upstream catches up, both fields are supplied here temporarily.</p>
 *
 * <p>This still goes through {@code ControlPlaneClient}: the class extends the generated model, so
 * {@code UpdateCoreRuntimeRequest.withBody(UpdateCoreRuntimeRequestBody)} accepts it as-is and
 * {@code AgentArtsClient.updateCoreRuntime} serializes it with the shared upstream HcClient. The
 * upstream mapper has no {@code USE_STATIC_TYPING}, so Jackson binds the runtime subclass and emits
 * the extra annotated fields (asserted by {@code SupplementSerializationTest}).</p>
 *
 * <p>DELETE THIS CLASS and use the generated {@link UpdateCoreRuntimeRequestBody} once upstream adds
 * {@code network_config} and {@code agent_gateway_id} to it.</p>
 *
 * <p>Field types deliberately match the create-path body ({@link CoreRunOutboundNetwork} and
 * {@link UUID}) so the same payload can feed both branches.</p>
 */
public class UpdateCoreRuntimeRequestBodyEx extends UpdateCoreRuntimeRequestBody {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "network_config")
    private CoreRunOutboundNetwork networkConfig;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "agent_gateway_id")
    private UUID agentGatewayId;

    public UpdateCoreRuntimeRequestBodyEx withNetworkConfig(CoreRunOutboundNetwork networkConfig) {
        this.networkConfig = networkConfig;
        return this;
    }

    public UpdateCoreRuntimeRequestBodyEx withNetworkConfig(Consumer<CoreRunOutboundNetwork> networkConfigSetter) {
        if (this.networkConfig == null) {
            this.networkConfig = new CoreRunOutboundNetwork();
            networkConfigSetter.accept(this.networkConfig);
        }
        return this;
    }

    /**
     * Get networkConfig
     * @return networkConfig
     */
    public CoreRunOutboundNetwork getNetworkConfig() {
        return networkConfig;
    }

    public void setNetworkConfig(CoreRunOutboundNetwork networkConfig) {
        this.networkConfig = networkConfig;
    }

    public UpdateCoreRuntimeRequestBodyEx withAgentGatewayId(UUID agentGatewayId) {
        this.agentGatewayId = agentGatewayId;
        return this;
    }

    /**
     * Get agentGatewayId
     * @return agentGatewayId
     */
    public UUID getAgentGatewayId() {
        return agentGatewayId;
    }

    public void setAgentGatewayId(UUID agentGatewayId) {
        this.agentGatewayId = agentGatewayId;
    }
}