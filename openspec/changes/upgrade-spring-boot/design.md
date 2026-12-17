# Design

## Context

`pom.xml` uses `spring-boot-starter-parent` 3.4.3 with starters for web, data JPA, security and validation, `flyway-core` and `flyway-database-postgresql`, springdoc 2.8.5, JJWT 0.12.6 (`jjwt-jackson`), Lombok, commons-lang3, and the dead MySQL and H2 drivers (deleted in `cleanup-dead-code`). Jackson 2 is used directly in `FlexibleLocalDateTimeDeserializer`, its test, and `@JsonDeserialize` on two request records; `JacksonConfiguration` registers the deserializer through `Jackson2ObjectMapperBuilderCustomizer`.

## Goals / Non-Goals

**Goals:** run on the latest Spring Boot line (4.2) on Java 21 with the fewest code changes; every other dependency on its latest compatible version; no change a user can see; every test green.

**Non-Goals:** adopting new 4.x features. Java 25 is not needed: Spring Boot 4.1 and 4.2 require Java 17 or later and support up to Java 27, so Java 21 stays.

## Decisions

1. **Target the latest 4.2.x patch, in one step from 3.4.** Spring Boot's migration guide covers 3.x to 4.0; 4.1 and 4.2 add little on top. Going through 3.5 first would add a release that is itself out of support. Java stays 21.
2. **Use the official tools, not hand edits, for the mechanical part.** Run the OpenRewrite Spring Boot 4 recipe once to update starters, imports and properties, then review the diff by hand. If the recipe adds nothing useful for a step, do that step by hand. The recipe's plugin is not kept in the POM.
3. **Jackson 3 everywhere rather than the Jackson 2 compatibility module.** The app has one custom deserializer and one configuration class; moving them is smaller than carrying a deprecated bridge. `JacksonConfiguration` uses Spring Boot 4's `JsonMapperBuilderCustomizer`. JJWT's `jjwt-jackson` keeps its own Jackson 2 dependency internally; if it conflicts, switch to the JJWT version that supports Jackson 3, or to `jjwt-gson`, whichever is released and smaller.
4. **Bump the rest to the newest compatible version, not just the minimum.** springdoc-openapi to the latest 3.x, JJWT to the latest 0.13.x, Lombok and commons-lang3 to their latest releases, the Maven wrapper and the plugins the POM pins to their latest releases. Anything the Boot BOM manages (Flyway, Postgres driver, Hibernate, Tomcat, Jackson) takes the BOM's version and gets no explicit version. A library with no release that works with Boot 4.2 stays where it is and is named in the PR.
5. **Properties:** run the build with `spring-boot-properties-migrator` on the classpath once to list renamed properties, fix them in `application*.yml`, then remove the migrator.
6. **Catch behaviour changes with tests written first, on 3.4.** Before the POM changes, add tests that pin today's behaviour, check they pass on 3.4.3, then upgrade and require them to pass unchanged. A failure is fixed in code or configuration; a test is never loosened to make it pass.
   - **JSON contract** (`ApiContractIntegrationTest`, extends `ApiIntegrationTest`): one request each to the endpoints the UI uses (investments, savings, debts, cash flow, dashboard summary, profile) asserting exact field names, date format (as today), amounts as plain numbers, and how empty values are written (missing vs `null`, as today). It also sends each date format `FlexibleLocalDateTimeDeserializer` accepts.
   - **Jackson 3 defaults set to today's output**: `JacksonConfiguration` sets the options that differ between Jackson 2 and 3 (dates as ISO text, not timestamps; the current null inclusion; failing or not on unknown properties as today), so output does not depend on library defaults.
   - **Security**: `OperationsIntegrationTest` asserts every security header the app sends today (CSP, HSTS, `X-Frame-Options`, `X-Content-Type-Options`, cache control on API responses, `X-Request-Id`), plus 401 without a token, so a Spring Security 7 default change fails the build.
   - **Hibernate 7**: the integration tests already run every repository query against real Postgres; add one for the cash flow search (title and remarks, case-insensitive, paged), the one custom query not covered yet.
   - **Errors**: `GlobalExceptionHandler` responses (400 field errors, 401, 404, 429) are part of the JSON contract test, so their shape stays the same.
7. **Verification:** `./mvnw verify` locally and in CI, the e2e smoke test from `add-e2e-smoke-tests` if present, and a manual pass on each page comparing figures and dates with the same data on the previous version.

## Risks / Trade-offs

- Hibernate 7, Spring Security 7 and Jackson 3 can change behaviour without a compile error (query parsing, default headers, date and `null` output). Handled by decision 6: the contract, header and query tests are written and green on 3.4 first, so any change fails CI and is fixed before merge.
- A dependency may have no release for Boot 4.2 yet. Handled by decision 4: it stays on its current version if it still works, and the PR names it; if it does not work, the upgrade waits for it.
- JJWT's `jjwt-jackson` may still use Jackson 2. Both can sit on the classpath; if they conflict, use `jjwt-gson` (decision 3). Token tests in `AuthIntegrationTest` cover sign-in and expiry either way.
