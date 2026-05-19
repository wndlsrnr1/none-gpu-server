package meetings.session.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingBackupWebSocketConfigTest {

    @Test
    void recordingBackupContainerFactory_IncreasesBinaryBufferForRecorderChunks() {
        RecordingBackupWebSocketConfig config = new RecordingBackupWebSocketConfig(null, null);

        ServletServerContainerFactoryBean factoryBean = config.recordingBackupWebSocketContainerFactory();

        assertThat(factoryBean.getMaxBinaryMessageBufferSize()).isEqualTo(1024 * 1024);
        assertThat(factoryBean.getMaxTextMessageBufferSize()).isEqualTo(64 * 1024);
    }
}
