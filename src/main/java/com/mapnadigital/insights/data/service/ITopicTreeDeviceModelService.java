package com.mapnadigital.insights.data.service;

import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;

import java.util.List;

public interface ITopicTreeDeviceModelService {

    TopicTreeDeviceModel findByTopicTreeId(Long topicTreeId);

    List<TopicTreeDeviceModel> findAllByTopicTreeIdIn(List<Long> topicTreeIds);

    Integer deleteAllByDeviceModelId(Long deviceModelId);

}
