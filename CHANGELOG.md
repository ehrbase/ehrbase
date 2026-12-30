# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [unreleased]
 ### Added
- Request headers `openehr-version` and `openehr-audit-details` are applied to the audit of direct commits through the openEHR REST API [#1668](https://github.com/ehrbase/ehrbase/pull/1668)
- Support of the openEHR REST API 1.1.0 `Prefer` header option `return=identifier` and the `Preference-Applied` header [#1673](https://github.com/ehrbase/ehrbase/pull/1673)
 ### Changed 
- A `system_id` sent for an audit must match the system id of the server; `ehrbase.validation.validate-audit-system-id` (default `true`) switches the check [#1668](https://github.com/ehrbase/ehrbase/pull/1668)
- The HTTP firewall accepts request header values sent as UTF-8, and a request it rejects is answered with `400 Bad Request` instead of `500` [#1668](https://github.com/ehrbase/ehrbase/pull/1668)
- The openEHR REST API no longer sends the `Location` response header when reading or deleting a resource, or when storing item tags [#1676](https://github.com/ehrbase/ehrbase/pull/1676)
- `ETag` response headers are now weak (`W/"..."`), as of openEHR REST API 1.1.0 (breaking: clients must handle the `W/` prefix, see UPDATING.md) [#1677](https://github.com/ehrbase/ehrbase/pull/1677)
- Introduced `ETag` header for  `412 Precondition Failed`, and `409 Conflict` when deleting an outdated version, and for reading VERSION_COMPOSITION and VERSIONED_EHR_STATUS [#1677](https://github.com/ehrbase/ehrbase/pull/1677)
 ### Fixed 
- Concurrent updates with the same `If-Match` now return `412 Precondition Failed` instead of `500` for the update that loses, fixes [#1672](https://github.com/ehrbase/ehrbase/issues/1672)
- A delete that races another update or delete of the same version now returns `409 Conflict` instead of `500`
- The openEHR REST API sends the real `Last-Modified` time when reading a contribution, composition, directory or template; EHR responses and responses to writes, which had a placeholder value, no longer send the header

## [2.40.0]
 ### Added
 ### Changed 
 ### Fixed 
- Template upload accepts an OPT that starts with a UTF-8 byte-order mark, fixes [#1665](https://github.com/ehrbase/ehrbase/issues/1665) [#1669](https://github.com/ehrbase/ehrbase/pull/1669)
- AQL path node skipping: Queries may have omitted results if one of the paths was absent in the data [#1671](https://github.com/ehrbase/ehrbase/pull/1671)

## [2.39.0]
 ### Added
- openEHR System API `OPTIONS /rest/openehr/v1` returning the options and conformance statement [#1662](https://github.com/ehrbase/ehrbase/pull/1662)
 ### Changed 
- The `application` jar and the `test-coverage` pom are no longer published to Maven Central. [#1663](https://github.com/ehrbase/ehrbase/pull/1663)
- Extended OAuth2 configuration [#1666](https://github.com/ehrbase/ehrbase/pull/1666)
- Docker base images pinned to Temurin 25.0.5.1+2, which contains the fix for CVE-2026-114938 [#1667](https://github.com/ehrbase/ehrbase/pull/1667)
### Fixed 
- OAuth2 scopes no longer treated as roles; 
  Scope or role "profile" no longer implies user permissions. [#1666](https://github.com/ehrbase/ehrbase/pull/1666)
  The EHRbase Project thanks kta1kri for reporting this problem.
- Permission checks now consider customized context paths. [#1666](https://github.com/ehrbase/ehrbase/pull/1666)
  The EHRbase Project thanks Utkarsh Choudhary for reporting this problem.

## [2.38.0]
 ### Added
- Upgrade to Spring Boot 4.1.1 [#1658](https://github.com/ehrbase/ehrbase/pull/1658)
- Exception messages and logs no longer contain subject identifiers. The conflict error for a duplicate EHR subject no longer includes the party id and namespace [#1658](https://github.com/ehrbase/ehrbase/pull/1658)
 ### Fixed
- Concurrent creation of the same user now returns `409 Conflict` instead of `500 Internal Server Error` [#1658](https://github.com/ehrbase/ehrbase/pull/1658)

## [2.37.1]
 ### Changed
- Updated the gitmodules to point to the SDK release branch

## [2.37.0]
 ### Added
- Validation of temporal pattern constraints [#1654](https://github.com/ehrbase/ehrbase/pull/1654) [SDK #767](https://github.com/ehrbase/openEHR_SDK/pull/767)
 ### Changed
- Extended `If-Match` header validation for versioned objects [#1644](https://github.com/ehrbase/ehrbase/pull/1644)
 ### Fixed 
- Accept double-quoted (RFC 7232 ETag-style) `If-Match` header values on composition and EHR_STATUS update, fixes [#1639](https://github.com/ehrbase/ehrbase/issues/1639)

## [2.36.1]
 ### Fixed
- AQL path node skipping: Queries may have omitted results if one of the paths was absent in the data [#1671](https://github.com/ehrbase/ehrbase/pull/1671)

## [2.36.0]
 ### Added
 ### Changed
 - Upgrade to Spring Boot 4 [#1652](https://github.com/ehrbase/ehrbase/pull/1652)
 ### Fixed 

## [2.35.1]
 ### Added
 ### Changed 
 ### Fixed 
 - [#1648](https://github.com/ehrbase/ehrbase/pull/1648) Fixes possibly misplaced or removed folder items when retrieving a directory, as well as corruption of the folder history.
   Since EHRbase version 2.30.0, the order of references to compositions may have changed, references may have disappeared, or appeared in a different subfolder.

## [2.35.0]
 ### Added
 ### Changed 
 ### Fixed 

## [2.34.0]
 ### Added
 ### Changed 
 ### Fixed 

## [2.33.0]
 ### Added
- Option to rely on ValueSets expansion for fhir terminology validation [1636](https://github.dev/ehrbase/ehrbase/pull/1636)
 ### Changed 
 ### Fixed 
- (openEHR_SDK 2.33.1) string primitives that could represent compact temporals are no longer transformed to extended format when executing AQL [#752](https://github.com/ehrbase/openEHR_SDK/pull/752)
- Validation of DV_CODED_TEXT.value for template-defined terminologies [1636](https://github.dev/ehrbase/ehrbase/pull/1636)

## [2.32.0]
 ### Added
- Support for partial time, see SDK changelog [#1633](https://github.com/ehrbase/ehrbase/pull/1633) [SDK#747](https://github.dev/ehrbase/openEHR_SDK/pull/747)
 ### Changed 
 ### Fixed 
 - Terminology fixes, for details see SDK changelog [#1616](https://github.com/ehrbase/ehrbase/pull/1616)
 - Improved external terminology validation performance and stability [#1623](https://github.com/ehrbase/ehrbase/pull/1623)
 - Added metrics for external FHIR terminology server HTTP calls [#1623](https://github.com/ehrbase/ehrbase/pull/1623)
- Validation of limits of intervals with partial dates, see SDK changelog [#1633](https://github.com/ehrbase/ehrbase/pull/1633) [SDK#747](https://github.dev/ehrbase/openEHR_SDK/pull/747)
- Prevent mixing of long and short time format,see SDK changelog [#1633](https://github.com/ehrbase/ehrbase/pull/1633) [SDK#747](https://github.dev/ehrbase/openEHR_SDK/pull/747)

## [2.30.2]
### Fixed
- (openEHR_SDK 2.31.1) string primitives that could represent compact temporals are no longer transformed to extended format when executing AQL

## [2.31.0]
 ### Added
 ### Changed
- Improved template cache configuration,  [#1618](https://github.com/ehrbase/ehrbase/pull/1618)
- Improved performance of template service [#1618](https://github.com/ehrbase/ehrbase/pull/1618)
 ### Fixed 

## [2.30.1]
 ### Added
 ### Changed 
 ### Fixed 

## [2.30.0]
 ### Added
- RM constraint validation for DIRECTORY (with feature toggle) [#1584](https://github.com/ehrbase/ehrbase/pull/1584)
 ### Changed
- update to java 25 [#1595](https://github.com/ehrbase/ehrbase/pull/1595)
- changed history DB model for better compression [#1584](https://github.com/ehrbase/ehrbase/pull/1584)
- migrating `management` properties deprecated since Spring Boot 3.5 [#1605](https://github.com/ehrbase/ehrbase/pull/1605)
 ### Fixed
- Adjusted some endpoints to comply with openEHR REST API specs; see [UPDATING.md](./UPDATING.md) [#1599](https://github.com/ehrbase/ehrbase/pull/1599)
- For existing EHR directory entries, missing `archetype_node_id`s of `FOLDER`s are set to `openEHR-EHR-FOLDER.generic.v1` [#1584](https://github.com/ehrbase/ehrbase/pull/1584)

## [2.29.0]
 ### Added
 ### Changed 
- Updating compositions with newer template versions now supports SemVer version syntax [#1597](https://github.com/ehrbase/ehrbase/pull/1597)
 ### Fixed
- Fixed parsing of template versions when updating compositions [#1597](https://github.com/ehrbase/ehrbase/pull/1597)
- When deleting templates, all composition versions are considered for graceful error handling [#1597](https://github.com/ehrbase/ehrbase/pull/1597)

## [2.28.0]
 ### Added
 ### Changed 
 ### Fixed 
- AQL: COMPOSITION CONTAINS COMPOSITION and EHR_STATUS CONTAINS EHR_STATUS no longer wrongly return results [#1580](https://github.com/ehrbase/ehrbase/pull/1580)

## [2.27.0]
 ### Added
 ### Changed 
 ### Fixed 
 - Fixed an error where the deletion date of versioned objects was set to the creation date of the previous version  [#1573](https://github.com/ehrbase/ehrbase/pull/1573)

## [2.26.0]
 ### Added
 ### Changed 
 ### Fixed 

## [2.25.0]
 ### Added
 ### Changed 
 ### Fixed 
- Fixed an error during AQL parameter replacement, when using COUNT(*) [#1564](https://github.com/ehrbase/ehrbase/pull/1564)

## [2.24.0]
 ### Added
 ### Changed 
- When executing a stored query, the response no longer includes the variable `q` with the query definition [#1563](https://github.com/ehrbase/ehrbase/pull/1536)
 ### Fixed 
- Proper escaping of AQL LIKE operands [#1542](https://github.com/ehrbase/ehrbase/pull/1542)

## [2.23.0]
 ### Added
 ### Changed 
- Upgrade openEHR_SDK to version 2.26.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md
 ### Fixed 
- Proper escaping of AQL LIKE operands [#1542](https://github.com/ehrbase/ehrbase/pull/1542)
- Renaming the query type parameter when storing queries to match the specification [#1536](https://github.com/ehrbase/ehrbase/pull/1536)

## [2.22.0]
 ### Added
 ### Changed 
 ### Fixed 
- AQL: deterministic SQL generation [#1534](https://github.com/ehrbase/ehrbase/pull/1534)

## [2.21.1]
 ### Added
 ### Changed 
 ### Fixed 

## [2.21.0]
 ### Added 
- Option `ehrbase.aql.path-node-skipping` to improve AQL performance for paths containing consecutive node predicates. 
  Disabled by default, since it may produce unexpected results if the paths do not follow the archetype definitions. 
  [#1521](https://github.com/ehrbase/ehrbase/pull/1521)
 ### Changed 
- AQL: CONTAINS with a node predicate now excludes results from nested archetypes.
  To restore the previous behaviour set `ehrbase.aql.archetype-local-node-predicates = false`[#1524](https://github.com/ehrbase/ehrbase/pull/1524)
 ### Fixed
- Fix terminology validation URL extraction [#1507](https://github.com/ehrbase/ehrbase/pull/1507)

## [2.20.0]
 ### Added
 ### Changed 
 ### Fixed 

## [2.19.0]
 ### Added
 ### Changed 
- Publishing artifacts directly to central.sonatype.com [#1512](https://github.com/ehrbase/ehrbase/pull/1512)
 ### Fixed 

## [2.18.0]
 ### Added
 ### Changed 
 ### Fixed 
- Add missing test dependency scope to assertj [#1502](https://github.com/ehrbase/ehrbase/pull/1502)
- Allow for retrieving COMPOSITIONs containing ELEMENTs with FEEDER_AUDIT [#1506](https://github.com/ehrbase/ehrbase/pull/1506)

## [2.17.0]
 ### Added
 ### Changed 
 ### Fixed 

## [2.16.0]
 ### Added
 ### Changed 
 ### Fixed 
 - Parsing of invalid temporal aql parameters [#1489](https://github.com/ehrbase/ehrbase/pull/1489)

## [2.15.0]
 ### Added
 ### Changed 
 ### Fixed
 - Prevent concurrent creation of multiple EHRs with same patient reference [#1475](https://github.com/ehrbase/ehrbase/pull/1475)

## [2.14.0]
 ### Added
 ### Changed 
 ### Fixed 
- fix difference in Web template between openEhr API and etercis API  [#1470](https://github.com/ehrbase/ehrbase/pull/1470)

## [2.13.0]
 ### Added
 ### Changed 
 ### Fixed 
* Fix AQL handling for "FOLDER CONTAINS VERSION CONTAINS COMPOSITION" [#1459](https://github.com/ehrbase/ehrbase/pull/1459)

## [2.12.0]
 ### Added
 ### Changed 
* Added check for duplicate version IDs during Folder creation as well as check for Folder uid and if-match header id during update ([#1410](https://github.com/ehrbase/ehrbase/pull/1410))
* Remove EHR from AQL if not needed for the query ([#1448](https://github.com/ehrbase/ehrbase/pull/1448))
* Update flyway to V11 to Gracefully exit in case installed flyway DB is newer than supported ([#1450](https://github.com/ehrbase/ehrbase/pull/1450))
 ### Fixed 
* Allow Template overwrite with renamed property from `system.allow-template-overwrite` to `ehrbase.template.allow-overwrite` ([#1440](https://github.com/ehrbase/ehrbase/pull/1440))

## [2.11.0]
 ### Added
 ### Changed 
* EHR directory: Restriction of FOLDER items to only contain local VERSIONED_COMPOSITION references ([#1433](https://github.com/ehrbase/ehrbase/pull/1433))
 ### Fixed 

## [2.10.0]
 ### Added
* Revived option to pre-fill template cache (`ehrbase.cache.template-init-on-startup`, default: `false`) ([#1394](https://github.com/ehrbase/ehrbase/pull/1394))
* Added experimental `AQL` support for `FOLDER` (`ehrbase.aql.experimental.aqlOnFolder`, default: `false`) ([#1401](https://github.com/ehrbase/ehrbase/pull/1401))
 ### Changed
* Feature toggle for ehrscape API (`ehrbase.rest.ehrscape.enabled`, default: `false`) ([#1415](https://github.com/ehrbase/ehrbase/pull/1415))
 ### Fixed
* Validate that compositions only contain nodes that are defined by the template (`ehrbase.validation.checkForExtraNodes`, default: `true`)  ([#1424](https://github.com/ehrbase/ehrbase/pull/1424))

## [2.9.0]
 ### Added
 ### Changed 
 ### Fixed
* Improved transaction-awareness of caches ([#1407](https://github.com/ehrbase/ehrbase/pull/1407))

## [2.8.1]
 ### Added
 ### Changed 
 ### Fixed 
* Fixed HTTP 500 in case stored query does not exist [#1409](https://github.com/ehrbase/ehrbase/pull/1409)

## [2.8.0]
 ### Added
* AQL: Support query parameter with multiple values ([1399](https://github.com/ehrbase/ehrbase/pull/1399))
 ### Changed 
* Enable user access to the welcome page while authentication is enabled ([#1400](https://github.com/ehrbase/ehrbase/pull/1400))
 ### Fixed 
* Stored AQL queries: Correctly clean up query cache when storing queries ([#1405](https://github.com/ehrbase/ehrbase/pull/1405))
* Updating an `EHR_STATUS` or `FOLDER` did not check the `If-Match header` ([1398](https://github.com/ehrbase/ehrbase/pull/1398))

## [2.7.0]
 ### Added
* Experimental ItemTag REST endpoints for EHR_STATUS and COMPOSITION (configs: `ehrbase.rest.experimental.tags.*`) ([1343](https://github.com/ehrbase/ehrbase/pull/1343))
* CLI runner with support for flyway pre-migrations ([1387](https://github.com/ehrbase/ehrbase/pull/1387))
 ### Changed 
 ### Fixed 
* Require EHR_STATUS `is_queryable` and `is_modifiable` to be present ([#1377](https://github.com/ehrbase/ehrbase/pull/1377)) 

## [2.6.0]
 ### Added
 ### Changed 
* Improved data structure for hierarchy of versioned objects ([#1359](https://github.com/ehrbase/ehrbase/pull/1359))
* Upgrade openEHR_SDK to version 2.15.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md
 ### Fixed 

## [2.5.0]
 ### Added
* Create a `ehrbase` user to run the Docker container ([#1336](https://github.com/ehrbase/ehrbase/pull/1336))
 ### Changed
* Deprecate plugin aspects ([#1344](https://github.com/ehrbase/ehrbase/pull/1344))
* Add simplified JSON-based “web template” format support for GET Template ADL 1.4 using header `Accept: application/openehr.wt+json` ([1334](https://github.com/ehrbase/ehrbase/pull/1334))
* Improved AQL performance ([#1358](https://github.com/ehrbase/ehrbase/pull/1358))
* Upgrade openEHR_SDK to version 2.14.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md

 ### Fixed
* Return `201` instead of `204` for EHR creation ([1371](https://github.com/ehrbase/ehrbase/pull/1371))
* Fixed AQL predicate reduction logic ([#1358](https://github.com/ehrbase/ehrbase/pull/1358))
* Respect AQL root predicates ([#1358](https://github.com/ehrbase/ehrbase/pull/1358))

## [2.4.0]
 ### Added
- Configurable flyway migration strategy
- Configurable fetch limit checks + default limit for AQL queries
- Configurable fetch limit precedence strategy for AQL queries
 ### Changed 
 - Upgrade openEHR_SDK to version 2.13.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md 
 ### Fixed 

## [2.3.0]
 ### Added
 ### Changed 
 - Upgrade openEHR_SDK to version 2.12.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md
* AQL-Performance: paths containing non-locatable structure attributes (EVENT_CONTEXT, FEEDER_AUDIT) ([#1341](https://github.com/ehrbase/ehrbase/pull/1341))
* Removed `@Schema(MediaType.class)` Header declaration from swagger UI ([#1333](https://github.com/ehrbase/ehrbase/pull/1333))
 ### Fixed

## [2.2.0]
### Added
* Added AQL debug support ([#1296](https://github.com/ehrbase/ehrbase/pull/1296))
### Changed 
 - Upgrade openEHR_SDK to version 2.11.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md
* The field `q` of AQL query responses now contain the requested, and not the executed, query string  ([#1296](https://github.com/ehrbase/ehrbase/pull/1296))
* The field `meta._schema_version` of AQL query responses has been changed to `1.0.3`  ([#1296](https://github.com/ehrbase/ehrbase/pull/1296))
* Return HTTP 422 Unprocessable Content in case fetch or offset is defined inside the aql query and as parameter ([#1325](https://github.com/ehrbase/ehrbase/pull/1325)).
### Fixed

## [2.1.0]
 ### Added
* Added `STORED_QUERY_CACHE` ([#1258](https://github.com/ehrbase/ehrbase/pull/1258))
* Added new config option `ehrbase.security.management.endpoints.web.csrf-validation-enabled` ([#1294](https://github.com/ehrbase/ehrbase/pull/1294),[#1297](https://github.com/ehrbase/ehrbase/pull/1297))
 ### Changed 
 - Upgrade openEHR_SDK to version 2.10.0 see https://github.com/ehrbase/openEHR_SDK/blob/develop/CHANGELOG.md 
* Changed `StoredQueryRepository` methods to only accept `StoredQueryQualifiedName` as arguments ([#1258](https://github.com/ehrbase/ehrbase/pull/1258))
 ### Fixed 
* Fixed an issue with AQL, which caused NPEs when the query required adding filtering subqueries on a DV_ORDERED path ([#1293](https://github.com/ehrbase/ehrbase/pull/1293))
* Delete Contribution now returns a 501 Not Implemented instead of 500 as it's not supported since 2.0.0 ([#1278](https://github.com/ehrbase/ehrbase/pull/1278))

## [2.0.0]
  Welcome to EHRbase 2.0.0. This major release contains a complete overhaul of the data structure and 
  the Archetype Query Language (AQL) engine.
  
  See [UPDATING.md](./UPDATING.md) for details on how to update to the new release.

[2.1.0]: https://github.com/ehrbase/ehrbase/compare/v2.0.0...v2.1.0
[2.2.0]: https://github.com/ehrbase/ehrbase/compare/v2.1.0...v2.2.0
[2.3.0]: https://github.com/ehrbase/ehrbase/compare/v2.2.0...v2.3.0
[2.4.0]: https://github.com/ehrbase/ehrbase/compare/v2.3.0...v2.4.0
[2.5.0]: https://github.com/ehrbase/ehrbase/compare/v2.4.0...v2.5.0
[2.6.0]: https://github.com/ehrbase/ehrbase/compare/v2.5.0...v2.6.0
[2.7.0]: https://github.com/ehrbase/ehrbase/compare/v2.6.0...v2.7.0
[2.8.0]: https://github.com/ehrbase/ehrbase/compare/v2.7.0...v2.8.0
[2.8.1]: https://github.com/ehrbase/ehrbase/compare/v2.8.0...v2.8.1
[2.9.0]: https://github.com/ehrbase/ehrbase/compare/v2.8.1...v2.9.0
[2.10.0]: https://github.com/ehrbase/ehrbase/compare/v2.9.0...v2.10.0
[2.11.0]: https://github.com/ehrbase/ehrbase/compare/v2.10.0...v2.11.0
[2.12.0]: https://github.com/ehrbase/ehrbase/compare/v2.11.0...v2.12.0
[2.13.0]: https://github.com/ehrbase/ehrbase/compare/v2.12.0...v2.13.0
[2.14.0]: https://github.com/ehrbase/ehrbase/compare/v2.13.0...v2.14.0
[2.15.0]: https://github.com/ehrbase/ehrbase/compare/v2.14.0...v2.15.0
[2.16.0]: https://github.com/ehrbase/ehrbase/compare/v2.15.0...v2.16.0
[2.17.0]: https://github.com/ehrbase/ehrbase/compare/v2.16.0...v2.17.0
[2.18.0]: https://github.com/ehrbase/ehrbase/compare/v2.17.0...v2.18.0
[2.19.0]: https://github.com/ehrbase/ehrbase/compare/v2.18.0...v2.19.0
[2.20.0]: https://github.com/ehrbase/ehrbase/compare/v2.19.0...v2.20.0
[2.21.0]: https://github.com/ehrbase/ehrbase/compare/v2.20.0...v2.21.0
[2.21.1]: https://github.com/ehrbase/ehrbase/compare/v2.21.0...v2.21.1
[2.22.0]: https://github.com/ehrbase/ehrbase/compare/v2.21.1...v2.22.0
[2.23.0]: https://github.com/ehrbase/ehrbase/compare/v2.22.0...v2.23.0
[2.24.0]: https://github.com/ehrbase/ehrbase/compare/v2.23.0...v2.24.0
[2.25.0]: https://github.com/ehrbase/ehrbase/compare/v2.24.0...v2.25.0
[2.26.0]: https://github.com/ehrbase/ehrbase/compare/v2.25.0...v2.26.0
[2.27.0]: https://github.com/ehrbase/ehrbase/compare/v2.26.0...v2.27.0
[2.28.0]: https://github.com/ehrbase/ehrbase/compare/v2.27.0...v2.28.0
[2.29.0]: https://github.com/ehrbase/ehrbase/compare/v2.28.0...v2.29.0
[2.30.0]: https://github.com/ehrbase/ehrbase/compare/v2.29.0...v2.30.0
[2.30.1]: https://github.com/ehrbase/ehrbase/compare/v2.30.0...v2.30.1
[2.31.0]: https://github.com/ehrbase/ehrbase/compare/v2.30.1...v2.31.0
[2.32.0]: https://github.com/ehrbase/ehrbase/compare/v2.31.0...v2.32.0
[2.33.0]: https://github.com/ehrbase/ehrbase/compare/v2.32.0...v2.33.0
[2.34.0]: https://github.com/ehrbase/ehrbase/compare/v2.33.0...v2.34.0
[2.35.0]: https://github.com/ehrbase/ehrbase/compare/v2.34.0...v2.35.0
[2.35.1]: https://github.com/ehrbase/ehrbase/compare/v2.35.0...v2.35.1
[2.36.0]: https://github.com/ehrbase/ehrbase/compare/v2.35.1...v2.36.0
[2.36.1]: https://github.com/ehrbase/ehrbase/compare/v2.36.0...v2.36.1
[2.37.0]: https://github.com/ehrbase/ehrbase/compare/v2.36.0...v2.37.0
[2.37.1]: https://github.com/ehrbase/ehrbase/compare/v2.37.0...v2.37.1
[2.38.0]: https://github.com/ehrbase/ehrbase/compare/v2.37.1...v2.38.0
[2.39.0]: https://github.com/ehrbase/ehrbase/compare/v2.38.0...v2.39.0
[2.40.0]: https://github.com/ehrbase/ehrbase/compare/v2.39.0...v2.40.0
[unreleased]: https://github.com/ehrbase/ehrbase/compare/v2.40.0...HEAD
