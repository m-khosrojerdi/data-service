package com.mapnadigital.insights.data.dto.topicTree;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Request contract of the internal cleanup endpoint that removes the tag assignments of a device model.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "TopicTreeDeviceModelRequest",
        description = "Identifier of the device model whose topic-tree assignments must be removed.")
public class TopicTreeDeviceModelRequestDto implements Serializable {

    @Schema(description = "Identifier of the device model", example = "12")
    private Long deviceModelId;

}
