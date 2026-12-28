package com.mapnadigital.insights.data.controller;

import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDeviceModelRequestDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import com.mapnadigital.insights.data.enumeration.Operator;
import com.mapnadigital.insights.data.mqtt.MqttPlugin;
import com.mapnadigital.insights.data.service.ITopicTreeService;
import com.mapnadigital.insights.web.dto.ResponseBody;
import com.mapnadigital.insights.web.dto.ResponseEntityTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TopicTreeControllerTest {

    @Mock
    private ITopicTreeService service;

    @Mock
    private ResponseEntityTemplate responseEntityTemplate;

    @Mock
    private MqttPlugin mqttPlugin;

    private TopicTreeController controller;

    @BeforeEach
    void setUp() {
        controller = new TopicTreeController(service, responseEntityTemplate, mqttPlugin);
    }

    @Test
    void saveRefreshesThePersistedTopics() {
        TopicTreeRequestDto dto = TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs")
                .tag("acptt")
                .build();

        controller.save(dto);

        verify(service).save(dto);
        verify(mqttPlugin).refresh();
    }

    @Test
    void saveDoesNotRefreshThePersistedTopicsWhenTheRequestIsInvalid() {
        when(responseEntityTemplate.<TopicTreeDto>response("service.topicTree.save.invalidRequest.9016"))
                .thenReturn(new ResponseBody<>(400, "invalid request", null));

        controller.save(new TopicTreeRequestDto());

        verifyNoInteractions(service, mqttPlugin);
    }

    @Test
    void updateRefreshesThePersistedTopics() {
        TopicTreeRequestDto dto = TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs")
                .tag("acptt")
                .build();

        controller.update(dto);

        verify(service).update(dto);
        verify(mqttPlugin).refresh();
    }

    @Test
    void updateAcceptsAggregationOperatorFromJsonAndSerializesItsSymbol() throws Exception {
        TopicTreeDto updated = TopicTreeDto.builder()
                .id(31L)
                .topic("acptt")
                .path("ls_bs/data/acptt")
                .operator(Operator.AVG)
                .build();
        when(service.update(any(TopicTreeRequestDto.class))).thenReturn(updated);
        when(responseEntityTemplate.<TopicTreeDto>response(
                eq("controller.topicTree.updateTopicTree.success.200"), any(TopicTreeDto.class)))
                .thenReturn(new ResponseBody<>(200, "ok", updated));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(put("/topic-tree/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deviceTypeName": "ls_bs",
                                  "tag": "acptt",
                                  "operator": "avg"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.operator").value("avg"));

        ArgumentCaptor<TopicTreeRequestDto> captor = ArgumentCaptor.forClass(TopicTreeRequestDto.class);
        verify(service).update(captor.capture());
        assertEquals(Operator.AVG, captor.getValue().getOperator());
        verify(mqttPlugin).refresh();
    }

    @Test
    void updateDoesNotRefreshThePersistedTopicsWhenTheRequestIsInvalid() {
        when(responseEntityTemplate.<TopicTreeDto>response("service.topicTree.save.invalidRequest.9016"))
                .thenReturn(new ResponseBody<>(400, "invalid request", null));

        controller.update(new TopicTreeRequestDto());

        verifyNoInteractions(service, mqttPlugin);
    }

    @Test
    void removeDeviceModelAssignmentsRefreshesThePersistedTopics() {
        TopicTreeDeviceModelRequestDto dto = new TopicTreeDeviceModelRequestDto(10L);
        when(service.removeDeviceModelAssignments(10L)).thenReturn(2);

        controller.removeDeviceModelAssignments(dto);

        verify(service).removeDeviceModelAssignments(10L);
        verify(mqttPlugin).refresh();
    }

    @Test
    void removeDeviceModelAssignmentsDoesNotRefreshWhenTheRequestIsInvalid() {
        controller.removeDeviceModelAssignments(new TopicTreeDeviceModelRequestDto());

        verifyNoInteractions(service, mqttPlugin);
    }

}
