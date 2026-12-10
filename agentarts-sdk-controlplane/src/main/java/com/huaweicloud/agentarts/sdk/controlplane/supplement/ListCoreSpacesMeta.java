package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.huaweicloud.sdk.agentarts.v1.model.ListCoreSpacesRequest;
import com.huaweicloud.sdk.core.TypeCasts;
import com.huaweicloud.sdk.core.http.FieldExistence;
import com.huaweicloud.sdk.core.http.HttpMethod;
import com.huaweicloud.sdk.core.http.HttpRequestDef;
import com.huaweicloud.sdk.core.http.LocationType;

/**
 * TEMPORARY SUPPLEMENT — request definition binding {@code ListCoreSpaces} to
 * {@link ListCoreSpacesResponseEx}.
 *
 * <p>Upstream gap: the generated {@code CoreSpaceSummary} items drop {@code message_ttl_hours},
 * which the CLI renders (see {@link ListCoreSpacesResponseEx}). {@code AgentArtsMeta} pins the
 * response type, so this definition mirrors the generated request fields exactly and swaps only the
 * response type. Executed by {@code ControlPlaneClient.invoke(request, meta)} on the shared HcClient.
 * Field parity is asserted by {@code SupplementSerializationTest}.</p>
 *
 * <p>DELETE THIS DEFINITION and call the generated {@code listCoreSpacesInvoker} once upstream
 * declares {@code message_ttl_hours} on the summary.</p>
 */
public final class ListCoreSpacesMeta {

    private ListCoreSpacesMeta() {
    }

    public static final HttpRequestDef<ListCoreSpacesRequest, ListCoreSpacesResponseEx> listCoreSpaces =
            genForListCoreSpaces();

    private static HttpRequestDef<ListCoreSpacesRequest, ListCoreSpacesResponseEx> genForListCoreSpaces() {
        // Mirrors AgentArtsMeta.genForListCoreSpaces().
        HttpRequestDef.Builder<ListCoreSpacesRequest, ListCoreSpacesResponseEx> builder =
                HttpRequestDef.builder(HttpMethod.GET, ListCoreSpacesRequest.class, ListCoreSpacesResponseEx.class)
                        .withName("ListCoreSpaces")
                        .withUri("/v1/core/spaces")
                        .withContentType("application/json");
        builder.<Integer>withRequestField("limit",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(Integer.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getLimit, ListCoreSpacesRequest::setLimit));
        builder.<Integer>withRequestField("offset",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(Integer.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getOffset, ListCoreSpacesRequest::setOffset));
        builder.<String>withRequestField("tag_key_exists",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(String.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getTagKeyExists, ListCoreSpacesRequest::setTagKeyExists));
        builder.<String>withRequestField("tag_key_matches",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(String.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getTagKeyMatches, ListCoreSpacesRequest::setTagKeyMatches));
        builder.<String>withRequestField("tag_value_matches",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(String.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getTagValueMatches,
                        ListCoreSpacesRequest::setTagValueMatches));
        builder.<ListCoreSpacesRequest.TagMatchPolicyEnum>withRequestField("tag_match_policy",
                LocationType.Query,
                FieldExistence.NULL_IGNORE,
                TypeCasts.uncheckedConversion(ListCoreSpacesRequest.TagMatchPolicyEnum.class),
                f -> f.withMarshaller(ListCoreSpacesRequest::getTagMatchPolicy,
                        ListCoreSpacesRequest::setTagMatchPolicy));
        return builder.build();
    }
}