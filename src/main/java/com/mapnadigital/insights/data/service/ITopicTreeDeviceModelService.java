package com.mapnadigital.insights.data.service;

import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ITopicTreeDeviceModelService {

    TopicTreeDeviceModel findByTopicTreeId(Long topicTreeId);

    Optional<TopicTreeDeviceModel> findOptionalByTopicTreeId(Long topicTreeId);

    List<TopicTreeDeviceModel> findAllByTopicTreeIdIn(List<Long> topicTreeIds);

    /**
     * Reads the device model of every given node in one query.
     *
     * @param topicTreeIds identifiers of the topic-tree nodes
     * @return a map of node identifier to device model identifier; nodes without a model are absent
     */
    Map<Long, Long> findDeviceModelIdsByTopicTreeIds(List<Long> topicTreeIds);

    Integer deleteAllByDeviceModelId(Long deviceModelId);

    /**
     * Reads the tags assigned to a device model as full tree nodes.
     *
     * @param deviceModelId identifier of the device model
     * @return the assigned tags ordered by name, each one carrying its {@code deviceModel}; an empty list when the
     * model has no assignment or the identifier is {@code null}
     */
    List<TopicTreeDto> findTagsByDeviceModelId(Long deviceModelId);

    /**
     * Sets or clears the device model of a node, keeping at most one model per node.
     *
     * @param topicTree     the node that owns the model
     * @param deviceModelId the model to assign, or {@code null} to remove the existing assignment
     */
    void replaceDeviceModel(TopicTree topicTree, Long deviceModelId);

}
