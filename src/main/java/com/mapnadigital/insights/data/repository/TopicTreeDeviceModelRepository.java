package com.mapnadigital.insights.data.repository;

import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TopicTreeDeviceModelRepository extends JpaRepository<TopicTreeDeviceModel, Long> {

    Optional<TopicTreeDeviceModel> findByTopicTreeId(Long topicTreeId);

    List<TopicTreeDeviceModel> findAllByTopicTreeIdIn(List<Long> topicTreeIds);

    @Modifying
    @Query("delete from TopicTreeDeviceModel a where a.deviceModelId = :deviceModelId")
    Integer deleteAllByDeviceModelId(@Param("deviceModelId") Long deviceModelId);

}
