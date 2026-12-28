package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.data.api.device.DeviceModelApi;
import com.mapnadigital.insights.data.api.device.DeviceTypeApi;
import com.mapnadigital.insights.data.api.dto.device.DeviceModelDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import com.mapnadigital.insights.data.enumeration.Operator;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import com.mapnadigital.insights.data.repository.TopicTreeRepository;
import com.mapnadigital.insights.data.service.ITopicTreeDeviceModelService;
import com.mapnadigital.insights.web.api.ApiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopicTreeServiceTest {

    @Mock
    private TopicTreeRepository repository;
    @Mock
    private ApiService apiService;
    @Mock
    private DeviceTypeApi deviceTypeApi;
    @Mock
    private DeviceModelApi deviceModelApi;
    @Mock
    private ITopicTreeDeviceModelService topicTreeDeviceModelService;
    @InjectMocks
    private TopicTreeService service;

    @Test
    void saveStoresTheModelAssignmentOnlyOnTheLeaf() {
        Map<Long, TopicTreeDeviceModel> assignments = new HashMap<>();
        AtomicLong sequence = new AtomicLong(1);
        when(deviceTypeApi.findAllNames()).thenReturn(List.of("ls_bs"));
        when(deviceModelApi.findById(10L)).thenReturn(DeviceModelDto.builder()
                .id(10L).model("m").deviceTypeId(1L).deviceTypeName("ls_bs").build());
        when(repository.findByPath(anyString())).thenReturn(Optional.empty());
        when(repository.save(any(TopicTree.class))).thenAnswer(invocation -> {
            TopicTree entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(sequence.getAndIncrement());
            }
            return entity;
        });
        when(topicTreeDeviceModelService.findOptionalByTopicTreeId(anyLong())).thenAnswer(invocation ->
                Optional.ofNullable(assignments.get(invocation.getArgument(0))));
        doAnswer(invocation -> {
            TopicTree topicTree = invocation.getArgument(0);
            Long deviceModelId = invocation.getArgument(1);
            if (deviceModelId == null) {
                assignments.remove(topicTree.getId());
                return null;
            }
            TopicTreeDeviceModel assignment = new TopicTreeDeviceModel();
            assignment.setTopicTree(topicTree);
            assignment.setDeviceModelId(deviceModelId);
            assignments.put(topicTree.getId(), assignment);
            return null;
        }).when(topicTreeDeviceModelService).replaceDeviceModel(any(TopicTree.class), any());

        var result = service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").deviceModel(10L).build());

        assertEquals(10L, result.getDeviceModel());
        assertEquals(1, assignments.size());
        assertEquals(10L, assignments.get(3L).getDeviceModelId());
    }

    @Test
    void saveRejectsAModelOfAnotherDeviceType() {
        when(deviceTypeApi.findAllNames()).thenReturn(List.of("ls_bs"));
        when(deviceModelApi.findById(10L)).thenReturn(DeviceModelDto.builder()
                .id(10L).model("m").deviceTypeId(2L).deviceTypeName("other_type").build());

        assertThrows(ServiceException.class, () -> service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").deviceModel(10L).build()));
        verify(repository, never()).save(any(TopicTree.class));
    }

    @Test
    void updateWithNullModelDeletesTheAssignment() {
        TopicTree leaf = new TopicTree();
        leaf.setId(5L);
        leaf.setIsVisible(true);
        Map<Long, TopicTreeDeviceModel> assignments = new HashMap<>();
        TopicTreeDeviceModel assignment = new TopicTreeDeviceModel();
        assignment.setTopicTree(leaf);
        assignment.setDeviceModelId(10L);
        assignments.put(5L, assignment);

        when(repository.findByPath("ls_bs/data/acptt")).thenReturn(Optional.of(leaf));
        when(repository.save(leaf)).thenReturn(leaf);
        when(topicTreeDeviceModelService.findOptionalByTopicTreeId(5L)).thenAnswer(invocation ->
                Optional.ofNullable(assignments.get(invocation.getArgument(0))));
        doAnswer(invocation -> {
            TopicTree topicTree = invocation.getArgument(0);
            Long deviceModelId = invocation.getArgument(1);
            if (deviceModelId == null) {
                assignments.remove(topicTree.getId());
                return null;
            }
            TopicTreeDeviceModel replaced = new TopicTreeDeviceModel();
            replaced.setTopicTree(topicTree);
            replaced.setDeviceModelId(deviceModelId);
            assignments.put(topicTree.getId(), replaced);
            return null;
        }).when(topicTreeDeviceModelService).replaceDeviceModel(any(TopicTree.class), any());

        var result = service.update(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").deviceModel(null).build());

        assertNull(result.getDeviceModel());
        verify(topicTreeDeviceModelService).replaceDeviceModel(leaf, null);
        assertTrue(assignments.isEmpty());
    }

    @Test
    void removeDeviceModelAssignmentsDeletesByModel() {
        when(topicTreeDeviceModelService.deleteAllByDeviceModelId(10L)).thenReturn(2);

        assertEquals(2, service.removeDeviceModelAssignments(10L));
    }

    @Test
    void saveStoresTheValueFormattingOfTheLeaf() {
        stubSave();

        var result = service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").round(2).operator(Operator.MULTIPLY).build());

        assertEquals(2, result.getRound());
        assertEquals(Operator.MULTIPLY, result.getOperator());
        // The symbols are what the contract exposes, not the constant names.
        assertEquals("*", result.getOperator().getSymbol());
    }

    @Test
    void saveLeavesTheValueFormattingEmptyWhenItIsNotSupplied() {
        stubSave();

        var result = service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").build());

        assertNull(result.getRound());
        assertNull(result.getOperator());
    }

    @Test
    void updateWritesTheValueFormattingWhenItIsSupplied() {
        TopicTree leaf = existingLeaf();
        when(repository.findByPath("ls_bs/data/acptt")).thenReturn(Optional.of(leaf));
        when(repository.save(leaf)).thenReturn(leaf);

        var result = service.update(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").round(3).operator(Operator.DIVIDE).build());

        assertEquals(3, result.getRound());
        assertEquals(Operator.DIVIDE, result.getOperator());
        assertEquals(3, leaf.getRound());
        assertEquals(Operator.DIVIDE, leaf.getOperator());
    }

    @Test
    void updateKeepsTheValueFormattingWhenItIsNotSupplied() {
        TopicTree leaf = existingLeaf();
        leaf.setRound(1);
        leaf.setOperator(Operator.PLUS);
        when(repository.findByPath("ls_bs/data/acptt")).thenReturn(Optional.of(leaf));
        when(repository.save(leaf)).thenReturn(leaf);

        var result = service.update(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").description("new").build());

        assertEquals(1, result.getRound());
        assertEquals(Operator.PLUS, result.getOperator());
    }

    @Test
    void saveStoresAnAggregationOperatorOfTheLeaf() {
        stubSave();

        var result = service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").operator(Operator.AVG).build());

        assertEquals(Operator.AVG, result.getOperator());
        // The aggregation is stored by its lowercase name, not by the constant name.
        assertEquals("avg", result.getOperator().getSymbol());
    }

    @Test
    void updateWritesAnAggregationOperatorWhenItIsSupplied() {
        TopicTree leaf = existingLeaf();
        leaf.setOperator(Operator.MULTIPLY);
        when(repository.findByPath("ls_bs/data/acptt")).thenReturn(Optional.of(leaf));
        when(repository.save(leaf)).thenReturn(leaf);

        var result = service.update(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").operator(Operator.AVG).build());

        assertEquals(Operator.AVG, leaf.getOperator());
        assertEquals("avg", result.getOperator().getSymbol());
    }

    @Test
    void findTagsByDeviceModelIdDelegatesToTheAssignmentService() {
        List<TopicTreeDto> tags = List.of(TopicTreeDto.builder().id(31L).topic("temperature").build());
        when(topicTreeDeviceModelService.findTagsByDeviceModelId(12L)).thenReturn(tags);

        assertEquals(tags, service.findTagsByDeviceModelId(12L));
        verify(topicTreeDeviceModelService).findTagsByDeviceModelId(12L);
    }

    /**
     * Stubs the save path used by the two tests that only assert the value formatting: the root, data and leaf nodes
     * are created in order and receive the identifiers 1, 2 and 3.
     */
    private void stubSave() {
        AtomicLong sequence = new AtomicLong(1);
        when(deviceTypeApi.findAllNames()).thenReturn(List.of("ls_bs"));
        when(repository.findByPath(anyString())).thenReturn(Optional.empty());
        when(repository.save(any(TopicTree.class))).thenAnswer(invocation -> {
            TopicTree entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(sequence.getAndIncrement());
            }
            return entity;
        });
    }

    private TopicTree existingLeaf() {
        TopicTree leaf = new TopicTree();
        leaf.setId(5L);
        leaf.setPath("ls_bs/data/acptt");
        leaf.setIsVisible(true);
        return leaf;
    }

}
