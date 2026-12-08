package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.mapper.TopicTreeMapperImpl;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.repository.TopicTreeDeviceModelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopicTreeDeviceModelServiceTest {

    @Mock
    private TopicTreeDeviceModelRepository repository;

    private TopicTreeDeviceModelService service;

    @BeforeEach
    void setUp() {
        service = new TopicTreeDeviceModelService(repository, new TopicTreeMapperImpl());
    }

    @Test
    void findTagsByDeviceModelIdReturnsTheAssignedTagsAsTreeNodes() {
        TopicTree dataNode = new TopicTree();
        dataNode.setId(30L);
        dataNode.setTopic("data");
        when(repository.findTopicTreesByDeviceModelId(12L)).thenReturn(List.of(
                tag(31L, "pressure", "bar", dataNode),
                tag(32L, "temperature", "C", dataNode)));

        List<TopicTreeDto> tags = service.findTagsByDeviceModelId(12L);

        assertEquals(2, tags.size());
        TopicTreeDto first = tags.get(0);
        assertEquals(31L, first.getId());
        assertEquals(31L, first.getCode());
        assertEquals("pressure", first.getTopic());
        assertEquals("lw_boiler/data/pressure", first.getPath());
        assertEquals(30L, first.getParentId());
        assertEquals("bar", first.getUnit());
        assertEquals(12L, first.getDeviceModel());
        assertFalse(first.getHasChildren());
        assertTrue(first.getChildren().isEmpty());
        assertEquals("temperature", tags.get(1).getTopic());
        assertEquals("C", tags.get(1).getUnit());
    }

    @Test
    void findTagsByDeviceModelIdSkipsTheQueryWithoutAnIdentifier() {
        assertTrue(service.findTagsByDeviceModelId(null).isEmpty());
        verify(repository, never()).findTopicTreesByDeviceModelId(anyLong());
    }

    private TopicTree tag(Long id, String topic, String unit, TopicTree parent) {
        TopicTree tag = new TopicTree();
        tag.setId(id);
        tag.setTopic(topic);
        tag.setPath("lw_boiler/data/" + topic);
        tag.setParent(parent);
        tag.setUnit(unit);
        tag.setLogTime(new Date());
        tag.setIsVisible(true);
        tag.setHasChildren(false);
        return tag;
    }

}
