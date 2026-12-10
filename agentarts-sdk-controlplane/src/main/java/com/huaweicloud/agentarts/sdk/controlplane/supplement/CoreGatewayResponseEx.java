package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayLogDeliveryConfiguration;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayProtocolConfiguration;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayTag;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayWorkloadIdentity;
import com.huaweicloud.sdk.core.SdkResponse;

import java.util.List;
import java.util.UUID;

/**
 * TEMPORARY SUPPLEMENT — gateway show/create/update response in the service's wire order.
 *
 * <p>Upstream gaps (verified against the live service for {@code ShowCoreGateway},
 * {@code CreateCoreGateway} and {@code UpdateCoreGateway}, which all return this same shape):</p>
 * <ol>
 *   <li>The generated responses declare {@code endpoint_url} before {@code agent_gateway_id}; the
 *       service sends {@code agent_gateway_id} first. The gateway CLI echoes the body, so the
 *       generated declaration order changes stdout.</li>
 *   <li>{@code outbound_network_configuration.vpc_config.vpc_id}/{@code subnet_id} arrive as empty
 *       strings; the generated UUID typing binds them to null and drops them (see
 *       {@link CoreGatewayVpcConfigEx}).</li>
 * </ol>
 *
 * <p>This mirror declares the fields in the observed wire order and keeps scalars wire-faithful
 * (string status/protocol/authorizer and timestamps). Nested objects the generated models already
 * round-trip losslessly ({@code protocol_configuration}, {@code log_delivery_configuration},
 * {@code workload_identity}, {@code tags}) reuse the generated types unchanged. Bound by
 * {@link CoreGatewayResponseMeta} and invoked through {@code ControlPlaneClient.invoke(request, meta)}
 * on the shared HcClient.</p>
 *
 * <p>DELETE THIS CLASS (and {@link CoreGatewayResponseMeta},
 * {@link CoreGatewayOutboundNetworkConfigurationEx}, {@link CoreGatewayVpcConfigEx}) and call the
 * generated gateway methods once upstream matches the wire order and vpc id typing.</p>
 */
@JsonPropertyOrder({"gateway_id", "name", "description", "status", "protocol_type", "protocol_configuration",
        "authorizer_type", "agency_name", "agent_gateway_id", "endpoint_url", "endpoint_urls",
        "log_delivery_configuration", "workload_identity", "outbound_network_configuration", "tags",
        "created_at", "updated_at"})
public class CoreGatewayResponseEx extends SdkResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "gateway_id")
    private UUID gatewayId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "name")
    private String name;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "description")
    private String description;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "status")
    private String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "protocol_type")
    private String protocolType;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "protocol_configuration")
    private CoreGatewayProtocolConfiguration protocolConfiguration;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "authorizer_type")
    private String authorizerType;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "agency_name")
    private String agencyName;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "agent_gateway_id")
    private UUID agentGatewayId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "endpoint_url")
    private String endpointUrl;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "endpoint_urls")
    private List<String> endpointUrls;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "log_delivery_configuration")
    private CoreGatewayLogDeliveryConfiguration logDeliveryConfiguration;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "workload_identity")
    private CoreGatewayWorkloadIdentity workloadIdentity;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "outbound_network_configuration")
    private CoreGatewayOutboundNetworkConfigurationEx outboundNetworkConfiguration;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "tags")
    private List<CoreGatewayTag> tags;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "created_at")
    private String createdAt;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "updated_at")
    private String updatedAt;

    public UUID getGatewayId() {
        return gatewayId;
    }

    public void setGatewayId(UUID gatewayId) {
        this.gatewayId = gatewayId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getProtocolType() {
        return protocolType;
    }

    public void setProtocolType(String protocolType) {
        this.protocolType = protocolType;
    }

    public CoreGatewayProtocolConfiguration getProtocolConfiguration() {
        return protocolConfiguration;
    }

    public void setProtocolConfiguration(CoreGatewayProtocolConfiguration protocolConfiguration) {
        this.protocolConfiguration = protocolConfiguration;
    }

    public String getAuthorizerType() {
        return authorizerType;
    }

    public void setAuthorizerType(String authorizerType) {
        this.authorizerType = authorizerType;
    }

    public String getAgencyName() {
        return agencyName;
    }

    public void setAgencyName(String agencyName) {
        this.agencyName = agencyName;
    }

    public UUID getAgentGatewayId() {
        return agentGatewayId;
    }

    public void setAgentGatewayId(UUID agentGatewayId) {
        this.agentGatewayId = agentGatewayId;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public void setEndpointUrl(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    public List<String> getEndpointUrls() {
        return endpointUrls;
    }

    public void setEndpointUrls(List<String> endpointUrls) {
        this.endpointUrls = endpointUrls;
    }

    public CoreGatewayLogDeliveryConfiguration getLogDeliveryConfiguration() {
        return logDeliveryConfiguration;
    }

    public void setLogDeliveryConfiguration(CoreGatewayLogDeliveryConfiguration logDeliveryConfiguration) {
        this.logDeliveryConfiguration = logDeliveryConfiguration;
    }

    public CoreGatewayWorkloadIdentity getWorkloadIdentity() {
        return workloadIdentity;
    }

    public void setWorkloadIdentity(CoreGatewayWorkloadIdentity workloadIdentity) {
        this.workloadIdentity = workloadIdentity;
    }

    public CoreGatewayOutboundNetworkConfigurationEx getOutboundNetworkConfiguration() {
        return outboundNetworkConfiguration;
    }

    public void setOutboundNetworkConfiguration(CoreGatewayOutboundNetworkConfigurationEx outboundNetworkConfiguration) {
        this.outboundNetworkConfiguration = outboundNetworkConfiguration;
    }

    public List<CoreGatewayTag> getTags() {
        return tags;
    }

    public void setTags(List<CoreGatewayTag> tags) {
        this.tags = tags;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}