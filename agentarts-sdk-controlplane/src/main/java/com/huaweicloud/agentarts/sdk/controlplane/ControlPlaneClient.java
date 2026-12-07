package com.huaweicloud.agentarts.sdk.controlplane;

import com.huaweicloud.agentarts.sdk.core.Constants;
import com.huaweicloud.agentarts.sdk.service.auth.CredentialProviders;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsAsyncClient;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsClient;
import com.huaweicloud.sdk.core.ClientBuilder;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredentialProvider;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.http.HttpConfig;
import com.huaweicloud.sdk.core.invoker.SyncInvoker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    private static final Logger LOG = LoggerFactory.getLogger(ControlPlaneClient.class);

    private static final int DEFAULT_TIMEOUT_SECONDS = 30;
    private static final int DEFAULT_RETRY_TIMES = 0;
    private static final int MAX_RETRY_TIMES = 30;

    private final AgentArtsClient syncClient;
    private final AgentArtsAsyncClient asyncClient;
    private final String region;
    private final String endpoint;
    private final int timeoutSeconds;
    private final int retryTimes;

    public ControlPlaneClient() {
        this(null, false, CredentialProviders.defaultBasicProvider());
    }

    public ControlPlaneClient(String region) {
        this(region, false, CredentialProviders.defaultBasicProvider());
    }

    public ControlPlaneClient(String region, boolean ignoreSslVerification) {
        this(region, ignoreSslVerification, CredentialProviders.defaultBasicProvider());
    }

    public ControlPlaneClient(String region, boolean ignoreSslVerification,
                              ICredentialProvider credentialProvider) {
        this(region, ignoreSslVerification, credentialProvider,
                DEFAULT_TIMEOUT_SECONDS, DEFAULT_RETRY_TIMES);
    }

    /**
     * @param region                Huawei Cloud region; falls back to {@link Constants#getRegion()}
     * @param ignoreSslVerification whether to skip TLS certificate verification
     * @param credentialProvider    credential source resolved through the shared provider chain
     * @param timeoutSeconds        connection and read timeout in seconds
     * @param retryTimes            retry count for connection failures, 0..30
     */
    public ControlPlaneClient(String region, boolean ignoreSslVerification,
                              ICredentialProvider credentialProvider,
                              int timeoutSeconds, int retryTimes) {
        if (retryTimes < 0 || retryTimes > MAX_RETRY_TIMES) {
            throw new IllegalArgumentException(
                    "retryTimes must be between 0 and " + MAX_RETRY_TIMES + ", got " + retryTimes);
        }

        this.region = region != null ? region : Constants.getRegion();
        this.endpoint = Constants.getControlPlaneEndpoint(this.region);
        this.timeoutSeconds = timeoutSeconds;
        this.retryTimes = retryTimes;

        HttpConfig httpConfig = HttpConfig.getDefaultHttpConfig()
                .withConnectionTimeout(timeoutSeconds)
                .withReadTimeout(timeoutSeconds);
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

        // Credential source is a type name only; AK/SK must never reach the log.
        LOG.info("ControlPlaneClient ready: region={} endpoint={} timeoutSeconds={} retryTimes={} "
                        + "ssl={} credential={} agentartsSdk={}",
                this.region, this.endpoint, this.timeoutSeconds, this.retryTimes,
                ignoreSslVerification ? "insecure" : "verify",
                credentials.getClass().getSimpleName(), sdkVersion());
    }

    /**
     * Applies this client's retry policy to a generated invoker. Only connection failures
     * are retried; service-side errors keep the upstream semantics.
     */
    public <R, S> SyncInvoker<R, S> withRetry(SyncInvoker<R, S> invoker) {
        return invoker.withRetry(retryTimes, (response, exception) -> exception instanceof ConnectionException);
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

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public int getRetryTimes() {
        return retryTimes;
    }

    private static String sdkVersion() {
        String version = AgentArtsClient.class.getPackage().getImplementationVersion();
        return version != null ? version : "unknown";
    }
}
