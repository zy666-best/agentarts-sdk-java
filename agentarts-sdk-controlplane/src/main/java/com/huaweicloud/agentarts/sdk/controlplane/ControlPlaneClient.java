package com.huaweicloud.agentarts.sdk.controlplane;

import com.huaweicloud.agentarts.sdk.core.Constants;
import com.huaweicloud.agentarts.sdk.service.auth.CredentialProviders;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsAsyncClient;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsClient;
import com.huaweicloud.sdk.core.ClientBuilder;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredentialProvider;
import com.huaweicloud.sdk.core.http.HttpConfig;

/**
 * Raw control-plane channel backed by the generated Huawei Cloud AgentArts SDK.
 *
 * <p>The generated clients are exposed as-is, so control-plane APIs added upstream become
 * callable by bumping {@code huaweicloud-sdk.version} alone, without declaring wrapper
 * methods here. Existing high-level clients keep their own signatures and return types.</p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2");
 * ListCoreRuntimesResponse resp = cp.getSyncClient()
 *         .listCoreRuntimes(new ListCoreRuntimesRequest().withLimit(10));
 * }</pre>
 */
public class ControlPlaneClient {

    private final AgentArtsClient syncClient;
    private final AgentArtsAsyncClient asyncClient;
    private final String region;
    private final String endpoint;

    public ControlPlaneClient() {
        this(null, false, CredentialProviders.defaultBasicProvider());
    }

    public ControlPlaneClient(String region) {
        this(region, false, CredentialProviders.defaultBasicProvider());
    }

    public ControlPlaneClient(String region, boolean ignoreSslVerification) {
        this(region, ignoreSslVerification, CredentialProviders.defaultBasicProvider());
    }

    /**
     * @param region                Huawei Cloud region; falls back to {@link Constants#getRegion()}
     * @param ignoreSslVerification whether to skip TLS certificate verification
     * @param credentialProvider    credential source resolved through the shared provider chain
     */
    public ControlPlaneClient(String region, boolean ignoreSslVerification,
                              ICredentialProvider credentialProvider) {
        this.region = region != null ? region : Constants.getRegion();
        this.endpoint = Constants.getControlPlaneEndpoint(this.region);

        HttpConfig httpConfig = HttpConfig.getDefaultHttpConfig();
        httpConfig.setIgnoreSSLVerification(ignoreSslVerification);

        BasicCredentials credentials = CredentialProviders.resolveBasic(credentialProvider);

        this.syncClient = new ClientBuilder<>(AgentArtsClient::new)
                .withCredential(credentials)
                .withHttpConfig(httpConfig)
                .withEndpoint(this.endpoint)
                .build();

        this.asyncClient = new ClientBuilder<>(AgentArtsAsyncClient::new)
                .withCredential(credentials)
                .withHttpConfig(httpConfig)
                .withEndpoint(this.endpoint)
                .build();
    }

    /** Generated synchronous client; new upstream APIs appear here after a version bump. */
    public AgentArtsClient getSyncClient() {
        return syncClient;
    }

    /** Generated asynchronous client returning {@code CompletableFuture}. */
    public AgentArtsAsyncClient getAsyncClient() {
        return asyncClient;
    }

    public String getRegion() {
        return region;
    }

    public String getEndpoint() {
        return endpoint;
    }
}
