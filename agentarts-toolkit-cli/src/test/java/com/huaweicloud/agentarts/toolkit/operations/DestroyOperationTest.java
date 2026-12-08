package com.huaweicloud.agentarts.toolkit.operations;

import com.huaweicloud.agentarts.sdk.controlplane.ControlPlaneClient;
import com.huaweicloud.sdk.agentarts.v1.AgentArtsClient;
import com.huaweicloud.sdk.agentarts.v1.model.CoreRunAgentRuntimeBasic;
import com.huaweicloud.sdk.agentarts.v1.model.DeleteCoreRuntimeRequest;
import com.huaweicloud.sdk.agentarts.v1.model.DeleteCoreRuntimeResponse;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesRequest;
import com.huaweicloud.sdk.agentarts.v1.model.ListCoreRuntimesResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Golden-output regression for the destroy command after migrating it to the raw
 * control-plane channel (FE2026112500229 T8).
 *
 * <p>Asserts stdout/stderr text and return values are unchanged versus the facade
 * implementation. The generated client is mocked, so no network access occurs.</p>
 */
class DestroyOperationTest {

    private static final String NAME = "demo-agent";
    private static final String REGION = "cn-southwest-2";
    private static final String START_LINE = "Destroying agent '" + NAME + "' in region " + REGION + "...";

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();
    private PrintStream originalOut;
    private PrintStream originalErr;

    @BeforeEach
    void captureStreams() {
        originalOut = System.out;
        originalErr = System.err;
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    private String stdout() {
        return out.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private String stderr() {
        return err.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static CoreRunAgentRuntimeBasic item(String name, UUID id) {
        return new CoreRunAgentRuntimeBasic().withId(id).withName(name);
    }

    private static ListCoreRuntimesResponse listing(CoreRunAgentRuntimeBasic... items) {
        return new ListCoreRuntimesResponse().withItems(List.of(items)).withTotal(items.length);
    }

    @Test
    void destroysExistingAgentWithUnchangedOutput() throws Exception {
        UUID id = UUID.randomUUID();
        AgentArtsClient api = mock(AgentArtsClient.class);
        when(api.listCoreRuntimes(any(ListCoreRuntimesRequest.class))).thenReturn(listing(item(NAME, id)));
        when(api.deleteCoreRuntime(any(DeleteCoreRuntimeRequest.class))).thenReturn(new DeleteCoreRuntimeResponse());

        boolean result;
        try (MockedConstruction<ControlPlaneClient> ignored = Mockito.mockConstruction(
                ControlPlaneClient.class, (m, ctx) -> when(m.getSyncClient()).thenReturn(api))) {
            result = DestroyOperation.destroyAgent(NAME, REGION, false);
        }

        assertTrue(result);
        assertEquals(START_LINE + "\nAgent '" + NAME + "' destroyed successfully.\n", stdout());

        ArgumentCaptor<DeleteCoreRuntimeRequest> captor = ArgumentCaptor.forClass(DeleteCoreRuntimeRequest.class);
        verify(api).deleteCoreRuntime(captor.capture());
        assertEquals(id, captor.getValue().getRuntimeId());
    }

    @Test
    void absentAgentIsTreatedAsSuccessAndSkipsDelete() throws Exception {
        AgentArtsClient api = mock(AgentArtsClient.class);
        when(api.listCoreRuntimes(any(ListCoreRuntimesRequest.class))).thenReturn(listing());

        boolean result;
        try (MockedConstruction<ControlPlaneClient> ignored = Mockito.mockConstruction(
                ControlPlaneClient.class, (m, ctx) -> when(m.getSyncClient()).thenReturn(api))) {
            result = DestroyOperation.destroyAgent(NAME, REGION, false);
        }

        assertTrue(result);
        assertEquals(START_LINE + "\nAgent '" + NAME + "' not found (already destroyed).\n", stdout());
        verify(api, never()).deleteCoreRuntime(any());
    }

    @Test
    void matchesExactNameOnly() throws Exception {
        UUID wanted = UUID.randomUUID();
        AgentArtsClient api = mock(AgentArtsClient.class);
        when(api.listCoreRuntimes(any(ListCoreRuntimesRequest.class)))
                .thenReturn(listing(item(NAME + "-canary", UUID.randomUUID()), item(NAME, wanted)));
        when(api.deleteCoreRuntime(any(DeleteCoreRuntimeRequest.class))).thenReturn(new DeleteCoreRuntimeResponse());

        try (MockedConstruction<ControlPlaneClient> ignored = Mockito.mockConstruction(
                ControlPlaneClient.class, (m, ctx) -> when(m.getSyncClient()).thenReturn(api))) {
            DestroyOperation.destroyAgent(NAME, REGION, false);
        }

        ArgumentCaptor<DeleteCoreRuntimeRequest> captor = ArgumentCaptor.forClass(DeleteCoreRuntimeRequest.class);
        verify(api).deleteCoreRuntime(captor.capture());
        assertEquals(wanted, captor.getValue().getRuntimeId());
    }

    @Test
    void keepsFacadePagingWindow() throws Exception {
        AgentArtsClient api = mock(AgentArtsClient.class);
        when(api.listCoreRuntimes(any(ListCoreRuntimesRequest.class))).thenReturn(listing());

        try (MockedConstruction<ControlPlaneClient> ignored = Mockito.mockConstruction(
                ControlPlaneClient.class, (m, ctx) -> when(m.getSyncClient()).thenReturn(api))) {
            DestroyOperation.destroyAgent(NAME, REGION, false);
        }

        ArgumentCaptor<ListCoreRuntimesRequest> captor = ArgumentCaptor.forClass(ListCoreRuntimesRequest.class);
        verify(api).listCoreRuntimes(captor.capture());
        assertEquals(NAME, captor.getValue().getName());
        assertEquals(1, captor.getValue().getOffset());
        assertEquals(10, captor.getValue().getLimit());
    }

    @Test
    void failurePrintsErrorAndRethrows() {
        AgentArtsClient api = mock(AgentArtsClient.class);
        when(api.listCoreRuntimes(any(ListCoreRuntimesRequest.class)))
                .thenReturn(listing(item(NAME, UUID.randomUUID())));
        when(api.deleteCoreRuntime(any(DeleteCoreRuntimeRequest.class)))
                .thenThrow(new RuntimeException("boom"));

        try (MockedConstruction<ControlPlaneClient> ignored = Mockito.mockConstruction(
                ControlPlaneClient.class, (m, ctx) -> when(m.getSyncClient()).thenReturn(api))) {
            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> DestroyOperation.destroyAgent(NAME, REGION, false));
            assertEquals("boom", thrown.getMessage());
        }

        assertEquals("Failed to destroy agent '" + NAME + "': boom\n", stderr());
    }
}
