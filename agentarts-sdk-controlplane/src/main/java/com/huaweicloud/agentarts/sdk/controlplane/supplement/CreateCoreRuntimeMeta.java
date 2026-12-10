package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreRuntimeRequest;
import com.huaweicloud.sdk.agentarts.v1.model.CreateCoreRuntimeRequestBody;
import com.huaweicloud.sdk.core.TypeCasts;
import com.huaweicloud.sdk.core.http.FieldExistence;
import com.huaweicloud.sdk.core.http.HttpMethod;
import com.huaweicloud.sdk.core.http.HttpRequestDef;
import com.huaweicloud.sdk.core.http.LocationType;

/**
 * TEMPORARY SUPPLEMENT — request definition binding {@code CreateCoreRuntime} to
 * {@link CreateCoreRuntimeResponseEx} (U6).
 *
 * <p>Upstream has not fixed this yet: {@code CreateCoreRuntimeResponse.workload_identity_urn} is
 * typed {@code UUID} while the service returns a URN string, and the generated
 * {@code AgentArtsMeta.genForCreateCoreRuntime()} pins the response type to
 * {@code CreateCoreRuntimeResponse}. A response subclass therefore cannot be used: the only way to
 * read the created runtime is a custom {@code HttpRequestDef}. Because this change must go to test
 * (转测) before upstream catches up, that definition is supplied here temporarily.</p>
 *
 * <p>This still goes through {@code ControlPlaneClient}: the definition mirrors
 * {@code AgentArtsMeta.genForCreateCoreRuntime()} exactly (same POST {@code /v1/core/runtimes}, same
 * name and content type, same single {@code body} field at {@code LocationType.Body} with
 * {@code FieldExistence.NON_NULL_NON_EMPTY}) and reuses the generated {@link CreateCoreRuntimeRequest}
 * and {@link CreateCoreRuntimeRequestBody}, so the request-side supplements
 * ({@link CoreRunInvokeConfigEx}, {@link CoreRunIdentityCreateReqBodyEx},
 * {@link CoreRunOutboundNetworkEx}) keep working unchanged. It is executed by
 * {@code ControlPlaneClient.getHcClient().syncInvokeHttp(request, createCoreRuntime)}, i.e. the same
 * HcClient, credentials, endpoint and connection pool as the generated client. Field parity with the
 * generated definition is asserted by {@code SupplementSerializationTest}.</p>
 *
 * <p>DELETE THIS CLASS and call the generated {@code AgentArtsClient.createCoreRuntime} once upstream
 * types {@code workload_identity_urn} as a string.</p>
 */
public final class CreateCoreRuntimeMeta {

    private CreateCoreRuntimeMeta() {
    }

    public static final HttpRequestDef<CreateCoreRuntimeRequest, CreateCoreRuntimeResponseEx> createCoreRuntime =
            genForCreateCoreRuntime();

    private static HttpRequestDef<CreateCoreRuntimeRequest, CreateCoreRuntimeResponseEx> genForCreateCoreRuntime() {
        // basic — mirrors AgentArtsMeta.genForCreateCoreRuntime()
        HttpRequestDef.Builder<CreateCoreRuntimeRequest, CreateCoreRuntimeResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.POST, CreateCoreRuntimeRequest.class,
                                CreateCoreRuntimeResponseEx.class)
                        .withName("CreateCoreRuntime")
                        .withUri("/v1/core/runtimes")
                        .withContentType("application/json");

        // requests — the single body field of the generated definition
        builder.<CreateCoreRuntimeRequestBody>withRequestField("body",
                LocationType.Body,
                FieldExistence.NON_NULL_NON_EMPTY,
                TypeCasts.uncheckedConversion(CreateCoreRuntimeRequestBody.class),
                f -> f.withMarshaller(CreateCoreRuntimeRequest::getBody, CreateCoreRuntimeRequest::setBody));

        // response

        return builder.build();
    }
}
