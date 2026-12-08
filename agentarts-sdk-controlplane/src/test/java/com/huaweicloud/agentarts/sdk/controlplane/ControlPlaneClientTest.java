package com.huaweicloud.agentarts.sdk.controlplane;

import com.huaweicloud.sdk.agentarts.v1.AgentArtsAsyncClient;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsClient;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesResponse;
import com.huaweicloud.sdk.core.HcClient;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredentialProvider;
import com.huaweicloud.sdk.core.invoker.SyncInvoker;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /** Security check (FE ch.9): TLS verification stays on unless explicitly disabled. */
    @Test
    void keepsTlsVerificationEnabledByDefault() throws Exception {
        ControlPlaneClient cp = newClient();
        assertFalse(readIgnoreSsl(cp.getSyncClient()));

        ControlPlaneClient insecure = new ControlPlaneClient(REGION, true, testProvider());
        assertTrue(readIgnoreSsl(insecure.getSyncClient()));
    }

    /** Security check (FE ch.9): the construction log must never contain AK/SK. */
    @Test
    void constructionLogOmitsCredentials() {
        PrintStream originalErr = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setErr(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            newClient();
        } finally {
            System.setErr(originalErr);
        }

        String log = captured.toString(StandardCharsets.UTF_8);
        assertFalse(log.contains("unit-test-ak"), "AK must not be logged");
        assertFalse(log.contains("unit-test-sk"), "SK must not be logged");
        assertTrue(log.contains(REGION), "region should be logged for diagnostics");
        assertTrue(log.contains(EXPECTED_ENDPOINT), "endpoint should be logged for diagnostics");
    }

    /** The generated client keeps its HcClient protected; read it only for assertions. */
    private static boolean readIgnoreSsl(AgentArtsClient client) throws Exception {
        Field field = AgentArtsClient.class.getDeclaredField("hcClient");
        field.setAccessible(true);
        HcClient hcClient = (HcClient) field.get(client);
        return hcClient.getHttpConfig().isIgnoreSSLVerification();
    }
}
