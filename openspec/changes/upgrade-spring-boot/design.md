# Design

## Context

`pom.xml` uses `spring-boot-starter-parent` 3.4.3 with starters for web, data JPA, security and validation, `flyway-core` and `flyway-database-postgresql`, springdoc 2.8.5, JJWT 0.12.6 (`jjwt-jackson`), Lombok, commons-lang3, and the dead MySQL and H2 drivers (deleted in `cleanup-dead-code`). Jackson 2 is used directly in `FlexibleLocalDateTimeDeserializer`, its test, and `@JsonDeserialize` on two request records; `JacksonConfiguration` registers the deserializer through `Jackson2ObjectMapperBuilderCustomizer`.

## Goals / Non-Goals

**Goals:** run on the latest supported Spring Boot line with the fewest code changes; every test green.

**Non-Goals:** adopting new 4.x features, Java 25.

## Decisions

1. **Target the latest 4.1.x patch, in one step from 3.4.** Spring Boot's migration guide covers 3.x to 4.0; 4.0 to 4.1 adds little. Going through 3.5 first would add a release that is itself out of support.
2. **Use the official tools, not hand edits, for the mechanical part.** Run the OpenRewrite Spring Boot 4 recipe once to update starters, imports and properties, then review the diff by hand. If the recipe adds nothing useful for a step, do that step by hand. The recipe's plugin is not kept in the POM.
3. **Jackson 3 everywhere rather than the Jackson 2 compatibility module.** The app has one custom deserializer and one configuration class; moving them is smaller than carrying a deprecated bridge. `JacksonConfiguration` uses Spring Boot 4's `JsonMapperBuilderCustomizer`. JJWT's `jjwt-jackson` keeps its own Jackson 2 dependency internally; if it conflicts, switch to the JJWT version that supports Jackson 3, or to `jjwt-gson`, whichever is released and smaller.
4. **Properties:** run the build with `spring-boot-properties-migrator` on the classpath once to list renamed properties, fix them in `application*.yml`, then remove the migrator.
5. **Verification through existing tests plus a manual pass**: `./mvnw verify`, the e2e smoke test from `add-e2e-smoke-tests` if present, and a manual sign-up, sign-in, add investment, sell, add saving, add debt and cash flow entry.

## Risks / Trade-offs

- Hibernate 7 and Spring Security 7 can change behaviour without a compile error (for example query parsing or default headers). The manual pass and the API tests cover the main paths; anything subtle shows up in CI.
- JSON output differences in Jackson 3 (for example date formats or `null` handling) could change API responses the UI relies on. The UI's unit tests do not hit the real API, so the manual pass checks dates and amounts on each page.
