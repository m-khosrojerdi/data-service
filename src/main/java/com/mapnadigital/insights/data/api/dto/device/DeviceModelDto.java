package com.mapnadigital.insights.data.api.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Read model of a device model received from {@code device-service}.
 * <p>
 * It is a plain payload with no persistence meaning: the topic tree only needs the identifier to validate
 * that the model selected for an assignment exists. The descriptive fields are carried so the payload can
 * be extended without another read model.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceModelDto implements Serializable {

    /**
     * Identifier of the device model.
     */
    private Long id;

    /**
     * Name of the model.
     */
    private String model;

    /**
     * Identifier of the device type the model belongs to.
     */
    private Long deviceTypeId;

    /**
     * Name of the device type the model belongs to.
     */
    private String deviceTypeName;

}
