package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.data.api.DeviceModelClient;
import com.mapnadigital.insights.data.api.DeviceTypeClient;
import com.mapnadigital.insights.data.api.dto.DeviceModelDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import com.mapnadigital.insights.data.repository.TopicTreeDeviceModelRepository;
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
    private TopicTreeDeviceModelRepository assignmentRepository;
    @Mock
    private ApiService apiService;
    @Mock
    private DeviceTypeClient deviceTypeClient;
    @Mock
    private DeviceModelClient deviceModelClient;
    @Mock
    private ITopicTreeDeviceModelService topicTreeDeviceModelService;
    @InjectMocks
    private TopicTreeService service;

    @Test
    void saveStoresTheModelAssignmentOnlyOnTheLeaf() {
        Map<Long, TopicTreeDeviceModel> assignments = new HashMap<>();
        AtomicLong sequence = new AtomicLong(1);
        when(deviceTypeClient.findAllNames()).thenReturn(List.of("ls_bs"));
        when(deviceModelClient.findById(10L)).thenReturn(DeviceModelDto.builder()
                .id(10L).model("m").deviceTypeId(1L).deviceTypeName("ls_bs").build());
        when(repository.findByPath(anyString())).thenReturn(Optional.empty());
        when(repository.save(any(TopicTree.class))).thenAnswer(invocation -> {
            TopicTree entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(sequence.getAndIncrement());
            }
            return entity;
        });
        when(assignmentRepository.findByTopicTreeId(anyLong())).thenAnswer(invocation ->
                Optional.ofNullable(assignments.get(invocation.getArgument(0))));
        when(assignmentRepository.save(any(TopicTreeDeviceModel.class))).thenAnswer(invocation -> {
            TopicTreeDeviceModel assignment = invocation.getArgument(0);
            assignments.put(assignment.getTopicTree().getId(), assignment);
            return assignment;
        });

        var result = service.save(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").deviceModel(10L).build());

        assertEquals(10L, result.getDeviceModel());
        assertEquals(1, assignments.size());
        assertEquals(10L, assignments.get(3L).getDeviceModelId());
    }

    @Test
    void saveRejectsAModelOfAnotherDeviceType() {
        when(deviceTypeClient.findAllNames()).thenReturn(List.of("ls_bs"));
        when(deviceModelClient.findById(10L)).thenReturn(DeviceModelDto.builder()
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
        TopicTreeDeviceModel assignment = new TopicTreeDeviceModel();
        assignment.setTopicTree(leaf);
        assignment.setDeviceModelId(10L);
        Map<Long, TopicTreeDeviceModel> assignments = new HashMap<>();
        assignments.put(5L, assignment);

        when(repository.findByPath("ls_bs/data/acptt")).thenReturn(Optional.of(leaf));
        when(repository.save(leaf)).thenReturn(leaf);
        when(assignmentRepository.findByTopicTreeId(5L)).thenAnswer(invocation ->
                Optional.ofNullable(assignments.get(invocation.getArgument(0))));
        doAnswer(invocation -> {
            TopicTreeDeviceModel removed = invocation.getArgument(0);
            assignments.remove(removed.getTopicTree().getId());
            return null;
        }).when(assignmentRepository).delete(any(TopicTreeDeviceModel.class));

        var result = service.update(TopicTreeRequestDto.builder()
                .deviceTypeName("ls_bs").tag("acptt").deviceModel(null).build());

        assertNull(result.getDeviceModel());
        verify(assignmentRepository).delete(assignment);
    }

    @Test
    void removeDeviceModelAssignmentsDeletesByModel() {
        when(topicTreeDeviceModelService.deleteAllByDeviceModelId(10L)).thenReturn(2);

        assertEquals(2, service.removeDeviceModelAssignments(10L));
    }

}
