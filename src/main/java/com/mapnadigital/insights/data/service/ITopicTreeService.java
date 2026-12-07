package com.mapnadigital.insights.data.service;

import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;

import java.util.List;

public interface ITopicTreeService {

    List<TopicTreeDto> findParentsTree();

    /**
     * Creates a tag under the requested device type, creating the missing root and data nodes.
     *
     * @param view the tag definition
     * @return the created leaf
     */
    TopicTreeDto save(TopicTreeRequestDto view);

    /**
     * Reads the root and the direct children of the given device type.
     *
     * @param deviceTypeName the topic of the root node, i.e. the name of the device type
     * @return the matching root with its direct children; an empty list when no visible root matches
     */
    List<TopicTreeDto> findRootTreeByDeviceTypeName(String deviceTypeName);

    List<TopicTreeDto> findTopicsByDeviceType(Long id);

    TopicTreeDto update(TopicTreeRequestDto view);

    /**
     * Removes every tag assignment that references the given device model.
     * <p>
     * The endpoint is called by {@code device-service} before a model is deleted, because the model
     * aggregate is owned by that module and there is no database foreign key to enforce it.
     *
     * @param deviceModelId the identifier of the device model
     * @return the number of removed assignments
     */
    int removeDeviceModelAssignments(Long deviceModelId);

    List<TopicTreeDto> findChildrenTreeFromParent(Long parentId);

    List<TopicTreeDto> findBySerialOrDescription(String deviceName, String serialNumber, String description, Long companyId);

    TopicTreeDto findByPath(String path);

    TopicTreeDto findTopicsById(Long id);

    /**
     * Reads the given topics of the tree in a single call.
     *
     * @param ids the identifiers of the topics
     * @return the found topics; unknown identifiers are simply absent
     */
    List<TopicTreeDto> findTopicsByIds(List<Long> ids);

    List<TopicTreeDto> findAllRoot();

}
