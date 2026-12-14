# Tasks

## 1. Upgrade

- [ ] 1.1 Run the OpenRewrite Spring Boot 4.1 recipe on `server/` and review its diff; verify it compiles or list what remains
- [ ] 1.2 Set the parent to the latest 4.1.x, add `spring-boot-starter-flyway`, use `spring-boot-starter-webmvc`, and update springdoc, Lombok and JJWT to versions supporting Spring Boot 4; verify `./mvnw dependency:tree` has no Spring Boot 3 artifacts
- [ ] 1.3 Move `FlexibleLocalDateTimeDeserializer`, its test, `JacksonConfiguration` and any `@JsonDeserialize` uses left after `cleanup-dead-code` to Jackson 3; verify the deserializer test passes unchanged in its cases
- [ ] 1.4 Run once with `spring-boot-properties-migrator`, fix any renamed properties, then remove it; verify start-up logs show no property warnings
- [ ] 1.5 Fix compile and test failures from Spring Security 7, Framework 7 and Hibernate 7 (replace `@MockBean` with `@MockitoBean` if any); verify `./mvnw verify` is green locally and in CI

## 2. Check

- [ ] 2.1 Manual pass: sign up, sign in, add and sell an investment, add a saving, a debt and a cash flow entry, open every page; verify figures and dates match a run on the previous version with the same data
- [ ] 2.2 Build and start the Docker image; verify `/actuator/health` is UP

## 3. Docs

- [ ] 3.1 State the Spring Boot line and the "upgrade before support ends" rule in `README.md` and `docs/high-level-architecture.md`; verify versions match the POM
