package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * TEMPORARY SUPPLEMENT — {@code vpc_config} with string-typed ids for the gateway CLI responses.
 *
 * <p>Upstream gap (verified against the live service): the generated {@code CoreGatewayVpcConfig}
 * types {@code vpc_id}/{@code subnet_id} as {@code UUID}, but a public-mode gateway returns
 * {@code "vpc_config":{"vpc_id":"","subnet_id":""}}. The empty strings bind to {@code null} and the
 * generated {@code NON_NULL} serialization then emits {@code "vpc_config":{}}, changing the CLI's
 * stdout. This mirror keeps the wire text verbatim (same fix as the runtime
 * {@code workload_identity_urn} UUID-to-string gap).</p>
 *
 * <p>DELETE THIS CLASS once upstream types these ids as strings (or stops sending empty strings).</p>
 */
public class CoreGatewayVpcConfigEx {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "vpc_id")
    private String vpcId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "subnet_id")
    private String subnetId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "security_group_ids")
    private List<String> securityGroupIds;

    public String getVpcId() {
        return vpcId;
    }

    public void setVpcId(String vpcId) {
        this.vpcId = vpcId;
    }

    public String getSubnetId() {
        return subnetId;
    }

    public void setSubnetId(String subnetId) {
        this.subnetId = subnetId;
    }

    public List<String> getSecurityGroupIds() {
        return securityGroupIds;
    }

    public void setSecurityGroupIds(List<String> securityGroupIds) {
        this.securityGroupIds = securityGroupIds;
    }
}