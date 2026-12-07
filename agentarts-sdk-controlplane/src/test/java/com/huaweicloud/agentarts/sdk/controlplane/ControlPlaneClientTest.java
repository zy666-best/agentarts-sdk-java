package com.huaweicloud.agentarts.sdk.controlplane;

import com.huaweicloud.sdk.agentarts.v1.AgentArtsAsyncClient;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsClient;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesResponse;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredentialProvider;
import com.huaweicloud.sdk.core.invoker.SyncInvoker;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for the raw control-plane channel (FE2026112500229 SF-2).
 *
 * <p>A project id is supplied so the upstream credential chain does not call IAM
 * during client construction; no network access is required.</p>
 */
class ControlPlaneClientTest {

    private static final String REGION = "cn-southwest-2";
    private static final String EXPECTED_ENDPOINT = "https://agentarts.cn-southwest-2.myhuaweicloud.com";

    private static ICredentialProvider testProvider() {
        return () -> new BasicCredentials()
                .withAk("unit-test-ak")
                .withSk("unit-test-sk")
                .withProjectId("unit-test-project");
    }

    private static ControlPlaneClient newClient() {
        return new ControlPlaneClient(REGION, false, testProvider());
    }

    @Test
    void resolvesRegionAndEndpoint() {
        ControlPlaneClient cp = newClient();
        assertEquals(REGION, cp.getRegion());
        assertEquals(EXPECTED_ENDPOINT, cp.getEndpoint());
    }

    @Test
    void exposesGeneratedClients() {
        ControlPlaneClient cp = newClient();
        assertInstanceOf(AgentArtsClient.class, cp.getSyncClient());
        assertInstanceOf(AgentArtsAsyncClient.class, cp.getAsyncClient());
    }

    @Test
    void appliesDefaultTimeoutAndRetry() {
        ControlPlaneClient cp = newClient();
        assertEquals(30, cp.getTimeoutSeconds());
        assertEquals(0, cp.getRetryTimes());
    }

    @Test
    void appliesCustomTimeoutAndRetry() {
        ControlPlaneClient cp = new ControlPlaneClient(REGION, false, testProvider(), 12, 3);
        assertEquals(12, cp.getTimeoutSeconds());
        assertEquals(3, cp.getRetryTimes());
    }

    @Test
    void rejectsRetryTimesBelowRange() {
        ICredentialProvider provider = testProvider();
        assertThrows(IllegalArgumentException.class,
                () -> new ControlPlaneClient(REGION, false, provider, 30, -1));
    }

    @Test
    void rejectsRetryTimesAboveRange() {
        ICredentialProvider provider = testProvider();
        assertThrows(IllegalArgumentException.class,
                () -> new ControlPlaneClient(REGION, false, provider, 30, 31));
    }

    @Test
    void acceptsRetryUpperBound() {
        ControlPlaneClient cp = new ControlPlaneClient(REGION, false, testProvider(), 30, 30);
        assertEquals(30, cp.getRetryTimes());
    }

    @Test
    void withRetryReturnsInvoker() {
        ControlPlaneClient cp = new ControlPlaneClient(REGION, false, testProvider(), 30, 2);
        SyncInvoker<ListCoreRuntimesRequest, ListCoreRuntimesResponse> invoker =
                cp.getSyncClient().listCoreRuntimesInvoker(new ListCoreRuntimesRequest().withLimit(1));

        SyncInvoker<ListCoreRuntimesRequest, ListCoreRuntimesResponse> wrapped = cp.withRetry(invoker);

        assertNotNull(wrapped);
        assertSame(invoker, wrapped);
    }

    @Test
    void rejectsIncompleteCredentials() {
        ICredentialProvider incomplete = () -> new BasicCredentials().withAk("only-ak");
        assertThrows(IllegalStateException.class,
                () -> new ControlPlaneClient(REGION, false, incomplete));
    }

    @Test
    void wrapsProviderFailure() {
        ICredentialProvider failing = () -> {
            throw new IllegalStateException("credential source unavailable");
        };
        assertThrows(IllegalStateException.class,
                () -> new ControlPlaneClient(REGION, false, failing));
    }
}
