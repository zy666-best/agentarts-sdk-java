package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.huaweicloud.sdk.agentarts.v1.model.CoreGatewayTargetSummary;

/**
 * TEMPORARY SUPPLEMENT — gateway target list item carrying {@code description} in wire order.
 *
 * <p>Upstream gap (verified against the live service): {@code ListCoreGatewayTargets} items include
 * {@code description} (after {@code name}), but the generated {@code CoreGatewayTargetSummary} does
 * not declare it, so the generated binding drops it from the CLI's stdout. This subclass adds the
 * missing field and pins the observed wire key order; every other field is inherited unchanged.</p>
 *
 * <p>DELETE THIS CLASS once upstream declares {@code description} on {@code CoreGatewayTargetSummary}.</p>
 */
@JsonPropertyOrder({"target_id", "gateway_id", "name", "description", "status", "inactive_reason",
        "target_type", "created_at", "updated_at"})
public class CoreGatewayTargetSummaryEx extends CoreGatewayTargetSummary {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "description")
    private String description;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}