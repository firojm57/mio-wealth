# Proposal

## Why

The server is on Spring Boot 3.4.3. Free (open-source) support for the 3.x line has ended or is ending (3.4 and 3.5 no longer get public patches), and Spring Boot 4.0's free support ends on 31 December 2026. Spring Boot 4.2 is the latest line (4.2.0), and like 4.1 it needs only Java 17 or later, so the server can move without changing Java. An app that holds people's financial data has to keep receiving security fixes for its framework, Spring Security, Hibernate, Tomcat and their libraries, so the server moves to the latest 4.2.x and stays on a supported line from then on.

## What Changes

- Parent POM to the latest Spring Boot 4.2.x; Java stays 21 (Spring Boot 4.2 supports Java 17 to 27).
- Dependencies moved to the 4.x module layout: `spring-boot-starter-flyway` for Flyway auto-configuration, `spring-boot-starter-webmvc` in place of `spring-boot-starter-web`, and the matching test starters for any test slices in use.
- JSON handling moves to Jackson 3, Spring Boot 4's default: `FlexibleLocalDateTimeDeserializer`, its test, `JacksonConfiguration` (its builder customizer type changes) and any remaining `@JsonDeserialize` uses switch to the new packages. Jackson annotations keep their package.
- Every other dependency to its latest version that works with Spring Boot 4.2 and Java 21: springdoc-openapi 3.x, JJWT 0.13.x, Lombok, commons-lang3, the Maven wrapper and plugins. Libraries the Boot BOM manages (Flyway, the Postgres driver, Hibernate, Tomcat) follow the BOM, so they need no version of their own.
- Behaviour changes in Spring Security 7, Spring Framework 7, Hibernate 7 and Jackson 3 are caught by new tests written before the upgrade (JSON contract, security headers, queries) and fixed in code, so they never reach users.
- The README and docs state the supported Spring Boot line and that upgrades follow its support window.

## Capabilities

### New Capabilities
- `platform-support`: the server runs on a framework line that still receives free security fixes.

### Modified Capabilities
<!-- None. -->

## Impact

- `server/pom.xml`, `server/.mvn/wrapper`, `JacksonConfiguration`, `FlexibleLocalDateTimeDeserializer` and its test, `InvestmentRequestVO`, `MarkSoldRequestVO`, `SecurityConfiguration` if needed, any test using removed APIs (`@MockBean`), new `ApiContractIntegrationTest`, `OperationsIntegrationTest` (header checks).
- Docs: `README.md`, `docs/high-level-architecture.md` (versions).
- Best done after the launch changes are merged, because many of them touch the same server files; CI from `add-ci-pipeline` must be green before and after.

## Out of scope

- Moving to Java 25: possible later; Spring Boot 4.2 runs on Java 21.
- Angular upgrades: the UI is already on the current Angular major.
- Rewriting code that still compiles and passes tests only to use new 4.x features.
