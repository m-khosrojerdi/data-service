package com.mapnadigital.insights.data.documentation;

import com.mapnadigital.insights.data.dto.topicTree.DateDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDeviceModelRequestDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeDto;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import com.mapnadigital.insights.web.dto.ResponseBody;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;

import java.util.List;

import static com.mapnadigital.insights.web.enumeration.Constant.REALM;
import static com.mapnadigital.insights.web.enumeration.Swagger.ACCESS_TOKEN;
import static com.mapnadigital.insights.web.enumeration.Swagger.LANGUAGE;

/**
 * Swagger/OpenAPI documentation of {@code TopicTreeController}.
 *
 * <p>The documentation lives on this interface so that the controller only handles the requests. Springdoc resolves
 * the annotations declared here through the interface hierarchy of the controller.</p>
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Tag(name = ApiDocumentation.TOPIC_TREE_TAG, description = ApiDocumentation.TOPIC_TREE_TAG_DESCRIPTION)
public interface TopicTreeDocumentation {

    String TAGS_EXAMPLE = """
            {
              "code": 200,
              "message": "The tags of the device model were sent",
              "body": [
                {
                  "id": 31,
                  "code": 31,
                  "topic": "pressure",
                  "path": "lw_boiler/data/pressure",
                  "parentId": 30,
                  "isProperty": 0,
                  "description": "Water pressure",
                  "visible": true,
                  "unit": "bar",
                  "dataType": "Float",
                  "scanRate": "1000",
                  "round": 2,
                  "operator": null,
                  "persist": true,
                  "alarmEvaluation": true,
                  "deviceModel": 12,
                  "hasChildren": false,
                  "children": []
                },
                {
                  "id": 32,
                  "code": 32,
                  "topic": "temperature",
                  "path": "lw_boiler/data/temperature",
                  "parentId": 30,
                  "isProperty": 0,
                  "description": "Water temperature",
                  "visible": true,
                  "unit": "C",
                  "dataType": "Float",
                  "scanRate": "1000",
                  "round": 2,
                  "operator": null,
                  "persist": true,
                  "alarmEvaluation": true,
                  "deviceModel": 12,
                  "hasChildren": false,
                  "children": []
                }
              ]
            }
            """;

    @Operation(
            summary = "Read the root of the topic tree of the caller",
            description = "Returns the root nodes (the device types) of the devices, each one with its `data` "
                    + "children and the serial nodes of the devices. The devices are resolved over REST from "
                    + "`device-service` (`device-get-all`) and every serial node is built by joining the topic of "
                    + "the device type with the serial number of the device; a caller without devices is reported "
                    + "with the business code 9004. When `deviceTypeName` is supplied, only the visible root whose "
                    + "`topic` equals that device type name is returned together with its direct children, which "
                    + "lets the UI load the tags of a device type before assigning one to a device model. Requires "
                    + "one of the ADMIN, CUSTOMER, MANUFACTURE or AGENCY roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Root nodes returned; `body` is the list of roots "
                    + "with their children",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Root tree",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "deviceTypeName", in = ParameterIn.QUERY,
                    description = "Optional name of a device type; when supplied, only the matching root and its "
                            + "direct children are returned",
                    example = "lw_boiler")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> rootTree(String deviceTypeName);

    @Operation(
            summary = "Read the children of a topic tree node",
            description = "Returns the direct children of the node referenced by `parentId`, each one flagged with "
                    + "`hasChildren` so the UI can lazily expand the tree. Only visible nodes are returned. Requires "
                    + "one of the ADMIN, CUSTOMER, MANUFACTURE or AGENCY roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Children returned; `body` is the list of children",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Children of a node",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "parentId", in = ParameterIn.PATH,
                    description = "Identifier of the topic tree node whose children are read",
                    required = true, example = "12")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> childrenTree(Long parentId);

    @Operation(
            summary = "Search the topic tree of the caller",
            description = "Returns the tree of the devices granted to the caller filtered by the given criteria. "
                    + "`serialNumber` matches a part of the serial number, `deviceName` matches a part of the device "
                    + "type name, `description` matches a part of the description of a node and `company` restricts "
                    + "the result to the devices of that company (the caller must be a member of it, otherwise the "
                    + "business code 9006 is returned). Without any criterion the whole tree of the caller is "
                    + "returned. Requires one of the ADMIN, CUSTOMER, MANUFACTURE or AGENCY roles. "
                    + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Matching nodes returned; `body` is the list of roots "
                    + "of the matching sub-trees",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Search result",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "deviceName", in = ParameterIn.QUERY,
                    description = "Part of the device type name", example = "boiler"),
            @Parameter(name = "serialNumber", in = ParameterIn.QUERY,
                    description = "Part of the serial number of the device", example = "LW-0000000001042"),
            @Parameter(name = "description", in = ParameterIn.QUERY,
                    description = "Part of the description of a topic tree node", example = "temperature"),
            @Parameter(name = "company", in = ParameterIn.QUERY,
                    description = "Identifier of the company the devices must belong to", example = "7")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> search(String deviceName, String serialNumber, String description, Long company);

    @Operation(
            summary = "Read the signal topics of a device type",
            description = "Returns the leaf topics of the given device type. When the device type has a hub, the "
                    + "topics of the hub are returned as well (`findHasHubDeviceTypeTopics`), otherwise the whole "
                    + "sub-tree of the device type is read (`findLeafTopics`). The device type is resolved over REST "
                    + "from `device-service`; an unknown device type is reported with the business code 9008. "
                    + "Requires one of the ADMIN or CUSTOMER roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Topics returned; `body` is the list of leaf topics",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Topics of a device type",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "deviceTypeId", in = ParameterIn.QUERY,
                    description = "Identifier of the device type whose topics are read",
                    required = true, example = "12")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> getTopics(Long deviceTypeId);

    @Operation(
            summary = "Read a single topic tree node",
            description = "Returns the node referenced by `id`. This is an internal service-to-service endpoint: "
                    + "`alarm-service` stores only the identifier of the signal (`AlarmDefinition.signalId`) and "
                    + "resolves its topic, unit and description here instead of joining `data_history.topic_tree`. An "
                    + "unknown identifier is reported with the business code 9010. Requires one of the ADMIN, "
                    + "CUSTOMER, MANUFACTURE or AGENCY roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Node returned; `body` is the topic tree node",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Topic tree node",
                                    value = ApiDocumentation.TOPIC_TREE_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "id", in = ParameterIn.PATH,
                    description = "Identifier of the topic tree node", required = true, example = "31")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<TopicTreeDto> getTopic(Long id);

    @Operation(
            summary = "Read several topic tree nodes at once",
            description = "Returns the nodes of the given identifiers in one call. This is an internal "
                    + "service-to-service endpoint used by `alarm-service` to resolve a page of signal identifiers "
                    + "without a JPA relation to `data_history.topic_tree`; unknown identifiers are skipped. Requires one "
                    + "of the ADMIN, CUSTOMER, MANUFACTURE or AGENCY roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Nodes returned; `body` is the list of the nodes that "
                    + "exist",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Topic tree nodes",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "ids", in = ParameterIn.QUERY,
                    description = "Identifiers of the topic tree nodes, repeated or comma separated",
                    required = true, example = "31,32")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> getTopicsByIds(List<Long> ids);

    @Operation(
            summary = "Read every root of the topic tree",
            description = "Returns the root nodes whose topic is the name of a device type, without applying the "
                    + "visibility rules of the caller. The device type names are read over REST from "
                    + "`device-service` (`device-type-get-all-names`), so the module never joins the device type "
                    + "table. Requires the ADMIN role. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Roots returned; `body` is the list of root nodes",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "All roots",
                                    value = ApiDocumentation.TOPIC_TREE_LIST_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> getAllRoot();

    @Operation(
            summary = "Save a tag under a device type",
            description = "Creates the leaf `{deviceTypeName}/data/{tag}`. The missing root "
                    + "(`{deviceTypeName}`) and data (`{deviceTypeName}/data`) nodes are created first, with "
                    + "`isProperty = 0`, `visible = true` (unless supplied) and `logTime` set to now; existing "
                    + "intermediate nodes are "
                    + "reused unchanged. The root and data nodes are structural and do not receive a device model. "
                    + "The `deviceTypeName` is validated over REST from `device-service` (business code 9015), a "
                    + "non-null `deviceModel` is validated through `device-model-get-by-id` (business code 9013) and "
                    + "must belong to the requested device type (business code 9017), and an existing tag path is "
                    + "rejected with the business code 9014. The assignment is stored in the tag-device-model "
                    + "integration table. Requires the ADMIN role. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tag created; `body` is the created leaf",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Created tag",
                                    value = ApiDocumentation.TOPIC_TREE_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @RequestBody(
            required = true,
            description = "Tag to create. `deviceTypeName` and `tag` are mandatory; `description`, `unit`, "
                    + "`dataType` (`Float`, `Integer`, `Boolean`, `String`), `scanRate`, `round` (decimal places), "
                    + "`operator` (`+`, `-`, `*`, `/`, `avg`, `min`, `max`, `sum`, `count`, `last`, `delta`, "
                    + "`stddev`), `visible`, `persistData`, `alarmEvaluation` and `deviceModel` "
                    + "are optional.",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = TopicTreeRequestDto.class),
                    examples = @ExampleObject(name = "New tag",
                            value = ApiDocumentation.TOPIC_TREE_SAVE_REQUEST_EXAMPLE)))
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<TopicTreeDto> save(TopicTreeRequestDto view);

    @Operation(
            summary = "Update a tag under a device type",
            description = "Updates the leaf addressed by `{deviceTypeName}/data/{tag}`. The description, unit "
                    + "and device model assignment are written as received; a null `deviceModel` deletes the "
                    + "assignment and a non-null one is validated over REST from `device-service` (business code "
                    + "9013) and must belong to the requested device type (business code 9017). `dataType`, "
                    + "`scanRate`, `round`, `operator`, `persistData` and `alarmEvaluation` are written when "
                    + "supplied. The `operator` accepts the arithmetic symbols (`+`, `-`, `*`, `/`) and the "
                    + "aggregation functions of `fnc_get_aggr_data` (`avg`, `min`, `max`, `sum`, `count`, `last`, "
                    + "`delta`, `stddev`) case-insensitively; an unknown value is rejected with `400 Bad Request`. "
                    + "When `visible` is "
                    + "supplied and differs, it is cascaded to the direct children. An unknown tag path is reported "
                    + "with the business code 9008. Requires the ADMIN role. "
                    + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tag updated; `body` is the updated leaf",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Updated tag",
                                    value = ApiDocumentation.TOPIC_TREE_EXAMPLE))),
            @ApiResponse(responseCode = "400", description = ApiDocumentation.VALIDATION_400, content = @Content),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @RequestBody(
            required = true,
            description = "Tag to update. `deviceTypeName` and `tag` identify the leaf; `description`, `unit`, "
                    + "`dataType`, `scanRate`, `round`, `operator`, `visible`, `persistData`, `alarmEvaluation` and "
                    + "`deviceModel` are "
                    + "optional. A null `deviceModel` unassigns the tag.",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = TopicTreeRequestDto.class),
                    examples = @ExampleObject(name = "Tag update",
                            value = ApiDocumentation.TOPIC_TREE_UPDATE_REQUEST_EXAMPLE)))
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<TopicTreeDto> update(TopicTreeRequestDto view);

    @Operation(
            summary = "Remove the tag assignments of a device model",
            description = "Internal service-to-service endpoint used by `device-service` before it deletes a device "
                    + "model. Deletes every `topic_tree_device_model` row that references the supplied model. The "
                    + "association is owned by this module, so `device-service` cannot cascade the delete through a "
                    + "database foreign key. Requires the ADMIN role. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Assignments removed; `body` is the number of removed rows",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = Integer.class))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @RequestBody(
            required = true,
            description = "Identifier of the device model whose assignments must be removed.",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = TopicTreeDeviceModelRequestDto.class),
                    examples = @ExampleObject(name = "Device model", value = "{\"deviceModelId\": 12}")))
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<Integer> removeDeviceModelAssignments(TopicTreeDeviceModelRequestDto dto);

    @Operation(
            summary = "Read the tags assigned to a device model",
            description = "Returns the tags of the topic tree that are assigned to the device model referenced by "
                    + "`deviceModelId`. Every entry is a full tree node, so besides the identifier and the name the "
                    + "caller receives the path, the description, the unit and the tag metadata; `deviceModel` is the "
                    + "requested model and `code` mirrors `id`. The assignment is read from "
                    + "`data_history.topic_tree_device_model`, where a tag belongs to one model at most. The list is "
                    + "ordered by tag name and is empty when the model has no tag. Requires one of the ADMIN, "
                    + "CUSTOMER, MANUFACTURE or AGENCY roles. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tags returned; `body` is the list of the assigned tags, "
                    + "empty when the model has no tag",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TopicTreeDto.class),
                            examples = @ExampleObject(name = "Tags of a device model", value = TAGS_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @Parameters({
            @Parameter(name = "deviceModelId", in = ParameterIn.PATH,
                    description = "Identifier of the device model owned by `device-service`",
                    required = true, example = "12")
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<List<TopicTreeDto>> tags(Long deviceModelId);

    @Operation(
            summary = "Read the current date of the server",
            description = "Returns the current date of the server formatted with the UI date pattern "
                    + "(`yyyy-MM-dd`). The UI uses it to initialise the date pickers of the signal selector. "
                    + "Requires one of the ADMIN, CUSTOMER, MANUFACTURE or AGENCY roles. "
                    + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Current date returned",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = DateDto.class),
                            examples = @ExampleObject(name = "Current date",
                                    value = ApiDocumentation.DATE_EXAMPLE))),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE),
            @SecurityRequirement(name = REALM)
    })
    ResponseBody<DateDto> date();
}
