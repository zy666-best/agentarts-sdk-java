package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.core.SdkResponse;

/**
 * TEMPORARY SUPPLEMENT — {@code ShowCoreRuntime} response field
 * {@code version_detail.invoke_config.access_endpoint}.
 *
 * <p>Upstream has not yet released {@code access_endpoint} on the generated
 * {@code CoreRunInvokeConfigResp} (3.1.225 carries port, protocol, file_transfer_config and
 * url_match_type only). The CLI needs that value to discover the data-plane endpoint of a deployed
 * runtime. Because this change must go to test (转测) before upstream catches up, the field is
 * supplied here temporarily.</p>
 *
 * <p>Only the path the CLI actually reads is declared — the whole generated response model is
 * deliberately <em>not</em> re-declared. Every other property is ignored by the upstream mapper
 * ({@code FAIL_ON_UNKNOWN_PROPERTIES=false}).</p>
 *
 * <p>This still goes through {@code ControlPlaneClient}: unlike the request side, a response subclass
 * would never be instantiated because {@code AgentArtsMeta} pins the response type. So this model is
 * bound to {@link CoreRuntimeAccessEndpointMeta#showCoreRuntimeAccessEndpoint} and invoked with
 * {@code ControlPlaneClient.getHcClient().syncInvokeHttp(request, reqDef)} — the same HcClient and
 * connection pool the generated client uses, no second client.</p>
 *
 * <p>DELETE THIS CLASS (and {@link CoreRuntimeAccessEndpointMeta}) and call the generated
 * {@code AgentArtsClient.showCoreRuntime} once upstream adds {@code access_endpoint} to
 * {@code CoreRunInvokeConfigResp}.</p>
 */
public class CoreRuntimeAccessEndpointResponse extends SdkResponse {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "version_detail")
    private VersionDetail versionDetail;

    public CoreRuntimeAccessEndpointResponse withVersionDetail(VersionDetail versionDetail) {
        this.versionDetail = versionDetail;
        return this;
    }

    /**
     * Get versionDetail
     * @return versionDetail
     */
    public VersionDetail getVersionDetail() {
        return versionDetail;
    }

    public void setVersionDetail(VersionDetail versionDetail) {
        this.versionDetail = versionDetail;
    }

    /** Null-safe walk of {@code version_detail.invoke_config.access_endpoint}. */
    @JsonIgnore
    public String accessEndpoint() {
        if (versionDetail == null || versionDetail.getInvokeConfig() == null) {
            return null;
        }
        return versionDetail.getInvokeConfig().getAccessEndpoint();
    }

    /** Minimal stand-in for the generated {@code CoreRunRuntimeVersion}: invoke_config only. */
    public static class VersionDetail {

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(value = "invoke_config")
        private InvokeConfig invokeConfig;

        public VersionDetail withInvokeConfig(InvokeConfig invokeConfig) {
            this.invokeConfig = invokeConfig;
            return this;
        }

        /**
         * Get invokeConfig
         * @return invokeConfig
         */
        public InvokeConfig getInvokeConfig() {
            return invokeConfig;
        }

        public void setInvokeConfig(InvokeConfig invokeConfig) {
            this.invokeConfig = invokeConfig;
        }
    }

    /** Minimal stand-in for the generated {@code CoreRunInvokeConfigResp}: access_endpoint only. */
    public static class InvokeConfig {

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(value = "access_endpoint")
        private String accessEndpoint;

        public InvokeConfig withAccessEndpoint(String accessEndpoint) {
            this.accessEndpoint = accessEndpoint;
            return this;
        }

        /**
         * Get accessEndpoint
         * @return accessEndpoint
         */
        public String getAccessEndpoint() {
            return accessEndpoint;
        }

        public void setAccessEndpoint(String accessEndpoint) {
            this.accessEndpoint = accessEndpoint;
        }
    }
}