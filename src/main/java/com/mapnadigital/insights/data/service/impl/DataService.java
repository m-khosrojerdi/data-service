package com.mapnadigital.insights.data.service.impl;

import com.mapnadigital.insights.common.execption.ServiceException;
import com.mapnadigital.insights.common.payload.file.FileManagerResponse;
import com.mapnadigital.insights.common.payload.notification.WebSocketMessage;
import com.mapnadigital.insights.common.payload.notification.WebSocketPublishRequest;
import com.mapnadigital.insights.common.util.DateTimeUtil;
import com.mapnadigital.insights.common.util.ExcelUtil;
import com.mapnadigital.insights.common.util.StringUtil;
import com.mapnadigital.insights.common.util.ZipUtil;
import com.mapnadigital.insights.data.dto.data.DataValueDto;
import com.mapnadigital.insights.data.dto.data.ExportDataProjectionDto;
import com.mapnadigital.insights.data.dto.data.ExportRequestDto;
import com.mapnadigital.insights.data.dto.data.SignalDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.repository.DataRepository;
import com.mapnadigital.insights.data.service.IDataService;
import com.mapnadigital.insights.web.client.NotificationApiClient;
import com.mapnadigital.insights.web.file.FileManagerTemplate;
import com.mapnadigital.insights.web.util.HttpRequest;
import com.mapnadigital.insights.web.util.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.mapnadigital.insights.common.util.Constant.*;
import static com.mapnadigital.insights.common.util.StringUtil.isNullOrBlank;
import static com.mapnadigital.insights.data.util.Constant.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataService implements IDataService {

    private final FileManagerTemplate fileManagerTemplate;
    private final NotificationApiClient notificationApiClient;
    private final JwtTokenProvider jwtTokenProvider;
    private final TopicTreeService topicTreeService;
    private final DataRepository dataRepository;
    private final JmsTemplate jmsTemplate;

    public List<DataValueDto> aggregate(String topic, String startDate, String endDate, String effectiveInterval, SignalDto signalDTO) {
        try {
            signalDTO.setTopic(topic);
            resolveProperty(signalDTO);
            return (dataRepository.aggregate(signalDTO.getTopic(), startDate, endDate, signalDTO.getIsProperty(),
                    effectiveInterval,
                    signalDTO.getAggregation()))
                    .stream().map(dataProjection -> new DataValueDto(dataProjection.getDateTime().toString(),
                            decorateValue(signalDTO.getTopic(), dataProjection.getValue()))).toList();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw new ServiceException("service.common.databaseError.9003");
        }
    }

    private Double decorateValue(String topic, Double value) {
        return topic.matches(SIGNAL_SELECTOR_KILO_TOPICS_REGEX) ? value / 1_000 : value;
    }

    @Override
    public String export(ExportRequestDto exportRequest) {

        String uuid = UUID.randomUUID().toString();
        exportRequest.setUuid(uuid);
        exportRequest.setUsername(HttpRequest.getUsername());
        /* capture the JWT now: the asynchronous consumer has no request context to read it from */
        exportRequest.setToken(jwtTokenProvider.parseJwt(HttpRequest.request()));
        jmsTemplate.convertAndSend(SIGNAL_SELECTOR_EXPORT_CONSUMER_QUEUE_NAME, exportRequest);
        return uuid;
    }

    private void resolveProperty(SignalDto signalDTO) {

        if (signalDTO.getIsProperty() == null) {
            return;
        }

        if (signalDTO.getIsProperty().equals("0")) {
            signalDTO.setIsProperty(null);
        } else if (signalDTO.getIsProperty().equals("1")) {
            Pattern pattern = Pattern.compile("\"\\w+\"");
            Matcher matcher = pattern.matcher(signalDTO.getTopic());
            if (matcher.find()) {
                signalDTO.setIsProperty(matcher.group().replaceAll("\"", ""));
                signalDTO.setTopic(signalDTO.getTopic().replace("/{" + matcher.group() + "}", ""));
            }
        }
    }

    @JmsListener(destination = SIGNAL_SELECTOR_EXPORT_CONSUMER_QUEUE_NAME,
            concurrency = SIGNAL_SELECTOR_EXPORT_CONSUMER_QUEUE_CONCURRENCY)
    public void consumeExportRequestView(ExportRequestDto exportRequest) throws Exception {

        FileManagerResponse file;

        try {
            Workbook workbook = createExcel(exportRequest);

            file = fileManagerTemplate.upload(ZipUtil.toZip(ExcelUtil.toBytes(workbook),
                    SIGNAL_SELECTOR_EXCEL_FILE_NAME), SIGNAL_SELECTOR_EXCEL_ZIP_FILE_NAME);
        } catch (Exception e) {
            publish(exportRequest, SIGNAL_SELECTOR_EXPORT_ERROR_WEBSOCKET_TYPE, e.getMessage());
            throw new Exception(e);
        }

        publish(exportRequest, SIGNAL_SELECTOR_EXPORT_WEBSOCKET_TYPE,
                ExportRequestDto.builder().uuid(exportRequest.getUuid()).file(file).build());
    }

    /**
     * Pushes the outcome of an export to the requesting client through the centralized
     * WebSocket infrastructure of {@code notification-service}.
     *
     * @param exportRequest the consumed export request, carrying the target user and its JWT
     * @param type          the message type the client dispatches on
     * @param payload       the payload of the message
     */
    private void publish(ExportRequestDto exportRequest, String type, Object payload) {
        notificationApiClient.publish(WebSocketPublishRequest.builder()
                .usernames(List.of(exportRequest.getUsername()))
                .message(WebSocketMessage.builder().type(type).payload(payload).build())
                .build(), exportRequest.getToken());
    }

    private Workbook createExcel(ExportRequestDto exportRequest) {
        Workbook workbook = new XSSFWorkbook();
        for (SignalDto signalDTO : exportRequest.getSignals()) {
            resolveProperty(signalDTO);
            List<ExportDataProjectionDto> data = dataRepository.aggregate(
                            signalDTO.getTopic(), exportRequest.getStartDate(), exportRequest.getEndDate(), signalDTO.getIsProperty(), signalDTO.getInterval(), signalDTO.getAggregation())
                    .stream().map(dataProjection -> {
                        String[] dateTime = (exportRequest.getIsPersian() ? DateTimeUtil.toJalaliDateTime(Timestamp.valueOf(dataProjection.getDateTime()), ZoneId.systemDefault()) : dataProjection.getDateTime().toString()).split(SPACE);
                        return ExportDataProjectionDto.builder()
                                .date(dateTime[0])
                                .time(dateTime[1])
                                .value(decorateValue(signalDTO.getTopic(), dataProjection.getValue())).build();
                    }).toList();
            TopicTreeDto topicTree = getTopicTree(signalDTO.getTopic());
            String sheetName = StringUtil.keepLeading(StringUtil.get(topicTree.getDescription()).orElse(topicTree.getTopic()), 24) +
                    DASH +
                    StringUtil.keepTrailing(signalDTO.getTopic().replaceFirst("[^/]+/([^/]+)(?:/[^/]+){2}", "$1"), 6);
            ExcelUtil.createSheet(workbook, SIGNAL_SELECTOR_EXCEL_COLUMNS.stream()
                            .map(s -> new ExcelUtil.FieldSet(s.split(COLON)[0], s.split(COLON)[1], s.contains("value") && !isNullOrBlank(topicTree.getUnit()) ? topicTree.getUnit() : null)).toList(),
                    data, sheetName, exportRequest.getIsPersian());
        }
        return workbook;
    }

    public TopicTreeDto getTopicTree(String topic) {
        return topicTreeService.findByPath(topic.replaceFirst("(/[^/]+){2}", "$1"));
    }

}
