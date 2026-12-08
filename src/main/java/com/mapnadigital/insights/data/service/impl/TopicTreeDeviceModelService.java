package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.mapper.TopicTreeMapper;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import com.mapnadigital.insights.data.repository.TopicTreeDeviceModelRepository;
import com.mapnadigital.insights.data.service.ITopicTreeDeviceModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicTreeDeviceModelService implements ITopicTreeDeviceModelService {

    private final TopicTreeDeviceModelRepository repository;
    private final TopicTreeMapper mapper;

    @Override
    public TopicTreeDeviceModel findByTopicTreeId(Long topicTreeId) {
        return findOptionalByTopicTreeId(topicTreeId).orElseThrow(
                () -> new ServiceException("service.topicTree.deviceModelAssignment.notFound.9019")
        );
    }

    @Override
    public Optional<TopicTreeDeviceModel> findOptionalByTopicTreeId(Long topicTreeId) {
        if (topicTreeId == null) {
            return Optional.empty();
        }
        return repository.findByTopicTreeId(topicTreeId);
    }

    @Override
    public List<TopicTreeDeviceModel> findAllByTopicTreeIdIn(List<Long> topicTreeIds) {
        if (topicTreeIds == null || topicTreeIds.isEmpty()) {
            return List.of();
        }
        return repository.findAllByTopicTreeIdIn(topicTreeIds);
    }

    @Override
    public Map<Long, Long> findDeviceModelIdsByTopicTreeIds(List<Long> topicTreeIds) {
        return findAllByTopicTreeIdIn(topicTreeIds).stream()
                .collect(Collectors.toMap(
                        assignment -> assignment.getTopicTree().getId(),
                        TopicTreeDeviceModel::getDeviceModelId,
                        (first, ignored) -> first));
    }

    @Override
    public Integer deleteAllByDeviceModelId(Long deviceModelId) {
        return repository.deleteAllByDeviceModelId(deviceModelId);
    }

    @Override
    public List<TopicTreeDto> findTagsByDeviceModelId(Long deviceModelId) {
        if (deviceModelId == null) {
            return List.of();
        }
        return repository.findTopicTreesByDeviceModelId(deviceModelId).stream()
                .map(entity -> toDto(entity, deviceModelId))
                .collect(Collectors.toList());
    }

    /**
     * Maps a tag node to the tree contract. The model is known from the query, so it is written on every tag without
     * a second look-up, and {@code code} mirrors {@code id} because the UI addresses the stored nodes by it.
     */
    private TopicTreeDto toDto(TopicTree entity, Long deviceModelId) {
        TopicTreeDto dto = mapper.sourceToTarget(entity);
        dto.setCode(entity.getId());
        dto.setDeviceModel(deviceModelId);
        return dto;
    }

    @Override
    public void replaceDeviceModel(TopicTree topicTree, Long deviceModelId) {
        var existing = findOptionalByTopicTreeId(topicTree.getId());
        if (deviceModelId == null) {
            existing.ifPresent(repository::delete);
            return;
        }
        TopicTreeDeviceModel assignment = existing.orElseGet(() -> {
            TopicTreeDeviceModel created = new TopicTreeDeviceModel();
            created.setTopicTree(topicTree);
            return created;
        });
        assignment.setDeviceModelId(deviceModelId);
        repository.save(assignment);
    }

}
