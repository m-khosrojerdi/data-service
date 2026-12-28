package com.mapnadigital.insights.data.api.device;

import com.google.gson.reflect.TypeToken;
import com.mapnadigital.insights.data.api.Api;
import com.mapnadigital.insights.data.api.dto.device.DeviceModelDto;
import com.mapnadigital.insights.web.api.ApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reads device models of {@code device-service} over REST.
 * <p>
 * Device models belong to {@code device-service}, so an assignment of a topic-tree tag stores only the
 * identifier of the model; the identifier is validated here instead of a JPA relation.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceModelApi {

    private final ApiService apiService;

    /**
     * Resolves a device model by its identifier.
     *
     * @param id identifier of the device model
     * @return the model, or {@code null} when device-service cannot resolve it
     */
    public DeviceModelDto findById(Long id) {
        try {
            return apiService.get(Api.DEVICE_MODEL_GET_BY_ID,
                    List.of(id.toString()),
                    new TypeToken<DeviceModelDto>() {
                    }.getType());
        } catch (Exception e) {
            log.warn("could not read the device model {} of device-service: {}", id, e.getMessage());
            return null;
        }
    }

}
