package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayOutboundNetworkConfiguration;

/**
 * TEMPORARY SUPPLEMENT — gateway {@code outbound_network_configuration} carrying the string-typed
 * {@link CoreGatewayVpcConfigEx}.
 *
 * <p>Upstream gap: the generated {@code CoreGatewayOutboundNetworkConfiguration.vpc_config} is the
 * UUID-typed {@code CoreGatewayVpcConfig}, which drops the empty {@code vpc_id}/{@code subnet_id}
 * strings a public-mode gateway returns (see {@link CoreGatewayVpcConfigEx}). A subclass cannot
 * retype the parent field, so this standalone mirror reuses the generated {@code network_mode} enum
 * (verified lossless) and swaps only the vpc config type.</p>
 *
 * <p>DELETE THIS CLASS once upstream fixes the vpc id typing.</p>
 */
public class CoreGatewayOutboundNetworkConfigurationEx {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "network_mode")
    private CoreGatewayOutboundNetworkConfiguration.NetworkModeEnum networkMode;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "vpc_config")
    private CoreGatewayVpcConfigEx vpcConfig;

    public CoreGatewayOutboundNetworkConfiguration.NetworkModeEnum getNetworkMode() {
        return networkMode;
    }

    public void setNetworkMode(CoreGatewayOutboundNetworkConfiguration.NetworkModeEnum networkMode) {
        this.networkMode = networkMode;
    }

    public CoreGatewayVpcConfigEx getVpcConfig() {
        return vpcConfig;
    }

    public void setVpcConfig(CoreGatewayVpcConfigEx vpcConfig) {
        this.vpcConfig = vpcConfig;
    }
}