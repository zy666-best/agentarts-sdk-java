package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.core.SdkResponse;

import java.util.List;

/**
 * TEMPORARY SUPPLEMENT — {@code ListCoreSpaces} response with {@link CoreSpaceEx} items.
 *
 * <p>Upstream gap (verified against the live service): the list items carry
 * {@code message_ttl_hours} (alongside {@code message_ttl_days}), but the generated
 * {@code CoreSpaceSummary} declares only {@code message_ttl_days}. The CLI renders
 * {@code message_ttl_hours} from each item, so the generated binding silently replaces the real TTL
 * with the DTO default (168). This response keeps the flat {@code spaces}/{@code size}/{@code total}
 * shape and binds items to {@link CoreSpaceEx}, which carries {@code message_ttl_hours} and every
 * other field the CLI renders. Bound by {@link ListCoreSpacesMeta}.</p>
 *
 * <p>DELETE THIS CLASS (and {@link ListCoreSpacesMeta}) and call the generated
 * {@code listCoreSpacesInvoker} once upstream declares {@code message_ttl_hours} on the summary.</p>
 */
public class ListCoreSpacesResponseEx extends SdkResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "spaces")
    private List<CoreSpaceEx> spaces;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "size")
    private Integer size;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "total")
    private Integer total;

    public List<CoreSpaceEx> getSpaces() {
        return spaces;
    }

    public void setSpaces(List<CoreSpaceEx> spaces) {
        this.spaces = spaces;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }
}