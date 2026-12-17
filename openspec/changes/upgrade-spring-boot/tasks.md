# Tasks

## 1. Tests first, on Spring Boot 3.4

- [x] 1.1 Add `ApiContractIntegrationTest` pinning field names, date format, amounts, empty values and error shapes (400, 401, 404, 429) for every endpoint the UI uses, plus each accepted input date format; verify it passes on 3.4.3
- [x] 1.2 Extend `OperationsIntegrationTest` to assert every security header sent today (CSP, HSTS, frame, content type, cache control) and 401 without a token; verify it passes on 3.4.3
- [x] 1.3 Add an integration test for the cash flow search (title and remarks, case-insensitive, paged); verify it passes on 3.4.3

## 2. Upgrade

- [ ] 2.1 Run the OpenRewrite Spring Boot 4 recipe on `server/` and review its diff; verify it compiles or list what remains
- [ ] 2.2 Set the parent to the latest 4.2.x with Java 21, add `spring-boot-starter-flyway`, use `spring-boot-starter-webmvc`; verify `./mvnw dependency:tree` has no Spring Boot 3 artifacts
- [ ] 2.3 Bump springdoc-openapi (latest 3.x), JJWT (latest 0.13.x), Lombok, commons-lang3, the Maven wrapper and pinned plugins to their latest versions that work with Boot 4.2; drop explicit versions the Boot BOM manages; verify `./mvnw versions:display-dependency-updates` shows nothing compatible left behind, and name any library kept back in the PR
- [ ] 2.4 Move `FlexibleLocalDateTimeDeserializer`, its test, `JacksonConfiguration` and any `@JsonDeserialize` uses left after `cleanup-dead-code` to Jackson 3, and set the Jackson options that keep today's output explicitly; verify the deserializer test passes unchanged in its cases
- [ ] 2.5 Run once with `spring-boot-properties-migrator`, fix any renamed properties, then remove it; verify start-up logs show no property warnings
- [ ] 2.6 Fix compile and test failures from Spring Security 7, Framework 7 and Hibernate 7 (replace `@MockBean` with `@MockitoBean` if any) in code, never by changing the tests from section 1; verify `./mvnw verify` is green locally and in CI

## 3. Check

- [ ] 3.1 Manual pass: sign up, sign in, add and sell an investment, add a saving, a debt and a cash flow entry, open every page; verify figures and dates match a run on the previous version with the same data
- [ ] 3.2 Build and start the Docker image; verify `/actuator/health` is UP

## 4. Docs

- [ ] 4.1 State the Spring Boot line, Java 21 and the "upgrade before support ends" rule in `README.md` and `docs/high-level-architecture.md`; verify versions match the POM
