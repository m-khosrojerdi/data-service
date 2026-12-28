package com.mapnadigital.insights.data.mqtt;

import com.mapnadigital.insights.data.enumeration.ServiceCommand;
import com.mapnadigital.insights.web.configuration.MqttConfig;
import com.mapnadigital.insights.web.util.mqtt.MqttTemplate;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes the refresh commands of the service on the MQTT command topic.
 * <p>
 * The topic tree is stored by this module ({@code data.topic_tree}) but the persisted topics are computed by
 * {@code mind-grpc-service}, which keeps them in memory ({@code PersistHolder}). The two modules share the database but
 * not a process, and the consumer is not a web application, so the announcement travels on the command topic of the
 * broker, which the consumer already reads. Every write of the topic tree is announced with {@link
 * ServiceCommand#PERSIST_RESTART}, which makes the consumer call {@code PersistHolder#refresh()}.
 * <p>
 * Two properties of the announcement matter:
 * <ul>
 *     <li>it is sent <b>after</b> the transaction of the write has committed, because the endpoints of
 *     {@code TopicTreeController} call {@link #refresh()} once their service method returned and only then does the
 *     consumer read the new rows; a rejected write therefore never refreshes anything;</li>
 *     <li>it is sent <b>asynchronously</b>, so a slow or unreachable broker never delays or fails the REST call. A failed
 *     announcement is logged and dropped: the consumer also refreshes on its own start and on the periodic refresh of
 *     its operator, so a lost command costs a stale value until then, not a failed registration.</li>
 * </ul>
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqttPlugin {

    private final MqttConfig mqttConfig;

    @PostConstruct
    void initialize() {
        // idempotent: the data service initializes the same template, this only removes the dependency on its order
        MqttTemplate.initialize(mqttConfig);
    }

    /**
     * Asks the consumer to rebuild its state.
     *
     * @return the task that publishes the command, completed once the broker accepted it, so a caller that wants to wait
     * (a test, an operator endpoint) can; the endpoints of {@code TopicTreeController} do not
     */
    public CompletableFuture<Void> refresh() {
        if (mqttConfig.service() == null || mqttConfig.service().cmdTopic() == null) {
            log.debug("No service command topic is configured, the persisted topic consumer is not notified");
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(this::publish)
                .exceptionally(exception -> {
                    log.warn("The persisted topic refresh could not be announced: {}", exception.getMessage(), exception);
                    return null;
                });
    }

    /**
     * Publishes the command of the announcement; it is package private so a test can replace the broker call, which
     * needs a running broker.
     */
    void publish() {
        publishCommand(ServiceCommand.PERSIST_RESTART);
    }

    /**
     * Publishes a single command; it is package private so a test can verify which command is announced.
     */
    void publishCommand(ServiceCommand command) {
        String topic = mqttConfig.service().cmdTopic();
        try {
            MqttTemplate.getInstance().publish(topic, command.getValue());
            log.info("The {} command was announced on '{}'", command.name(), topic);
        } catch (MqttException exception) {
            log.warn("The {} command could not be published on '{}': {}", command.name(), topic, exception.getMessage(),
                    exception);
        }
    }

}
