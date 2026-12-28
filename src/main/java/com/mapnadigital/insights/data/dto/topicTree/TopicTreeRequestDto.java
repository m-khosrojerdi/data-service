package com.mapnadigital.insights.data.dto.topicTree;

import com.mapnadigital.insights.data.enumeration.DataType;
import com.mapnadigital.insights.data.enumeration.Operator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Request contract used to save or update a topic-tree tag.
 * <p>
 * The tag is addressed by the name of its device type and its own name: the save endpoint creates the
 * missing root ({@code {deviceTypeName}}) and data ({@code {deviceTypeName}/data}) nodes, and both
 * endpoints resolve the leaf by {@code {deviceTypeName}/data/{tag}}.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "TopicTreeRequest", description = "Tag definition addressed by device type and tag name.")
public class TopicTreeRequestDto implements Serializable {

    @NotBlank
    @Schema(description = "Name of the device type, used as the root topic", example = "ls_bs")
    private String deviceTypeName;

    @NotBlank
    @Schema(description = "Tag/topic name of the leaf", example = "acptt")
    private String tag;

    @Schema(description = "Description of the tag", example = "سنسور دما")
    private String description;

    @Schema(description = "Unit of the tag", example = "k")
    private String unit;

    @Schema(description = "Data type of the tag", example = "Float")
    private DataType dataType;

    @Schema(description = "Scan rate of the tag", example = "1000")
    private String scanRate;

    @Min(0)
    @Schema(description = "Number of decimal places the value of the tag is rounded to; `0` means an integer value",
            example = "2")
    private Integer round;

    @Schema(description = "Operator of the tag: the arithmetic symbols `+`, `-`, `*`, `/` or the aggregation "
            + "functions `avg`, `min`, `max`, `sum`, `count`, `last`, `delta`, `stddev` (case-insensitive, stored "
            + "in lowercase)", example = "*",
            allowableValues = {"+", "-", "*", "/", "avg", "min", "max", "sum", "count", "last", "delta", "stddev"})
    private Operator operator;

    @Schema(description = "Whether the tag is visible in the UI", example = "true")
    private Boolean visible;

    @Schema(description = "Whether the tag data is persisted", example = "true")
    private Boolean persistData;

    @Schema(description = "Whether the tag takes part in alarm evaluation", example = "true")
    private Boolean alarmEvaluation;

    @Schema(description = "Identifier of the assigned device model; `null` means unassigned", example = "10")
    private Long deviceModel;

}
