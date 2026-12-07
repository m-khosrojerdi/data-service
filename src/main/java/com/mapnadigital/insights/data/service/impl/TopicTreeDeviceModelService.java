package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import com.mapnadigital.insights.data.repository.TopicTreeDeviceModelRepository;
import com.mapnadigital.insights.data.service.ITopicTreeDeviceModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicTreeDeviceModelService implements ITopicTreeDeviceModelService {

    private final TopicTreeDeviceModelRepository repository;

    @Override
    public TopicTreeDeviceModel findByTopicTreeId(Long topicTreeId) {
        return repository.findByTopicTreeId(topicTreeId).orElseThrow(
                () -> new ServiceException("")
        );
    }

    @Override
    public List<TopicTreeDeviceModel> findAllByTopicTreeIdIn(List<Long> topicTreeIds) {
        return repository.findAllByTopicTreeIdIn(topicTreeIds);
    }

    @Override
    public Integer deleteAllByDeviceModelId(Long deviceModelId) {
        return repository.deleteAllByDeviceModelId(deviceModelId);
    }

}
