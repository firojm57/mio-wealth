# Proposal

## Why

The server is on Spring Boot 3.4.3. Free (open-source) support for the 3.x line has ended or is ending (3.4 and 3.5 no longer get public patches), and Spring Boot 4.0's free support ends on 31 December 2026. Spring Boot 4.1 is the current line, with free support until about mid-2027. An app that holds people's financial data has to keep receiving security fixes for its framework, Spring Security, Hibernate, Tomcat and their libraries, so the server moves to the latest 4.1.x and stays on a supported line from then on.

## What Changes

- Parent POM to the latest Spring Boot 4.1.x; Java stays 21.
- Dependencies moved to the 4.x module layout: `spring-boot-starter-flyway` for Flyway auto-configuration, `spring-boot-starter-webmvc` in place of `spring-boot-starter-web`, and the matching test starters for any test slices in use.
- JSON handling moves to Jackson 3, Spring Boot 4's default: `FlexibleLocalDateTimeDeserializer`, its test, `JacksonConfiguration` (its builder customizer type changes) and any remaining `@JsonDeserialize` uses switch to the new packages. Jackson annotations keep their package.
- springdoc-openapi to its Spring Boot 4 line (3.x); Lombok and JJWT to versions that support it.
- Code adjusted for Spring Security 7, Spring Framework 7 and Hibernate 7 where the compiler or tests show a change.
- The README and docs state the supported Spring Boot line and that upgrades follow its support window.

## Capabilities

### New Capabilities
- `platform-support`: the server runs on a framework line that still receives free security fixes.

### Modified Capabilities
<!-- None. -->

## Impact

- `server/pom.xml`, `JacksonConfiguration`, `FlexibleLocalDateTimeDeserializer` and its test, `InvestmentRequestVO`, `MarkSoldRequestVO`, `SecurityConfiguration` if needed, any test using removed APIs (`@MockBean`).
- Docs: `README.md`, `docs/high-level-architecture.md` (versions).
- Best done after the launch changes are merged, because many of them touch the same server files; CI from `add-ci-pipeline` must be green before and after.

## Out of scope

- Moving to Java 25: possible later; Java 21 is supported by Spring Boot 4.1.
- Angular upgrades: the UI is already on the current Angular major.
- Rewriting code that still compiles and passes tests only to use new 4.x features.
