package com.mapnadigital.insights.data.repository;

import com.mapnadigital.insights.data.model.entity.TopicTree;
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

    /**
     * Reads the tags assigned to a device model.
     * <p>
     * The nodes are fetched by a join, so the lazy {@code topicTree} of every assignment is read in the same statement
     * instead of one query per row. {@code hasChildren} is evaluated by the query, because the assigned tags are
     * leaves and the UI must not try to expand them.
     *
     * @param deviceModelId the identifier of the device model
     * @return the assigned tag nodes, ordered by name
     */
    @Query("""
            select new com.mapnadigital.insights.data.model.entity.TopicTree(
                t, (select count(c) > 0 from TopicTree c where c.parent = t))
            from TopicTreeDeviceModel a
            join a.topicTree t
            where a.deviceModelId = :deviceModelId
            order by t.topic asc
            """)
    List<TopicTree> findTopicTreesByDeviceModelId(@Param("deviceModelId") Long deviceModelId);

}
