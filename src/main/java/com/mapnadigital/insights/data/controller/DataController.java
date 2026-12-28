package com.mapnadigital.insights.data.controller;

import com.google.gson.reflect.TypeToken;
import com.mapnadigital.insights.common.util.DateTimeUtil;
import com.mapnadigital.insights.data.api.Api;
import com.mapnadigital.insights.data.documentation.DataDocumentation;
import com.mapnadigital.insights.data.dto.data.ExportRequestDto;
import com.mapnadigital.insights.data.dto.data.SignalDto;
import com.mapnadigital.insights.data.dto.data.SignalSelectorDto;
import com.mapnadigital.insights.data.dto.data.ValueDto;
import com.mapnadigital.insights.data.dto.device.DeviceDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.service.impl.BaselineService;
import com.mapnadigital.insights.data.service.impl.DataService;
import com.mapnadigital.insights.web.Base;
import com.mapnadigital.insights.web.annotation.HasAnyRole;
import com.mapnadigital.insights.web.api.ApiService;
import com.mapnadigital.insights.web.dto.ResponseBody;
import com.mapnadigital.insights.web.dto.ResponseEntityTemplate;
import com.mapnadigital.insights.web.enumeration.Role;
import com.mapnadigital.insights.web.util.HttpRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

import static com.mapnadigital.insights.common.util.Constant.*;

/**
 * REST API of the telemetry values.
 * <p>
 * The endpoints are documented with {@code springdoc-openapi}; the documentation lives in
 * {@link DataDocumentation}.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/data")
@RequiredArgsConstructor
public class DataController extends Base implements DataDocumentation {
    private final ApiService apiService;
    private final DataService service;
    private final BaselineService baselineService;
    private final ResponseEntityTemplate responseEntityTemplate;

    @Override
    @PostMapping({"/signal-selector", "get-data"})
    @HasAnyRole({Role.ADMIN, Role.ENGINEER})
    public ResponseBody<?> signalSelector(@Valid @RequestBody SignalSelectorDto dto) {

        List<SignalDto> signalDtos;
        if (dto.getStringSignals() != null && dto.getSignals() == null) {
            signalDtos = Arrays.stream(dto.getStringSignals().split(COMMA)).map(s -> {
                SignalDto signalView = new SignalDto();
                signalView.setTopic(s.split(COLON)[0]);
                signalView.setIsProperty(s.split(COLON)[1]);
                return signalView;
            }).toList();
        } else {
            signalDtos = dto.getSignals();
        }

        for (SignalDto signalDto : signalDtos) {
            String effectiveInterval = DateTimeUtil.resolveEffectiveInterval(signalDto.getInterval(),
                    dto.getStartDate(), dto.getEndDate(), signalDto.getSampleCount());
            String topic = HttpRequest.getUri().endsWith("get-data") ? getTopic(signalDto.getParam(), signalDto.getSerial()) : signalDto.getTopic();
            TopicTreeDto topicTree = service.getTopicTree(topic);
            dto.addValue(ValueDto.builder()
                    .name(signalDto.getTopic())
                    .effectiveInterval(effectiveInterval)
                    .data(service.aggregate(topic, dto.getStartDate(), dto.getEndDate(), effectiveInterval, signalDto))
                    .unit(topicTree.getUnit())
                    .baselineValue(baselineService.getValue(topic, signalDto.getInterval()))
                    .param(signalDto.getParam())
                    .serial(signalDto.getSerial())
                    .build());
        }
        return responseEntityTemplate.response("controller.data.signalSelector.successful.200", dto);
    }

    private String getTopic(String param, String serial) {
        DeviceDto deviceView = apiService.get(Api.DEVICE_FIND_BY_SERIAL,
                List.of(serial), new TypeToken<DeviceDto>() {
                }.getType());

        return String.join(SLASH, deviceView.getDeviceTypeName(), serial, "data", param);
    }

    @Override
    @PostMapping("/signal-selector/export")
    @HasAnyRole(Role.CUSTOMER)
    public ResponseBody<SignalSelectorDto> signalSelectorExport(@Valid @RequestBody SignalSelectorDto view) {

        view.setExportUuid(service.export(ExportRequestDto.builder().startDate(view.getStartDate())
                .endDate(view.getEndDate()).signals(view.getSignals())
                .isPersian(LocaleContextHolder.getLocale().equals(FA_LOCALE)).build()));

        return responseEntityTemplate.response("controller.data.export.successful.200", view);
    }
}
