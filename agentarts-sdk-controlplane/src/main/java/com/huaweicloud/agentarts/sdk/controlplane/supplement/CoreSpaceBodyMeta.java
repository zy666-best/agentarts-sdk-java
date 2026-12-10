package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreSpaceRequest;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreSpaceRequestBody;
import com.huaweicloud.sdk.agentarts.v1.model.ShowCoreSpaceRequest;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreSpaceRequest;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreSpaceRequestBody;
import com.huaweicloud.sdk.core.TypeCasts;
import com.huaweicloud.sdk.core.http.FieldExistence;
import com.huaweicloud.sdk.core.http.HttpMethod;
import com.huaweicloud.sdk.core.http.HttpRequestDef;
import com.huaweicloud.sdk.core.http.LocationType;

import java.util.UUID;

/**
 * TEMPORARY SUPPLEMENT — request definitions for space show/create/update that declare the
 * {@code body} response field upstream omits.
 *
 * <p>Upstream gap (verified against the live service): {@code ShowCoreSpace}, {@code CreateCoreSpace}
 * and {@code UpdateCoreSpace} return the space payload <em>flat</em>, but the generated responses
 * only declare a {@code body} property and {@code AgentArtsMeta} declares no {@code body} response
 * field. {@code HcClient.processTextBasedType} therefore binds the flat wire into the response class
 * by key name, finds no match, and {@code getBody()} is null — the whole payload is lost. Declaring
 * {@code withResponseField("body", LocationType.Body, ...)} switches {@code HcClient} onto its
 * whole-body path ({@code responseToObject}), binding the flat payload into {@link CoreSpaceEx} and
 * writing it to {@link CoreSpaceResponseEx#setBody}. This is the same mechanism the generated
 * {@code AgentArtsMeta} uses for {@code ListOpsDatasetSchemas} et al.</p>
 *
 * <p>The request fields mirror the generated definitions exactly (asserted by
 * {@code SupplementSerializationTest}); only the response binding is supplemented. Executed by
 * {@code ControlPlaneClient.invoke(request, meta)} on the shared HcClient — same credentials,
 * endpoint and connection pool, no second client.</p>
 *
 * <p>DELETE THESE DEFINITIONS and call the generated space methods once upstream declares the
 * {@code body} response field.</p>
 */
public final class CoreSpaceBodyMeta {

    private CoreSpaceBodyMeta() {
    }

    public static final HttpRequestDef<ShowCoreSpaceRequest, CoreSpaceResponseEx> showCoreSpace =
            genForShowCoreSpace();

    private static HttpRequestDef<ShowCoreSpaceRequest, CoreSpaceResponseEx> genForShowCoreSpace() {
        // Mirrors AgentArtsMeta.genForShowCoreSpace(), plus the missing body response field.
        HttpRequestDef.Builder<ShowCoreSpaceRequest, CoreSpaceResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.GET, ShowCoreSpaceRequest.class, CoreSpaceResponseEx.class)
                        .withName("ShowCoreSpace")
                        .withUri("/v1/core/spaces/{space_id}")
                        .withContentType("application/json");
        builder.<UUID>withRequestField("space_id",
                LocationType.Path,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UUID.class),
                f -> f.withMarshaller(ShowCoreSpaceRequest::getSpaceId, ShowCoreSpaceRequest::setSpaceId));
        builder.<CoreSpaceEx>withResponseField("body",
                LocationType.Body,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(CoreSpaceEx.class),
                f -> f.withMarshaller(CoreSpaceResponseEx::getBody, CoreSpaceResponseEx::setBody));
        return builder.build();
    }

    public static final HttpRequestDef<CreateCoreSpaceRequest, CoreSpaceResponseEx> createCoreSpace =
            genForCreateCoreSpace();

    private static HttpRequestDef<CreateCoreSpaceRequest, CoreSpaceResponseEx> genForCreateCoreSpace() {
        // Mirrors AgentArtsMeta.genForCreateCoreSpace(), plus the missing body response field.
        HttpRequestDef.Builder<CreateCoreSpaceRequest, CoreSpaceResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.POST, CreateCoreSpaceRequest.class, CoreSpaceResponseEx.class)
                        .withName("CreateCoreSpace")
                        .withUri("/v1/core/spaces")
                        .withContentType("application/json");
        builder.<CreateCoreSpaceRequestBody>withRequestField("body",
                LocationType.Body,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(CreateCoreSpaceRequestBody.class),
                f -> f.withMarshaller(CreateCoreSpaceRequest::getBody, CreateCoreSpaceRequest::setBody));
        builder.<CoreSpaceEx>withResponseField("body",
                LocationType.Body,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(CoreSpaceEx.class),
                f -> f.withMarshaller(CoreSpaceResponseEx::getBody, CoreSpaceResponseEx::setBody));
        return builder.build();
    }

    public static final HttpRequestDef<UpdateCoreSpaceRequest, CoreSpaceResponseEx> updateCoreSpace =
            genForUpdateCoreSpace();

    private static HttpRequestDef<UpdateCoreSpaceRequest, CoreSpaceResponseEx> genForUpdateCoreSpace() {
        // Mirrors AgentArtsMeta.genForUpdateCoreSpace(), plus the missing body response field.
        HttpRequestDef.Builder<UpdateCoreSpaceRequest, CoreSpaceResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.PUT, UpdateCoreSpaceRequest.class, CoreSpaceResponseEx.class)
                        .withName("UpdateCoreSpace")
                        .withUri("/v1/core/spaces/{space_id}")
                        .withContentType("application/json");
        builder.<UUID>withRequestField("space_id",
                LocationType.Path,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UUID.class),
                f -> f.withMarshaller(UpdateCoreSpaceRequest::getSpaceId, UpdateCoreSpaceRequest::setSpaceId));
        builder.<UpdateCoreSpaceRequestBody>withRequestField("body",
                LocationType.Body,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(UpdateCoreSpaceRequestBody.class),
                f -> f.withMarshaller(UpdateCoreSpaceRequest::getBody, UpdateCoreSpaceRequest::setBody));
        builder.<CoreSpaceEx>withResponseField("body",
                LocationType.Body,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(CoreSpaceEx.class),
                f -> f.withMarshaller(CoreSpaceResponseEx::getBody, CoreSpaceResponseEx::setBody));
        return builder.build();
    }
}