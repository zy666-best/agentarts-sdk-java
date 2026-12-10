package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.core.SdkResponse;

import java.util.List;

/**
 * TEMPORARY SUPPLEMENT — {@code ListCoreRuntimes} response carrying the U6-fixed item type.
 *
 * <p>Upstream has not fixed this yet: the generated {@code ListCoreRuntimesResponse} items are
 * {@code CoreRunAgentRuntimeBasic}, whose {@code workload_identity_urn} is typed {@code UUID}
 * while the service returns a URN string, so every generated {@code listCoreRuntimes} call fails
 * whenever any runtime exists (see {@link CoreRunAgentRuntimeBasicEx}). Because this change must
 * go to test (转测) before upstream catches up, the response is supplied here temporarily with the
 * same {@code total}/{@code items} shape but items of {@link CoreRunAgentRuntimeBasicEx}.</p>
 *
 * <p>This still goes through {@code ControlPlaneClient}: a response subclass would never be
 * instantiated because {@code AgentArtsMeta} pins the response type, so this model is bound to
 * {@link ListCoreRuntimesMeta#listCoreRuntimes} and invoked with
 * {@code ControlPlaneClient.getHcClient().syncInvokeHttp(request, reqDef)} — the same HcClient and
 * connection pool the generated client uses, no second client.</p>
 *
 * <p>DELETE THIS CLASS (and {@link CoreRunAgentRuntimeBasicEx} / {@link ListCoreRuntimesMeta}) and
 * call the generated {@code AgentArtsClient.listCoreRuntimes} once upstream types
 * {@code workload_identity_urn} as a string.</p>
 */
public class ListCoreRuntimesResponseEx extends SdkResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "total")
    private Integer total;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "items")
    private List<CoreRunAgentRuntimeBasicEx> items;

    public ListCoreRuntimesResponseEx withTotal(Integer total) {
        this.total = total;
        return this;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public ListCoreRuntimesResponseEx withItems(List<CoreRunAgentRuntimeBasicEx> items) {
        this.items = items;
        return this;
    }

    public List<CoreRunAgentRuntimeBasicEx> getItems() {
        return items;
    }

    public void setItems(List<CoreRunAgentRuntimeBasicEx> items) {
        this.items = items;
    }
}