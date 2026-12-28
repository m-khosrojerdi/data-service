# Session: agents-implementation-rules

- Date: 2026-12-27
- Agent / author: Kilo
- Branch: dev
- Status: done

## Goal

Document the service's implementation rules in `AGENTS.md` based on
`README.md` so future agents and developers follow the project conventions.

## Activity log

- `07:45` — Read `README.md` and current `AGENTS.md`.
- `07:45` — Added architecture, DTO, API/OpenAPI, persistence, async/MQTT,
  testing and verification rules to `AGENTS.md`; kept `Session logging`.
- `07:52` — Added the entity-to-layers naming rule
  (`Entity -> EntityRepository, IEntityService, EntityService, EntityController`).
- `08:05` — Added controller/service/repository communication boundary rules
  (own service only, no direct cross-entity service/repository calls).
- `08:20` — Added validation and MapStruct mapping rules (controller vs.
  service validation, DTO -> entity mapping, `BaseMapper`, DTO return contract).
- `08:53` — Added external REST API rules (`api/<domain>` clients,
  `api/dto/<domain>` payloads, `ApiService` + `api/Api` constants) and updated
  the cross-module bullet to reference `api/Api`.
- `09:03` — Added controller URL path conventions: kebab-case path segments and
  bare `@PostMapping`/`@PutMapping`/`@DeleteMapping` for a controller's single
  endpoint of that HTTP method.
- `10:16` — Added the `model/entity` + `model/view` layout rule for projects
  using both database entities and views/projections.
- `10:22` — Added `## Implementation templates` to `AGENTS.md` covering
  controller, documentation, service interface/impl, repository, entity, view,
  DTO, mapper, external REST API/client DTO, enum, and supporting packages.

## Decisions

- Kept the rules concise and action-oriented rather than copying README
  history and tables.
- Did not reference README-mentioned files/tests that are absent from the
  workspace (`application.yml`, `schema.sql`, `SchemaGenerationTest`,
  `OpenApiDocumentationTest`, `DataApiServiceTest`) as current requirements.

## Changes

- `AGENTS.md` — added implementation rules for developers and agents,
  including entity-layer naming, `model/entity` + `model/view` layout,
  communication boundaries, validation/mapping, external REST API rules,
  controller URL path conventions, and implementation templates.

## Verification

- `git diff --check` — no whitespace errors.

## Follow-ups

- Existing code does not fully follow the communication boundary rule yet:
  `DataController` uses `BaselineService` directly, `BaselineController` injects
  the concrete `BaselineService`, and `DataService` injects the concrete
  `TopicTreeService`. Refactor these in a separate task if requested.
- `TopicTreeService.save`/`update` manually populate `TopicTree` fields from
  `TopicTreeRequestDto` instead of using MapStruct; refactor separately if
  requested.
- Existing direct external REST calls remain in `DataController`,
  `TopicTreeService`, and `BaselineService`; some still use project
  `dto/device` payloads instead of `api/dto/device`. Refactor separately if
  requested.
- Existing endpoints not yet following the single-method path rule:
  `OfflineDataController` single `POST /publish` and `TopicTreeController`
  single `PUT /update`. Changing them alters HTTP contracts; refactor only if
  explicitly requested.

## Links

- `README.md`
