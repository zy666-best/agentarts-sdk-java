package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.huaweicloud.sdk.agentarts.v1.model.ListCoreGatewayTargetsRequest;
import com.huaweicloud.sdk.core.TypeCasts;
import com.huaweicloud.sdk.core.http.FieldExistence;
import com.huaweicloud.sdk.core.http.HttpMethod;
import com.huaweicloud.sdk.core.http.HttpRequestDef;
import com.huaweicloud.sdk.core.http.LocationType;

import java.util.UUID;

/**
 * TEMPORARY SUPPLEMENT — request definition binding {@code ListCoreGatewayTargets} to
 * {@link ListCoreGatewayTargetsResponseEx}.
 *
 * <p>Upstream gap: the generated response reorders {@code total}/{@code size} and its items drop
 * {@code description} (see {@link ListCoreGatewayTargetsResponseEx}). {@code AgentArtsMeta} pins the
 * response type, so this definition mirrors the generated request fields exactly and swaps only the
 * response type. Executed by {@code ControlPlaneClient.invoke(request, meta)} on the shared HcClient.
 * Field parity is asserted by {@code SupplementSerializationTest}.</p>
 *
 * <p>DELETE THIS DEFINITION and call the generated {@code listCoreGatewayTargetsInvoker} once
 * upstream matches the wire.</p>
 */
public final class ListCoreGatewayTargetsMeta {

    private ListCoreGatewayTargetsMeta() {
    }

    public static final HttpRequestDef<ListCoreGatewayTargetsRequest, ListCoreGatewayTargetsResponseEx> listCoreGatewayTargets =
            genForListCoreGatewayTargets();

    private static HttpRequestDef<ListCoreGatewayTargetsRequest, ListCoreGatewayTargetsResponseEx> genForListCoreGatewayTargets() {
        // Mirrors AgentArtsMeta.genForListCoreGatewayTargets().
        HttpRequestDef.Builder<ListCoreGatewayTargetsRequest, ListCoreGatewayTargetsResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.GET, ListCoreGatewayTargetsRequest.class,
                                ListCoreGatewayTargetsResponseEx.class)
                        .withName("ListCoreGatewayTargets")
                        .withUri("/v1/core/gateways/{gateway_id}/targets")
                        .withContentType("application/json");
        builder.<UUID>withRequestField("gateway_id",
                LocationType.Path,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UUID.class),
                f -> f.withMarshaller(ListCoreGatewayTargetsRequest::getGatewayId,
                        ListCoreGatewayTargetsRequest::setGatewayId));
        builder.<Integer>withRequestField("limit",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(Integer.class),
                f -> f.withMarshaller(ListCoreGatewayTargetsRequest::getLimit, ListCoreGatewayTargetsRequest::setLimit));
        builder.<Integer>withRequestField("offset",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(Integer.class),
                f -> f.withMarshaller(ListCoreGatewayTargetsRequest::getOffset, ListCoreGatewayTargetsRequest::setOffset));
        return builder.build();
    }
}