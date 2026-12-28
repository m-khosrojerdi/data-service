# Repository instructions

`README.md` is the source of truth for the service architecture, contracts and
runtime behavior. Read the relevant sections before making changes and follow
these rules when implementing anything in this repository.

## Architecture and layering

- Follow the flow `controller -> service interface -> service implementation -> repository -> entity/projection`.
- Whenever an entity is defined, create its matching layers named after the
  entity: `model/entity/Entity.java`, `repository/EntityRepository`,
  `service/IEntityService`, `service/impl/EntityService` and
  `controller/EntityController`. For example, `Device` requires
  `DeviceRepository`, `IDeviceService`, `DeviceService` and `DeviceController`.
- Model classes live under `model/`. When the project uses both database
  entities and database views/projections, define `model/entity` and
  `model/view` subpackages and place the matching entity/view classes in each
  one; do not use a separate top-level `entity` package.
- Each controller communicates only with its own entity's service through the
  service interface: `EntityController -> IEntityService`. Each service
  implementation communicates only with its own entity's repository:
  `EntityService -> EntityRepository`.
- A controller must never call another entity's service directly. It must call
  its own service; that service calls the other entity's service, incorporates
  the result into its own business logic, and returns the final response/DTO
  to its controller.
- A service must never call another entity's repository directly. It must call
  the other entity's service interface and incorporate the result into its own
  logic. Every service talks only to its own repository.
- Controllers extend `map-web`'s `Base`, return the standard envelope, bind and
  validate request DTOs (`@Valid`) or query parameters, and contain no business
  logic or entity mapping.
- Service interfaces live in `service`; implementations live in `service/impl`.
  Public service contracts must return DTOs or projections, never JPA entities.
  Use mappers (`mapper/*Mapper`) or repository projections instead.
- Keep transaction boundaries on services (`@Transactional` where state changes).
- Repositories live in `repository`; hand-written repository implementations live
  in `repository/impl`.
- Large query results must use projections (`DataValueDto` on the chart path,
  `ExportDataProjectionDto` on the export path), not entity lists.
- Cross-module calls go through REST clients under `api` using endpoint
  constants from `api/Api`. Never join another service's tables or import
  another module's entities; store only plain identifiers for foreign domains
  (`Baseline.deviceId`, `TopicTreeDeviceModel.deviceModelId`).

## External REST APIs

- Outbound REST calls to external services must be implemented under `api/`.
  A controller must never call an external REST API directly; its own service
  calls the matching `api` class and incorporates the result into its logic.
- Organize `api` classes in a package per external service/API matching the
  external API's Swagger grouping (for example `api/device/DeviceTypeApi` and
  `api/device/DeviceModelApi`). Implement the external client in that package.
- Request and response payloads of external REST APIs must live under
  `api/dto/<domain>` (for example `api/dto/device/DeviceTypeDto`). They must
  never be placed in the project's own `dto` package.
- Use `ApiService` with endpoint key constants from `api/Api` (for example
  `Api.DEVICE_TYPE_GET_ALL_NAMES`); do not hard-code external URLs.

## DTO and naming conventions

- Place wire contracts under `com.mapnadigital.insights.data.dto.<domain>` and
  end every contract name with `Dto`.
- Name mappers `*DtoMapper` or follow the existing `TopicTreeMapper` convention.
  Do not reintroduce removed `*DTO` / `*View` types.
- Add bean-validation annotations to request DTOs and preserve existing JSON
  property names and contract fields unless an explicit breaking change is
  requested.
- Add `@Schema` on new or changed DTO types and fields: description, example,
  `requiredMode` for mandatory fields, and `accessMode = READ_ONLY` for
  server-filled fields (`id`, `values`, `exportUuid`).
- Keep `TopicTreeDto.getChildren()` never returning `null`; leaf nodes must still
  serialize an empty `children` array.
- Use strong enums for constrained values (for example `Operator`) with
  symbol/canonical conversion (`getSymbol`, `fromSymbol`, `JpaConverter`) and
  store canonical database values (operator symbols, lowercase aggregation
  names). `round` must be `>= 0`; invalid values return `400 Bad Request`.

## Validation and mapping

- Initial API input validation that does not require database access must be
  performed inside the controller endpoint method (for example `@Valid` and
  request constraints). Do not move basic input validation into services.
- Service-layer validation that requires persistence or cross-entity checks must
  be performed in the service using its own repository or the other entity's
  service interface. Controllers must not query repositories or other services
  for validation.
- Service inputs may be DTOs or individual parameters. Whenever a service accepts
  a DTO, convert it to the target entity with MapStruct before persisting or
  applying business logic; do not hand-map DTO fields to entities in the service.
- Every mapper must extend `BaseMapper<Entity, Dto>`
  (`com.mapnadigital.insights.common.mapper.BaseMapper`). Override
  `sourceToTarget` / `targetToSource` and declare `@Mapping` there whenever a DTO
  property and an entity property differ or need conversion; all
  DTO <-> Entity mapping belongs in the corresponding mapper.
- Before returning to a controller, a service must convert its own entity to a
  DTO through its mapper and return the DTO (or projection), never the entity.

## HTTP API and OpenAPI documentation

- Preserve existing paths, gateway prefixes (`/data/**`, `/topic-tree/**`,
  `/baseline/**`, `/offline-data/**`) and wire contracts unless explicitly asked
  to change them.
- Use kebab-case for multi-word URL path segments, separating words with `-`
  (for example `/get/device-model/{id}`, not `/get/deviceModel/{id}`).
- For controller endpoints with `POST`, `PUT`, or `DELETE`, if the controller has
  only one endpoint for that HTTP method, do not declare a path on it; use only
  the matching annotation (`@PostMapping`, `@PutMapping`, `@DeleteMapping`).
  Declare distinct kebab-case paths when a controller has multiple endpoints for
  the same HTTP method.
- Document every controller and endpoint in Swagger:
  - one `@Tag` per controller (`Telemetry data`, `Topic tree`, `Baselines`,
    `Offline data`);
  - `@Operation(summary, description)` stating the result, business codes,
    required role and envelope behavior;
  - `@Parameter` for every path/query parameter with description, required flag
    and example;
  - `@RequestBody` with DTO schema, mandatory fields and named examples;
  - responses `200`, `400`, `401`, `403`, `500` with schema and envelope example;
  - `@SecurityRequirements` with `JWT Token`, `Language`, and `sys` where the
    realm matters.
- Reference shared texts and constants from `documentation/ApiDocumentation` and
  controller-specific `XxxDocumentation`; do not duplicate prose.
- Internal service-to-service endpoints are still documented in Swagger with a note.
- Use established business codes (for example `9013` unknown device model, `9014`
  existing tag path, `9015` unknown device type, `9017` model/device-type
  mismatch) instead of inventing new ones unless the contract requires it.
- Topic-tree save/update share `TopicTreeRequestDto`; save creates missing
  structural root/data nodes, update does not rename, and structural root/data
  nodes never receive a device model. Resolve leaves by
  `path = {deviceTypeName}/data/{tag}`.

## Persistence and database rules

- All tables and sequences live in the `data_history` schema. Declare explicit
  schema/table/column/join-column names on entities; do not rely on Hibernate's
  naming strategy.
- Entities live in `model.entity`; do not import shared-library entities.
  `DataApplication` scans this package.
- Primary keys are database-generated: `GenerationType.SEQUENCE` plus
  `@SequenceGenerator(... allocationSize = 1)`, `@DialectOverride.ColumnDefault`
  with `nextval('data_history.<table>_id_seq')`, and `id` mapped
  `nullable = false, updatable = false`. Never point a sequence default at
  another schema.
- Preserve existing column types and constraints (for example `timestamp(6)`
  mapped as `java.util.Date`, non-null `topic_tree.topic` / `log_time`, nullable
  `device_baseline_values.interval`).
- Schema or data changes require an idempotent SQL migration script in
  `db/migration/` that backfills existing data and does not drop or truncate data
  or rewind sequences.
- Database functions and calls use the `data_history` schema
  (`fnc_get_aggr_data`, `fnc_save_data`), matching the tables.

## Async, MQTT and notifications

- Signal-selector export stays asynchronous: `POST /data/signal-selector/export`
  enqueues `ExportRequestDto` on ActiveMQ queue `signal-selector-export`. The
  queue name and listener concurrency are constants in `util/Constant`, not YAML
  properties.
- `ExportRequestDto` is both the export request body and the JMS message; capture
  the caller JWT in its `token` field on the request thread because the listener
  has no request context.
- Publish client notifications through `notification-service` via
  `NotificationApiClient`; this module must not run a WebSocket server. Use
  message types `data.export` (success) and `data.export.error` (failure) from
  `util/Constant`.
- Topic-tree writes must announce refresh after commit via `MqttPlugin.refresh()`
  (`ServiceCommand.PERSIST_RESTART`). Publishing is asynchronous and failures are
  logged and dropped; never fail or delay the REST call because of it.

## Testing and verification

- Add or update tests for changed behavior. Follow the existing test layout under
  `src/test/java/com/mapnadigital/insights/data/` (`controller`, `enumeration`,
  `mqtt`, `service/impl`).
- At minimum run `mvn -o clean test-compile` and the relevant tests with
  `mvn -o test -Dtest=...`. Run `git diff --check`.
- Update `README.md` and Swagger documentation when API, contracts,
  configuration, schema or runtime behavior changes.
- Follow `.session/README.md` and update the current session log for non-trivial
  work; never record secrets.

## Session logging

- For each non-trivial task, create or update a session folder under
  `.session/` named `<YYYY-MM-DD-HHmm>-<short-slug>/`.
- Copy `.session/_template/session.md` into the new folder and keep
  `session.md` updated after significant steps.
- Follow `.session/README.md`. `.session/` is committed to git, so never record
  secrets (tokens, passwords, `.env` values, connection strings).
- Optional files: `commands.log` (commands + exit status) and `changes.diff`
  (`git diff` snapshot).

## Implementation templates

Use these skeletons when adding a new domain. Replace `<Entity>`, `<entity>`,
`<domain>` and `<ExternalApi>` with the real names. They combine the rules above
with the existing production classes; when an old class violates a rule above,
follow the template instead of copying the old code.

### Controller — `controller/<Entity>Controller.java`

Based on `TopicTreeController` and `BaselineController`; use the service
interface, not the implementation.

```java
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/<entity-kebab>")
@RequiredArgsConstructor
public class <Entity>Controller extends Base implements <Entity>Documentation {

    private final I<Entity>Service service;
    private final ResponseEntityTemplate responseEntityTemplate;

    @Override
    @PostMapping
    @HasAnyRole(Role.<ROLE>)
    public ResponseBody<<Entity>Dto> save(@Valid @RequestBody <Entity>Dto dto) {
        return responseEntityTemplate.response(
                "controller.<entity>.save.successful.200", service.save(dto));
    }

    @Override
    @GetMapping("/{id}")
    @HasAnyRole(Role.<ROLE>)
    public ResponseBody<<Entity>Dto> findById(@PathVariable Long id) {
        return responseEntityTemplate.response(
                "controller.<entity>.get.successful.200", service.findById(id));
    }
}
```

Notes: a single `POST`/`PUT`/`DELETE` endpoint in the controller has no path on
its mapping; if the controller has more than one endpoint for that HTTP method,
give each a kebab-case path. Controllers never call `ApiService`, repositories or
another entity's service.

### Documentation — `documentation/<Entity>Documentation.java`

Based on `BaselineDocumentation`; shared texts come from `ApiDocumentation`.

```java
@Tag(name = ApiDocumentation.<ENTITY>_TAG, description = ApiDocumentation.<ENTITY>_TAG_DESCRIPTION)
public interface <Entity>Documentation {

    @Operation(
            summary = "Save <entity>",
            description = "Saves the <entity> and reports business code <code>. Requires the <ROLE> "
                    + "role. " + ApiDocumentation.ENVELOPE_NOTE
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Saved <entity>",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = <Entity>Dto.class),
                            examples = @ExampleObject(name = "Saved <entity>",
                                    value = ApiDocumentation.<ENTITY>_RESPONSE_EXAMPLE))),
            @ApiResponse(responseCode = "400", description = ApiDocumentation.VALIDATION_400, content = @Content),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @RequestBody(
            required = true,
            description = "Payload to save the <entity>",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = <Entity>Dto.class),
                    examples = @ExampleObject(name = "Save <entity>",
                            value = ApiDocumentation.<ENTITY>_REQUEST_EXAMPLE))
    )
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE)
    })
    ResponseBody<<Entity>Dto> save(<Entity>Dto dto);

    @Operation(summary = "Read <entity>",
            description = "Returns the <entity>; unknown id reports business code <code>. Requires the "
                    + "<ROLE> role. " + ApiDocumentation.ENVELOPE_NOTE)
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entity returned",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = <Entity>Dto.class))),
            @ApiResponse(responseCode = "400", description = ApiDocumentation.VALIDATION_400, content = @Content),
            @ApiResponse(responseCode = "401", description = ApiDocumentation.UNAUTHORIZED_401, content = @Content),
            @ApiResponse(responseCode = "403", description = ApiDocumentation.FORBIDDEN_403, content = @Content),
            @ApiResponse(responseCode = "500", description = ApiDocumentation.INTERNAL_ERROR_500, content = @Content)
    })
    @SecurityRequirements(value = {
            @SecurityRequirement(name = ACCESS_TOKEN),
            @SecurityRequirement(name = LANGUAGE)
    })
    ResponseBody<<Entity>Dto> findById(
            @Parameter(description = "Identifier of the <entity>", required = true, example = "1") Long id);
}
```

Add `@SecurityRequirement(name = "sys")` where the realm matters.

### Service interface — `service/I<Entity>Service.java`

Based on `IBaselineService` and `ITopicTreeService`; public contracts return DTOs
or projections, never entities.

```java
public interface I<Entity>Service {

    <Entity>Dto findById(Long id);

    List<<Entity>Dto> findAll();

    <Entity>Dto save(<Entity>Dto dto);

    void delete(Long id);
}
```

### Service implementation — `service/impl/<Entity>Service.java`

Based on `TopicTreeDeviceModelService`; only the entity's own repository, other
entity services through their interfaces, MapStruct mapping and DTO returns.

```java
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class <Entity>Service implements I<Entity>Service {

    private final <Entity>Repository repository;
    private final <Entity>DtoMapper mapper;
    private final I<OtherEntity>Service otherEntityService;

    @Override
    public <Entity>Dto findById(Long id) {
        <Entity> entity = repository.findById(id)
                .orElseThrow(() -> new ServiceException("service.<entity>.notFound.<code>"));
        return mapper.sourceToTarget(entity);
    }

    @Override
    public <Entity>Dto save(<Entity>Dto dto) {
        validate(dto);
        <Entity> entity = mapper.targetToSource(dto);
        return mapper.sourceToTarget(repository.save(entity));
    }

    private void validate(<Entity>Dto dto) {
        // validate with this service's repository or another entity's service interface
    }
}
```

### Repository — `repository/<Entity>Repository.java`

Based on `BaselineRepository` and `TopicTreeRepository`; only the entity owned by
this service. Use projections for large results and `data_history` qualification
in native SQL.

```java
@Repository
public interface <Entity>Repository extends JpaRepository<<Entity>, Long> {

    Optional<<Entity>> findBy<BusinessKey>(String key);

    @Query("SELECT e FROM <Entity> e WHERE e.id = :id")
    Optional<<Entity>> findCustom(@Param("id") Long id);

    // Large read example: List<<Entity>View> findViews(...);
}
```

For a hand-written repository, keep the interface in `repository` (for example
`I<Entity>Repository`) and the implementation in `repository/impl`.

### Entity — `model/entity/<Entity>.java`

Based on `Baseline`; every table/sequence lives in `data_history` with explicit
names and database-generated identifiers.

```java
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "<table_name>",
        schema = "data_history",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_<table_name>_<business_key>",
                columnNames = {"<business_key>"}),
        indexes = @Index(name = "idx_<table_name>_<column>", columnList = "<column>")
)
public class <Entity> implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "<table_name>_seq")
    @SequenceGenerator(
            name = "<table_name>_seq",
            sequenceName = "<table_name>_id_seq",
            schema = "data_history",
            initialValue = 1,
            allocationSize = 1)
    @DialectOverride.ColumnDefault(
            dialect = PostgreSQLDialect.class,
            override = @ColumnDefault("nextval('data_history.<table_name>_id_seq')"))
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "<business_key>", nullable = false)
    private String businessKey;

    // Foreign-domain reference: plain identifier only, no cross-schema FK.
    @Column(name = "other_entity_id", nullable = false)
    private Long otherEntityId;
}
```

### View / projection — `model/view/<Entity>View.java`

Based on `DataProjection`; use for database views/read projections and large
query results.

```java
public interface <Entity>View extends Serializable {

    Long getId();

    Double getValue();
}
```

### DTO — `dto/<domain>/<Entity>Dto.java`

Based on `BaselineDto`; every field carries `@Schema`, request constraints are
added where required, and server-filled fields are read-only.

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "<Entity>", description = "Request/response contract of <entity>.")
public class <Entity>Dto implements Serializable {

    @Schema(
            description = "Identifier of the <entity>. Read-only: filled by the server.",
            accessMode = Schema.AccessMode.READ_ONLY,
            example = "1")
    private Long id;

    @NotBlank
    @Schema(
            description = "Business key of the <entity>.",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "example-key")
    private String businessKey;
}
```

### Mapper — `mapper/<Entity>DtoMapper.java`

Based on `BaselineDtoMapper` and `TopicTreeMapper`; extend `BaseMapper` and keep
all DTO <-> Entity mapping in the mapper.

```java
@Mapper
public interface <Entity>DtoMapper extends BaseMapper<<Entity>, <Entity>Dto> {

    @Override
    @Mapping(source = "parent.id", target = "parentId")
    @Mapping(source = "isVisible", target = "visible")
    <Entity>Dto sourceToTarget(<Entity> source);

    @Override
    @Mapping(source = "parentId", target = "parent.id")
    @Mapping(source = "visible", target = "isVisible")
    <Entity> targetToSource(<Entity>Dto target);

    @Mapping(target = "id", ignore = true)
    <Entity> updateFromDto(<Entity>Dto dto, @MappingTarget <Entity> target);
}
```

### External REST API — `api/<domain>/<ExternalApi>.java`

Based on `DeviceTypeApi` and `DeviceModelApi`; controllers never call this class
directly and URLs are never hard-coded.

```java
@Slf4j
@Component
@RequiredArgsConstructor
public class <ExternalApi> {

    private final ApiService apiService;

    public <External>Dto findById(Long id) {
        try {
            return apiService.get(
                    Api.<EXTERNAL_ENDPOINT_GET_BY_ID>,
                    List.of(id.toString()),
                    new TypeToken<<External>Dto>() {
                    }.getType());
        } catch (Exception e) {
            log.warn("could not read <external> {}: {}", id, e.getMessage());
            return null;
        }
    }
}
```

### External REST payload — `api/dto/<domain>/<External>Dto.java`

Based on `api/dto/device/DeviceTypeDto` and `DeviceModelDto`; never place these
payloads in the project's own `dto` package.

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class <External>Dto implements Serializable {

    private Long id;

    private String name;
}
```

### Enum — `enumeration/<Name>.java`

Based on `Operator`; use a canonical symbol/value for JSON and database storage
and a JPA converter when the enum is persisted.

```java
@Getter
public enum <Name> implements Serializable {

    VALUE_A("value_a"),
    VALUE_B("value_b");

    private final String symbol;

    <Name>(String symbol) {
        this.symbol = symbol;
    }

    @JsonValue
    public String getSymbol() {
        return symbol;
    }

    @JsonCreator
    public static <Name> fromSymbol(String value) {
        if (value == null) {
            return null;
        }
        for (<Name> item : values()) {
            if (item.symbol.equalsIgnoreCase(value) || item.name().equalsIgnoreCase(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unsupported <Name>: " + value);
    }

    @Converter
    public static class JpaConverter implements AttributeConverter<<Name>, String> {

        @Override
        public String convertToDatabaseColumn(<Name> attribute) {
            return attribute == null ? null : attribute.getSymbol();
        }

        @Override
        public <Name> convertToEntityAttribute(String dbData) {
            return fromSymbol(dbData);
        }
    }
}
```

### Supporting packages

- `util/Constant.java` — keep queue names, listener concurrency, file names and
  notification message types as constants; do not move them into YAML.
- `mqtt/MqttPlugin.java` — initialize `MqttTemplate` in `@PostConstruct` and
  publish `ServiceCommand.PERSIST_RESTART` asynchronously from `refresh()`;
  failures are logged and dropped.
- `configuration/*` — startup/infrastructure only (for example
  `SequenceSynchronizer` realigning sequences with rows); no business logic.
- Tests — place unit/controller tests under the matching package in
  `src/test/java/com/mapnadigital/insights/data/` and test changed behavior with
  the existing Mockito/plain MVC style.

## Issues, Branches, Commits, Pushes, and Pull Requests

Every meaningful change must be traceable to a GitHub issue. The order is fixed and not negotiable:

**Issue → Branch → Implementation → Commit → Push → Pull Request → Merge**

Never commit directly to the default branch.

### 1. Open the issue before implementation

Create a GitHub issue once the change is understood, without asking the user again.

```cmd
gh issue create --repo alimirdeveloper/map-insight ^
  --title "fix(broker): dial only the configured broker endpoint" ^
  --body-file .git/ISSUE_BODY.md
```

The body covers, in order: **Problem**, **Expected**, **Scope**, and **Verification**.

Write the body to a temporary file under `.git/` and delete it afterwards.

Record the returned issue number as `#N`. Reuse an existing issue if it already covers the requested work.

### 2. Create a dedicated branch

After creating or identifying the issue, create a branch before implementation.

Naming convention:

```text
feat/issue-N-short-description
fix/issue-N-short-description
refactor/issue-N-short-description
chore/issue-N-short-description
```

Use the repository's actual default branch as the base. Never implement directly on the default branch.

### 3. Commit with the issue linked

Keep Conventional Commit prefixes (`feat`, `fix`, `docs`, `refactor`, `chore`, `test`, ...).

Every commit must reference the issue in its footer, separated by one blank line:

```text
fix(broker): dial only the configured broker endpoint

The client previously fell back to localhost.

Refs #12
```

- `Refs #N` — related work; issue stays open.
- `Closes #N` — completed work; issue closes when merged into the default branch.

For multiple commits, reference the same issue in every commit and use `Closes #N` only on the final completing commit.

### 4. Push the branch

Before pushing, verify the commit references:

```bash
git log -1 --format=%B
git push -u origin <branch-name>
```

Never push feature changes directly to the default branch. Never force-push or overwrite existing work without authorization.

### 5. Create a Pull Request

After pushing, automatically create a PR targeting the default branch.

```bash
gh pr create --repo alimirdeveloper/map-insight ^
  --base main ^
  --head <branch-name> ^
  --title "fix(broker): dial only the configured broker endpoint" ^
  --body-file .git/PR_BODY.md
```

The PR body must include:
- Summary
- Changes
- Verification results
- `Closes #N`

Delete temporary files afterwards. If a PR already exists for the branch, update or reuse it instead of creating a duplicate.

### 6. Verify and merge

After creating the PR:

- Review the PR diff.
- Verify tests, builds, and relevant checks.
- Check GitHub Actions and merge conflicts.
- Confirm the PR targets the correct default branch.

**Agents are currently authorized to merge their own PRs** once all required checks pass and GitHub permits merging.

```bash
gh pr checks <PR_NUMBER>
gh pr merge <PR_NUMBER> --merge --delete-branch
```

Never bypass branch protection, required reviews, or failed checks. If merging is blocked, leave the PR open and report the reason.

After merging, verify the PR is merged and the issue is closed.

### 7. Exceptions

Docs-only, typo-only, and chore-only commits may skip issue creation, but must explain why in the commit body. They must still use a dedicated branch and PR.

### 8. Authentication and security

If `gh auth status` fails, stop and ask the user to run `gh auth login` in their own terminal.

Never ask for, print, or paste a token into the session.

The agent's file sandbox cannot write `%APPDATA%\GitHub CLI`, so the user authenticates outside DSH. Reading that configuration is allowed.

Issue bodies, commit messages, and PR descriptions must not contain credentials, tokens, broker endpoints, device serial numbers, or customer data.

### 9. Ignored directories

Completely ignore these directories:

```text
.angular/
.kilo/
.vscode/
```

Never inspect, modify, stage, commit, delete, or include their contents in PRs.

### 10. Completion report

Report the following when finished:

- Issue number and URL.
- Branch name.
- Commit hashes.
- PR number and URL.
- Verification results.
- Merge status.

Never claim an operation succeeded without confirmation.

**Mandatory workflow: Issue → Branch → Implementation → Commit → Push → Pull Request → Verification → Merge.**