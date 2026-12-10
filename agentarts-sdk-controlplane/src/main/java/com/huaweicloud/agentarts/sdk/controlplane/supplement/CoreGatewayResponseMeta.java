package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayRequest;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreGatewayRequestBody;
import com.huaweicloud.sdk.agentarts.v1.model.ShowCoreGatewayRequest;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreGatewayRequest;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreGatewayRequestBody;
import com.huaweicloud.sdk.core.TypeCasts;
import com.huaweicloud.sdk.core.http.FieldExistence;
import com.huaweicloud.sdk.core.http.HttpMethod;
import com.huaweicloud.sdk.core.http.HttpRequestDef;
import com.huaweicloud.sdk.core.http.LocationType;

import java.util.UUID;

/**
 * TEMPORARY SUPPLEMENT — request definitions binding gateway show/create/update to
 * {@link CoreGatewayResponseEx} (wire order + string-typed vpc ids).
 *
 * <p>Upstream gap: the generated {@code ShowCoreGatewayResponse}/{@code CreateCoreGatewayResponse}/
 * {@code UpdateCoreGatewayResponse} declare {@code endpoint_url} before {@code agent_gateway_id}
 * (the service sends the reverse) and type the vpc ids as UUID (the service sends empty strings),
 * so re-serializing them changes the gateway CLI's stdout. {@code AgentArtsMeta} pins the response
 * type, so a response subclass cannot be used; these definitions mirror the generated request
 * fields exactly and swap only the response type. Executed by
 * {@code ControlPlaneClient.invoke(request, meta)} on the shared HcClient — same credentials,
 * endpoint and connection pool, no second client. Field parity is asserted by
 * {@code SupplementSerializationTest}.</p>
 *
 * <p>The other gateway operations ({@code ListCoreGateways}, {@code DeleteCoreGateway},
 * {@code CreateCoreGatewayTarget}, {@code ShowCoreGatewayTarget}, {@code UpdateCoreGatewayTarget},
 * {@code DeleteCoreGatewayTarget}) round-trip losslessly through the generated client and are called
 * directly; only {@code ListCoreGatewayTargets} needs {@link ListCoreGatewayTargetsMeta}.</p>
 *
 * <p>DELETE THESE DEFINITIONS and call the generated gateway methods once upstream matches the wire
 * order and vpc id typing.</p>
 */
public final class CoreGatewayResponseMeta {

    private CoreGatewayResponseMeta() {
    }

    public static final HttpRequestDef<ShowCoreGatewayRequest, CoreGatewayResponseEx> showCoreGateway =
            genForShowCoreGateway();

    private static HttpRequestDef<ShowCoreGatewayRequest, CoreGatewayResponseEx> genForShowCoreGateway() {
        // Mirrors AgentArtsMeta.genForShowCoreGateway().
        HttpRequestDef.Builder<ShowCoreGatewayRequest, CoreGatewayResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.GET, ShowCoreGatewayRequest.class, CoreGatewayResponseEx.class)
                        .withName("ShowCoreGateway")
                        .withUri("/v1/core/gateways/{gateway_id}")
                        .withContentType("application/json");
        builder.<UUID>withRequestField("gateway_id",
                LocationType.Path,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UUID.class),
                f -> f.withMarshaller(ShowCoreGatewayRequest::getGatewayId, ShowCoreGatewayRequest::setGatewayId));
        return builder.build();
    }

    public static final HttpRequestDef<CreateCoreGatewayRequest, CoreGatewayResponseEx> createCoreGateway =
            genForCreateCoreGateway();

    private static HttpRequestDef<CreateCoreGatewayRequest, CoreGatewayResponseEx> genForCreateCoreGateway() {
        // Mirrors AgentArtsMeta.genForCreateCoreGateway().
        HttpRequestDef.Builder<CreateCoreGatewayRequest, CoreGatewayResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.POST, CreateCoreGatewayRequest.class, CoreGatewayResponseEx.class)
                        .withName("CreateCoreGateway")
                        .withUri("/v1/core/gateways")
                        .withContentType("application/json");
        builder.<CreateCoreGatewayRequestBody>withRequestField("body",
                LocationType.Body,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(CreateCoreGatewayRequestBody.class),
                f -> f.withMarshaller(CreateCoreGatewayRequest::getBody, CreateCoreGatewayRequest::setBody));
        return builder.build();
    }

    public static final HttpRequestDef<UpdateCoreGatewayRequest, CoreGatewayResponseEx> updateCoreGateway =
            genForUpdateCoreGateway();

    private static HttpRequestDef<UpdateCoreGatewayRequest, CoreGatewayResponseEx> genForUpdateCoreGateway() {
        // Mirrors AgentArtsMeta.genForUpdateCoreGateway().
        HttpRequestDef.Builder<UpdateCoreGatewayRequest, CoreGatewayResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.PUT, UpdateCoreGatewayRequest.class, CoreGatewayResponseEx.class)
                        .withName("UpdateCoreGateway")
                        .withUri("/v1/core/gateways/{gateway_id}")
                        .withContentType("application/json");
        builder.<UUID>withRequestField("gateway_id",
                LocationType.Path,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UUID.class),
                f -> f.withMarshaller(UpdateCoreGatewayRequest::getGatewayId, UpdateCoreGatewayRequest::setGatewayId));
        builder.<UpdateCoreGatewayRequestBody>withRequestField("body",
                LocationType.Body,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UpdateCoreGatewayRequestBody.class),
                f -> f.withMarshaller(UpdateCoreGatewayRequest::getBody, UpdateCoreGatewayRequest::setBody));
        return builder.build();
    }
}