package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.huaweicloud.sdk.core.SdkResponse;

import java.util.List;

/**
 * TEMPORARY SUPPLEMENT — {@code ListCoreGatewayTargets} response in the service's wire order with
 * {@link CoreGatewayTargetSummaryEx} items.
 *
 * <p>Upstream gaps (verified against the live service): the service sends {@code targets},
 * {@code total}, {@code size} in that order and each item carries {@code description}; the generated
 * {@code ListCoreGatewayTargetsResponse} declares {@code size} before {@code total} and its
 * {@code CoreGatewayTargetSummary} items drop {@code description}. Both change the gateway CLI's
 * stdout. Bound by {@link ListCoreGatewayTargetsMeta}.</p>
 *
 * <p>DELETE THIS CLASS (and {@link CoreGatewayTargetSummaryEx} / {@link ListCoreGatewayTargetsMeta})
 * and call the generated {@code listCoreGatewayTargets} once upstream matches the wire.</p>
 */
@JsonPropertyOrder({"targets", "total", "size"})
public class ListCoreGatewayTargetsResponseEx extends SdkResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "targets")
    private List<CoreGatewayTargetSummaryEx> targets;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "total")
    private Integer total;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "size")
    private Integer size;

    public List<CoreGatewayTargetSummaryEx> getTargets() {
        return targets;
    }

    public void setTargets(List<CoreGatewayTargetSummaryEx> targets) {
        this.targets = targets;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }
}