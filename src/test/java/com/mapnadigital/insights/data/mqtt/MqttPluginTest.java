package com.mapnadigital.insights.data.mqtt;

import com.mapnadigital.insights.data.enumeration.ServiceCommand;
import com.mapnadigital.insights.web.configuration.MqttConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class MqttPluginTest {

    private static final String COMMAND_TOPIC = "service/backend/cmd";

    @Test
    void refreshPublishesThePersistRestartCommand() {
        MqttPlugin plugin = spy(new MqttPlugin(config(COMMAND_TOPIC)));
        doNothing().when(plugin).publish();

        plugin.refresh().join();

        verify(plugin).publish();
    }

    @Test
    void publishAnnouncesThePersistRestartCommand() {
        MqttPlugin plugin = spy(new MqttPlugin(config(COMMAND_TOPIC)));
        doNothing().when(plugin).publishCommand(any());

        plugin.publish();

        verify(plugin).publishCommand(ServiceCommand.PERSIST_RESTART);
    }

    @Test
    void refreshDoesNothingWhenTheCommandTopicIsNotConfigured() {
        MqttPlugin plugin = spy(new MqttPlugin(new MqttConfig(null, null, null, null)));
        doNothing().when(plugin).publish();

        plugin.refresh().join();

        verify(plugin, never()).publish();
    }

    @Test
    void refreshDoesNotFailTheCallerWhenTheBrokerRejectsTheCommand() {
        MqttPlugin plugin = spy(new MqttPlugin(config(COMMAND_TOPIC)));
        doThrow(new IllegalStateException("broker is unreachable")).when(plugin).publish();

        assertDoesNotThrow(() -> plugin.refresh().join());
        verify(plugin).publish();
    }

    @Test
    void theCommandOfTheConsumerIsTheBareNumberOfItsOwnEnumeration() {
        // the consumer compares the payload with ServiceCommand#getValue() of mind-grpc-service
        assertEquals("1", ServiceCommand.PERSIST_RESTART.getValue());
    }

    private MqttConfig config(String commandTopic) {
        return new MqttConfig("tcp://localhost:1883", null, null, new MqttConfig.Service(commandTopic, "3"));
    }

}
