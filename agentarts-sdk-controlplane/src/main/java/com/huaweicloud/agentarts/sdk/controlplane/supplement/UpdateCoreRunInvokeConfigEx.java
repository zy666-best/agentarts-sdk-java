package com.huaweicloud.agentarts.sdk.controlplane.supplement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huaweicloud.sdk.agentarts.v1.model.CoreRunFileTransferConfig;
import com.huaweicloud.sdk.agentarts.v1.model.UpdateCoreRunInvokeConfig;

import java.util.function.Consumer;

/**
 * TEMPORARY SUPPLEMENT — update-path {@code invoke_config.file_transfer_config} and
 * {@code invoke_config.url_match_type}.
 *
 * <p>Upstream has not yet released either field on the generated {@link UpdateCoreRunInvokeConfig}
 * (3.1.225 carries only {@code port} and {@code protocol}), even though the create-path model already
 * has {@code file_transfer_config}. The CLI's create-or-update flow reuses one payload for both
 * branches, so without this supplement an update would silently drop the file-transfer setting and
 * the URL match mode. Because this change must go to test (转测) before upstream catches up, both
 * fields are supplied here temporarily.</p>
 *
 * <p>This still goes through {@code ControlPlaneClient}: the class extends the generated model, so
 * {@code UpdateCoreRuntimeRequestBody.withInvokeConfig(UpdateCoreRunInvokeConfig)} accepts it as-is
 * and {@code AgentArtsClient.updateCoreRuntime} serializes it with the shared upstream HcClient. The
 * upstream mapper has no {@code USE_STATIC_TYPING}, so Jackson binds the runtime subclass and emits
 * the extra annotated fields (asserted by {@code SupplementSerializationTest}).</p>
 *
 * <p>DELETE THIS CLASS and use the generated {@link UpdateCoreRunInvokeConfig} once upstream adds
 * {@code file_transfer_config} and {@code url_match_type} to it.</p>
 */
public class UpdateCoreRunInvokeConfigEx extends UpdateCoreRunInvokeConfig {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "file_transfer_config")
    private CoreRunFileTransferConfig fileTransferConfig;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(value = "url_match_type")
    private String urlMatchType;

    public UpdateCoreRunInvokeConfigEx withFileTransferConfig(CoreRunFileTransferConfig fileTransferConfig) {
        this.fileTransferConfig = fileTransferConfig;
        return this;
    }

    public UpdateCoreRunInvokeConfigEx withFileTransferConfig(
            Consumer<CoreRunFileTransferConfig> fileTransferConfigSetter) {
        if (this.fileTransferConfig == null) {
            this.fileTransferConfig = new CoreRunFileTransferConfig();
            fileTransferConfigSetter.accept(this.fileTransferConfig);
        }
        return this;
    }

    /**
     * Get fileTransferConfig
     * @return fileTransferConfig
     */
    public CoreRunFileTransferConfig getFileTransferConfig() {
        return fileTransferConfig;
    }

    public void setFileTransferConfig(CoreRunFileTransferConfig fileTransferConfig) {
        this.fileTransferConfig = fileTransferConfig;
    }

    public UpdateCoreRunInvokeConfigEx withUrlMatchType(String urlMatchType) {
        this.urlMatchType = urlMatchType;
        return this;
    }

    /**
     * Get urlMatchType
     * @return urlMatchType
     */
    public String getUrlMatchType() {
        return urlMatchType;
    }

    public void setUrlMatchType(String urlMatchType) {
        this.urlMatchType = urlMatchType;
    }
}