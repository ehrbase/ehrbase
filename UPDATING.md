# Updating EHRbase

This file documents any backwards-incompatible changes in EHRBase and assists users migrating to a new version.

## EHRbase 2.41.0

### Audit `system_id` validation

The property `ehrbase.validation.validate-audit-system-id` (default `true`) enforces that a `system_id` sent for an
audit, in the `openehr-audit-details` header or in a contribution, matches the system id of the server; any other value
is rejected with `400 Bad Request`. Set it to `false` to ignore the sent value, as before.

### `Location` response header

Following the openEHR REST API 1.1.0, the `Location` header is now only sent when a resource is created or updated.
It is no longer part of the responses when:
- reading an EHR, EHR_STATUS, composition, directory, contribution or template
- deleting a composition
- reading or storing item tags

Clients that took the version identifier from `Location` must use the `ETag` header instead. It contains the
`version_uid` for EHR_STATUS, compositions and directories, including the version created by deleting a composition.

### Weak `ETag` response headers

`ETag` response headers are now weak (`W/"..."`), as of openEHR REST API 1.1.0. `If-Match` still rejects weak values with
`400 Bad Request`, so clients that reuse the received `ETag` there must strip the `W/` prefix first.

## EHRbase 2.39.0

### Artifacts no longer on Maven Central

EHRbase no longer publishes the following artifacts:
- `org.ehrbase.openehr:application`, the executable jar. It is also no longer managed by the `bom`.
- `org.ehrbase.openehr:test-coverage`, the pom that aggregates the test coverage reports.

The library modules and the `bom` are still published.

To run EHRbase, use the [`ehrbase/ehrbase`](https://hub.docker.com/r/ehrbase/ehrbase) Docker image instead, see [Quick Start: Run EHRbase with Docker](README.md#quick-start-run-ehrbase-with-docker).
Projects that build the `application` module from source and depend on it must now declare its version explicitly.

### OAuth2 role configuration

Due to tightened permission checks, the role configuration may have to be corrected; see [2. OAuth2](README.md#2-oauth2).

If `management.endpoints.web.access` is set to `PRIVATE`, and not only administrators need access, 
`security.oauth2ManagementRoles` needs to be configured.

## EHRbase 2.37.0

### `If-Match` header validation

`If-Match` header values that do not identify a single version are now rejected with `400 Bad Request`
before the update is applied, instead of failing later with a misleading error. This affects composition update,
EHR_STATUS update, and directory update and delete.

Rejected values:
- Weak validators, e.g. `W/"..."`.
- The `*` wildcard.
- Improperly quoted values, e.g. an unbalanced or stray `"`.
- Values not shaped like `object_id::creating_system_id::version_tree_id`.

Double-quoted values, as returned in the `ETag` response header, are now accepted alongside unquoted values.

### Date and time pattern constraints

- Template validation of compositions now applies `pattern` constraints to DV_DATE, DV_TIME, and DV_DATE_TIME values.
  To disable this check, set the property `ehrbase.validation.validate-temporal-patterns` to `false`.
- Template parsing now checks the syntax of temporal patterns.
  To keep accepting templates with invalid patterns, set the property `ehrbase.template.reject-invalid-temporal-patterns` to `false`.

## EHRbase 2.36.0

### Spring Boot 4

EHRbase now runs on Spring Boot 4 (Spring Framework 7, Spring Security 7).

#### Additional authorization path patterns

The `path-pattern` of `security.additional-authorizations` entries is now parsed as a Spring `PathPattern`
instead of an Ant pattern. Patterns that were accepted before but are invalid now cause EHRbase to fail at startup.

Limitations:
- The pattern must start with `/`.
- `**` is accepted only as the end of a pattern. A bare `**` is not accepted.
- Path segments can be captured with `{*path}` or `{segment}`.

For a more detailed usage description, check the Spring `org.springframework.web.util.pattern.PathPattern` documentation. 

## EHRbase 2.35.1

An issue introduced in EHRbase 2.30.0 may, in rare cases, have lead to incorrect folder data and history.
As it cannot be technically discriminated between data corruption and intent by the user, automatic data correction cannot be performed by EHRbase.  

## EHRbase 2.30.0

### REST API changes

#### EHR Endpoint
- `EHR` responses now contain in `ehr_status` a reference to the `EHR_STATUS` object, and not the object itself.
- When creating an `EHR`, `EHR_STATUS` now also supports the `links` attribute.

#### EHR Status Endpoint
- `EHR_STATUS` now also supports the `links` attribute in requests and responses.
- `ORIGINAL_VERSION` responses now contain in `contribution` a reference to the `CONTRIBUTION` object, and not the object itself.

#### EHR Composition Endpoint
- `ORIGINAL_VERSION` responses now contain in `contribution` a reference to the `CONTRIBUTION` object, and not the object itself.

#### EHR Directory Endpoint
- Folder responses no longer contain empty `item` and `folders` arrays.
- Root folders now include all LOCATABLE attributes, e.g. `archetype_node_id`, `archetype_details`, and `links`.

#### Stored Query Endpoint
- `List stored queries` now directly returns an array of queries.
- Each entry now also contains an attribute `q` with the plain (AQL) query.

### History DB Model
The new data model for history data requires a full migration of the history tables, which may take a while.

### DIRECTORY Validation
- The RM constraints of directories are now validated by default. To restore the previous behaviour set `ehrbase.validation.validate-folders=false`.
- During migration, missing `archetype_node_id`s are added to `FOLDER` entries, which may take a while.


## EHRbase 2.21.0

In AQL queries CONTAINS expressions with a node predicate now exclude results from nested archetypes.

Example:
```
SELECT el
FROM OBSERVATION[openEHR-EHR-OBSERVATION.blood_pressure.v2] CONTAINS ELEMENT el[at0004] 
```
will be no longer contain from ELEMENTs returned by
```
SELECT el
FROM OBSERVATION[openEHR-EHR-OBSERVATION.blood_pressure.v2] CONTAINS CLUSTER c[openEHR-EHR-CLUSTER.device.v1] CONTAINS ELEMENT el[at0004] 
```

To restore the previous behaviour set `ehrbase.aql.archetype-local-node-predicates = false`


## EHRbase 2.13.0

The openEHR terminology has been update to version 2.4.0.
As the code for the composition category 'episodic' has changed from 435 to 451, existing templates and compositions may be inconsistent.
For smaller systems this can be checked via AQL:
`SELECT c/archetype_details/template_id/value, count(*) FROM COMPOSITION c WHERE c/category/code/value = '435'`.
Please open an issue on github in case you need instructions on correcting the data.


## EHRbase 2.11.0

The new data model for FOLDER items requires a full migration of the ehr_folder_data table, which may take a while.
As only local VERSIONED_COMPOSITION references are supported, existing data is rewritten accordingly.
If entries of FOLDER.items.id.value exist that do not comply with the UUID format, the migration will fail.
These entries will have to be fixed manually.


## EHRbase 2.10.0

Starting from version 2.0.0 the ehrscape API was deprecated.
With the release of version 2.10.0, the API is now disabled by default,
but can still be enabled by setting the configuration property or environment variable `ehrbase.rest.ehrscape.enabled` to `true`.

A validation that compositions only contain nodes that are defined by the template has been added.
This behavior can be disabled by setting the configuration property or environment variable `ehrbase.validation.checkForExtraNodes` to `false`.


## EHRbase 2.7.0

### EHR_STATUS and FOLDER consistency check

Updating an `EHR_STATUS` or `FOLDER` did not check the `If-Match header` against the DB. This allowed to pass in an
invalid identifier that does not match the existing in the DB. This may have lead to inconsistent data in some systems.

To check if any `EHR_STATUS` or `FOLDER` is affected run [ehrbase_2.7.0_check_ehr_status_and_folder_void](db_scripts/ehrbase_2.7.0_check_ehr_status_and_folder_void.sql).
In case you see an output like:
```text
Inconsistent EHR_STATUS found
Inconsistent FOLDER found
```
Please open an issue so that a fix can be provided.


## EHRbase 2.0.0

### Migrating data

EHRbase 2.0.0 comes with a completely overhauled data structure that is not automatically migrated when deploying this 
new version over an older data structure.

To support the migrating of data from systems `pre-2.0.0` to `2.0.0`, a migration tool and instructions are provided 
at https://github.com/ehrbase/migration-tool. 
