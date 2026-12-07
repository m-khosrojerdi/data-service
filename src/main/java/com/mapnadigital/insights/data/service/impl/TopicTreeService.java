package com.mapnadigital.insights.data.service.impl;

import com.google.gson.reflect.TypeToken;
import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.data.api.ApiClient;
import com.mapnadigital.insights.data.api.DeviceModelClient;
import com.mapnadigital.insights.data.api.DeviceTypeClient;
import com.mapnadigital.insights.data.dto.company.CompanyDto;
import com.mapnadigital.insights.data.dto.device.DeviceDto;
import com.mapnadigital.insights.data.dto.device.DeviceTypeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import com.mapnadigital.insights.data.mapper.TopicTreeMapper;
import com.mapnadigital.insights.data.model.entity.TopicTree;
import com.mapnadigital.insights.data.model.entity.TopicTreeDeviceModel;
import com.mapnadigital.insights.data.repository.TopicTreeDeviceModelRepository;
import com.mapnadigital.insights.data.repository.TopicTreeRepository;
import com.mapnadigital.insights.data.service.ITopicTreeDeviceModelService;
import com.mapnadigital.insights.data.service.ITopicTreeService;
import com.mapnadigital.insights.web.Base;
import com.mapnadigital.insights.web.api.ApiService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;

import static com.mapnadigital.insights.common.util.Constant.SLASH;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class TopicTreeService extends Base implements ITopicTreeService {

    private static final Type SERIAL_NUMBERS_TYPE = new TypeToken<List<DeviceDto>>() {
    }.getType();
    private final TopicTreeRepository repository;
    private final TopicTreeDeviceModelRepository assignmentRepository;
    private final ITopicTreeDeviceModelService topicTreeDeviceModelService;
    private final ApiService apiService;
    private final DeviceTypeClient deviceTypeClient;
    private final DeviceModelClient deviceModelClient;

    @Override
    public List<TopicTreeDto> findParentsTree() {
        List<DeviceDto> devices = apiService.get(ApiClient.DEVICE_GET_ALL, SERIAL_NUMBERS_TYPE);
        if (devices == null || devices.isEmpty()) {
            throw new ServiceException("service.topicTree.common.emptyDevices.9004");
        }
        return findTopicTrees(devices);
    }

    @Override
    public List<TopicTreeDto> findTopicsByDeviceType(Long deviceTypeId) {

        DeviceTypeDto deviceType = apiService.get(ApiClient.DEVICE_TYPE_GET_BY_ID,
                List.of(deviceTypeId.toString()),
                new TypeToken<DeviceTypeDto>() {
                }.getType());
        if (deviceType == null) {
            throw new ServiceException("service.topicTree.common.deviceType.9008");
        }

        List<TopicTree> topics;
        if (deviceType.getHasHub()) {
            DeviceTypeDto hubDeviceType = apiService.get(ApiClient.DEVICE_TYPE_GET_BY_ID,
                    List.of(deviceType.getHubId().toString()),
                    new TypeToken<DeviceTypeDto>() {
                    }.getType());
            topics = repository.findHasHubDeviceTypeTopics(deviceType.getName(), hubDeviceType.getName() + "/data%");
        } else {
            topics = repository.findLeafTopics(deviceType.getName());
        }
        return toDtos(topics);
    }

    @Override
    public TopicTreeDto save(TopicTreeRequestDto dto) {
        String deviceTypeName = dto.getDeviceTypeName();
        String tag = dto.getTag();

        if (!deviceTypeClient.findAllNames().contains(deviceTypeName)) {
            throw new ServiceException("service.topicTree.save.deviceTypeNotFound.9015");
        }
        validateDeviceModel(dto.getDeviceModel(), deviceTypeName);

        String dataPath = deviceTypeName + SLASH + "data";
        String leafPath = dataPath + SLASH + tag;
        if (repository.findByPath(leafPath).isPresent()) {
            throw new ServiceException("service.topicTree.save.duplicateTopic.9014");
        }

        Date now = new Date();
        TopicTree dataNode = repository.findByPath(dataPath).orElseGet(() -> {
            TopicTree root = repository.findByPath(deviceTypeName).orElseGet(() -> {
                TopicTree entity = new TopicTree();
                entity.setTopic(deviceTypeName);
                entity.setIsProperty(0);
                entity.setDescription(deviceTypeName);
                entity.setLogTime(now);
                entity.setPath(deviceTypeName);
                entity.setIsVisible(true);
                return repository.save(entity);
            });
            TopicTree entity = new TopicTree();
            entity.setTopic("data");
            entity.setParent(root);
            entity.setIsProperty(0);
            entity.setDescription("data");
            entity.setLogTime(now);
            entity.setPath(dataPath);
            entity.setIsVisible(true);
            return repository.save(entity);
        });

        TopicTree leaf = new TopicTree();
        leaf.setTopic(tag);
        leaf.setParent(dataNode);
        leaf.setIsProperty(0);
        leaf.setDescription(dto.getDescription());
        leaf.setLogTime(now);
        leaf.setPath(leafPath);
        leaf.setIsVisible(dto.getVisible() == null || dto.getVisible());
        leaf.setUnit(dto.getUnit());
        leaf.setDataType(dto.getDataType());
        leaf.setScanRate(dto.getScanRate());
        leaf.setPersistData(dto.getPersistData());
        leaf.setAlarmEvaluation(dto.getAlarmEvaluation());
        try {
            TopicTree saved = repository.save(leaf);
            replaceDeviceModel(saved, dto.getDeviceModel());
            return toDto(saved);
        } catch (Exception e) {
            throw new ServiceException("service.topicTree.update.databaseError.9012");
        }
    }

    @Override
    public TopicTreeDto update(TopicTreeRequestDto dto) {
        String path = dto.getDeviceTypeName() + SLASH + "data" + SLASH + dto.getTag();
        var entity = repository.findByPath(path).orElseThrow(
                () -> new ServiceException("service.topicTree.update.notFound.9008")
        );
        validateDeviceModel(dto.getDeviceModel(), dto.getDeviceTypeName());
        entity.setDescription(dto.getDescription());
        if (dto.getVisible() != null && !dto.getVisible().equals(entity.getIsVisible())) {
            var children = repository.findAllByParent(entity.getId());
            children.forEach(child -> child.setIsVisible(dto.getVisible()));
            repository.saveAll(children);
            entity.setIsVisible(dto.getVisible());
        }
        entity.setUnit(dto.getUnit());
        if (dto.getDataType() != null) {
            entity.setDataType(dto.getDataType());
        }
        if (dto.getScanRate() != null) {
            entity.setScanRate(dto.getScanRate());
        }
        if (dto.getPersistData() != null) {
            entity.setPersistData(dto.getPersistData());
        }
        if (dto.getAlarmEvaluation() != null) {
            entity.setAlarmEvaluation(dto.getAlarmEvaluation());
        }
        try {
            TopicTree saved = repository.save(entity);
            replaceDeviceModel(saved, dto.getDeviceModel());
            return toDto(saved);
        } catch (Exception e) {
            throw new ServiceException("service.topicTree.update.databaseError.9012");
        }
    }

    @Override
    public int removeDeviceModelAssignments(Long deviceModelId) {
        if (deviceModelId == null) {
            throw new ServiceException("service.topicTree.deviceModelAssignment.invalid.9018");
        }
        return topicTreeDeviceModelService.deleteAllByDeviceModelId(deviceModelId);
    }

    private TopicTreeDto toDto(TopicTree entity) {
        TopicTreeDto dto = map(TopicTreeMapper.class).sourceToTarget(entity);
        assignmentRepository.findByTopicTreeId(entity.getId())
                .ifPresent(assignment -> dto.setDeviceModel(assignment.getDeviceModelId()));
        return dto;
    }

    private List<TopicTreeDto> toDtos(List<TopicTree> entities) {
        if (entities == null || entities.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Long> assignments = assignmentRepository
                .findAllByTopicTreeIdIn(entities.stream().map(TopicTree::getId).toList())
                .stream()
                .collect(Collectors.toMap(
                        assignment -> assignment.getTopicTree().getId(),
                        TopicTreeDeviceModel::getDeviceModelId,
                        (first, ignored) -> first));
        return entities.stream().map(entity -> {
            TopicTreeDto dto = map(TopicTreeMapper.class).sourceToTarget(entity);
            dto.setDeviceModel(assignments.get(entity.getId()));
            return dto;
        }).collect(Collectors.toList());
    }

    private void validateDeviceModel(Long deviceModelId, String deviceTypeName) {
        if (deviceModelId == null) {
            return;
        }
        var model = deviceModelClient.findById(deviceModelId);
        if (model == null) {
            throw new ServiceException("service.topicTree.update.deviceModelNotFound.9013");
        }
        if (model.getDeviceTypeName() == null
                || !model.getDeviceTypeName().equalsIgnoreCase(deviceTypeName)) {
            throw new ServiceException("service.topicTree.save.deviceModelTypeMismatch.9017");
        }
    }

    private void replaceDeviceModel(TopicTree topicTree, Long deviceModelId) {
        var existing = assignmentRepository.findByTopicTreeId(topicTree.getId());
        if (deviceModelId == null) {
            existing.ifPresent(assignmentRepository::delete);
            return;
        }
        TopicTreeDeviceModel assignment = existing.orElseGet(() -> {
            TopicTreeDeviceModel created = new TopicTreeDeviceModel();
            created.setTopicTree(topicTree);
            return created;
        });
        assignment.setDeviceModelId(deviceModelId);
        assignmentRepository.save(assignment);
    }

    @Override
    public List<TopicTreeDto> findChildrenTreeFromParent(Long parentId) {
        var entities = repository.findAllByParent(parentId);
        return toDtos(entities)
                .stream().peek(dto -> dto.setCode(dto.getId())).toList();
    }

    @Override
    public List<TopicTreeDto> findRootTreeByDeviceTypeName(String deviceTypeName) {
        if (deviceTypeName == null || deviceTypeName.isBlank()) {
            return List.of();
        }
        var roots = repository.findAllByTopicAndParentIsNull(List.of(deviceTypeName),
                Sort.by("description").ascending());
        return roots.stream().map(root -> {
            var dto = toDto(root);
            dto.setCode(root.getId());
            dto.setChildren(findChildrenTreeFromParent(root.getId()));
            return dto;
        }).toList();
    }

    @Override
    public List<TopicTreeDto> findBySerialOrDescription(String deviceName, String serialNumber, String description,
                                                        Long companyId) {
        List<CompanyDto> companies;
        if (companyId != null) {
            companies = apiService.get(ApiClient.USER_GET_COMPANY, new TypeToken<List<CompanyDto>>() {
            }.getType());
            if (companies.stream().noneMatch(company -> company.getId().equals(companyId))) {
                throw new ServiceException("service.topicTree.common.notExistsMembersInThisCompany.9006");
            }
        }
        List<DeviceDto> devices = apiService.get(ApiClient.USER_GET_ALL_SERIAL_NUMBER_BY_ACCESS_LEVEL, SERIAL_NUMBERS_TYPE);
        if (devices == null || devices.isEmpty()) {
            throw new ServiceException("service.topicTree.common.emptyDevices.9004");
        }
        if (companyId != null) {
            devices = devices.stream().filter(device -> device.getCompany() == companyId).toList();
            if (devices.isEmpty()) {
                return List.of();
            }
        }
        if (serialNumber == null && deviceName == null && description == null) {
            return findTopicTrees(devices);
        } else if (serialNumber != null && !serialNumber.isEmpty()) {
            var searchDevices = devices.stream().filter(device ->
                    device.getSerialNumber().contains(serialNumber)
            ).toList();
            if (searchDevices.isEmpty()) {
                throw new ServiceException("service.topicTree.findBySerialOrDescription.serialNumberNotExists.9005");
            }
            return findTopicTrees(searchDevices);

        } else if (deviceName != null && !deviceName.isEmpty()) {
            var searchDevices = devices.stream().filter(device ->
                    (device.getDeviceTypeName() != null && contains(device.getDeviceTypeName(), deviceName)) ||
                            (device.getHubDeviceTypeName() != null && contains(device.getHubDeviceTypeName(), deviceName))
            ).toList();

            return findTopicTrees(searchDevices);
        } else if (description != null && !description.isEmpty()) {
            var entities = repository.findByDescription(description);
            var deviceTypeNames = devices.stream().map(DeviceDto::getDeviceTypeName).toList();
            var finalTopicTrees = new ArrayList<TopicTree>();
            for (var entity : entities) {
                if (deviceTypeNames.contains(entity.getPath().split(SLASH)[0])) {
                    finalTopicTrees.add(entity);
                    findAllParentsOfThisTopic(entity.getParent(), finalTopicTrees); // Use finalTopicTrees instead of entities
                }

            }
            var dto = generateParentTree(toDtos(finalTopicTrees), devices);
            devices.clear();
            return dto;
        }
        return List.of();
    }

    private void findAllParentsOfThisTopic(TopicTree parent, List<TopicTree> rootTopicTrees) {
        var entity = repository.findById(parent.getId());
        if (entity.isEmpty()) {
            return;
        }
        if (!rootTopicTrees.stream().map(TopicTree::getId).toList().contains(entity.get().getId())) {
            rootTopicTrees.add(entity.get());
        }
        if (parent.getParent() != null) {
            findAllParentsOfThisTopic(parent.getParent(), rootTopicTrees);
        }
    }

    private List<TopicTreeDto> findTopicTrees(List<DeviceDto> devices) {
        var deviceTypeNames = devices.stream()
                .map(device -> device.getHubDeviceTypeName() != null ?
                        device.getHubDeviceTypeName() :
                        device.getDeviceTypeName()
                )
                .collect(Collectors.toSet());
        var sort = Sort.by("description").ascending();
        var rootTopicTrees = repository.findAllByTopicAndParentIsNull(deviceTypeNames.stream().toList(), sort);
        rootTopicTrees.addAll(
                //find all TopicTrees that have `data` values
                repository.findAllByTopicIsDataAndParent(rootTopicTrees.stream().map(TopicTree::getId).toList(), "%alarm%", sort));
        return generateParentTree(toDtos(rootTopicTrees), devices);
    }

    private List<TopicTreeDto> generateParentTree(List<TopicTreeDto> dtos, List<DeviceDto> deviceViews) {
        // Step 1: Create a map of ID to TreeNode (optimized to avoid parsing String -> Long multiple times)
        var nodes = dtos.stream()
                .collect(Collectors.toMap(
                                TopicTreeDto::getId,
                                row -> row
                        )
                );
        dtos.clear();

        var topicTreesThatAreData = nodes.values().stream()
                .filter(node -> "data".equals(node.getTopic()))
                .toList();

        var countId = nodes.keySet().stream()
                .max(Long::compareTo)
                .orElse(1000L) + 1;

        for (var device : deviceViews) {
            var id = countId++;
            var cloneId = countId++;

            // The serial node is the join of the device type (the root topic) and the serial number of the device.
            var deviceTypeName = device.getHubDeviceTypeName() != null
                    ? device.getHubDeviceTypeName()
                    : device.getDeviceTypeName();

            // Initialize serial TopicTree node
            var serialNode = TopicTreeDto.builder()
                    .id(id)
                    .topic(device.getSerialNumber())
                    .path(deviceTypeName + SLASH + device.getSerialNumber())
                    .isProperty(0)
                    .hasChildren(true)
                    .build();

            // Find the corresponding data node using a more efficient method
            var foundDataNode = topicTreesThatAreData.stream()
                    .filter(node -> node.getPath().contains(device.getDeviceTypeName() + SLASH) ||
                            (device.getHubDeviceTypeName() != null &&
                                    node.getPath().contains(device.getHubDeviceTypeName() + SLASH)))
                    .findFirst();

            foundDataNode.ifPresent(dataNode -> {
                var cloneDataNode = dataNode.clone();
                var rootId = cloneDataNode.getParentId();

                cloneDataNode.setCode(cloneDataNode.getId());
                cloneDataNode.setId(cloneId);
                cloneDataNode.setParentId(id);

                // Attach the serial node as a child to the data node
                serialNode.setParentId(rootId);

                nodes.put(cloneDataNode.getId(), cloneDataNode);
                nodes.put(serialNode.getId(), serialNode);
            });
        }
        topicTreesThatAreData.forEach(node -> nodes.remove(node.getId()));

        var topicTrees = new ArrayList<TopicTreeDto>();
        for (var row : nodes.values()) {
            var parentId = row.getParentId();

            if (parentId == null) {
                topicTrees.add(row); // Directly add to root if topic matches
            } else {
                // Link parent to child (handle null safety)
                Optional.ofNullable(nodes.get(parentId))
                        .ifPresent(parentNode -> parentNode.addChild(row));
            }
        }
        topicTrees.sort(Comparator.comparing(d -> d.getDescription() != null ? d.getDescription() : d.getTopic()));
        return topicTrees;
    }

    private boolean contains(String str1, String str2) {
        return str1.toLowerCase().contains(str2.toLowerCase()) || str1.toLowerCase().contains(str2) ||
                str1.contains(str2.toLowerCase());
    }

    @Override
    public TopicTreeDto findByPath(String path) {
        return toDto(
                repository.findByPath(path).orElseThrow(() -> new ServiceException("service.topicTree.notFound.9010"))
        );
    }

    @Override
    public TopicTreeDto findTopicsById(Long id) {
        return toDto(
                repository.findById(id).orElseThrow(() -> new ServiceException("service.topicTree.notFound.9010")));
    }

    @Override
    public List<TopicTreeDto> findTopicsByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return toDtos(repository.findAllById(ids));
    }

    @Override
    public List<TopicTreeDto> findAllRoot() {
        List<String> deviceTypeNames = deviceTypeClient.findAllNames();
        if (deviceTypeNames.isEmpty()) {
            return List.of();
        }
        return toDtos(repository.findAllRoot(deviceTypeNames));
    }
}
