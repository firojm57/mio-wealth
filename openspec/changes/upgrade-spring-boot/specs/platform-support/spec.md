# Spec Delta

## Purpose

Ensures the Mio Wealth server always runs on a Spring Boot line that still receives free security fixes, so vulnerabilities in the framework and its libraries can be patched promptly.

## ADDED Requirements

### Requirement: Supported framework line
The server SHALL run on a Spring Boot release line that is within its open-source support period. When a line has less than three months of open-source support left, an upgrade to a supported line SHALL be planned.

#### Scenario: Version check
- **WHEN** someone reads `server/pom.xml`
- **THEN** the Spring Boot version belongs to the 4.1 line or a later supported line

#### Scenario: End of support approaching
- **WHEN** the current line has under three months of open-source support left
- **THEN** an upgrade change exists in `openspec/changes`

### Requirement: Behaviour unchanged by the upgrade
After the upgrade, the API SHALL accept and return the same JSON as before for every endpoint the UI uses, including dates in the formats `FlexibleLocalDateTimeDeserializer` accepts today.

#### Scenario: Flexible dates
- **WHEN** the UI sends an investment with a date in any format accepted before the upgrade
- **THEN** it is accepted and stored with the same date

#### Scenario: Main paths
- **WHEN** a user signs up, signs in, adds and sells an investment, adds a saving, a debt and a cash flow entry
- **THEN** every step works and every page shows the same figures as before the upgrade
