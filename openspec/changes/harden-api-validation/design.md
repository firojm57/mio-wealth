# Design

## Context

`GlobalExceptionHandler` handles `MethodArgumentNotValidException`, `BadCredentialsException`, `IllegalArgumentException` (400) and `Exception` (500 with `ex.getMessage()`). Unreadable JSON and type mismatches fall into the 500 branch. Services use `IllegalArgumentException` for both "bad input" and "not found". Only some VO fields have Bean Validation annotations.

## Goals / Non-Goals

**Goals:** correct status codes; no internal text in responses; bad data rejected at the edge; the same limits in the UI forms.

**Non-Goals:** a custom exception hierarchy; i18n of API messages; field-level error objects (one readable message string is enough for the UI today).

## Decisions

- **Extend `GlobalExceptionHandler`, reuse `ErrorResponseVO`.** Add handlers for `HttpMessageNotReadableException` and `MethodArgumentTypeMismatchException` (400, "Request has an invalid value for <field>"), `ResponseStatusException` (its status and reason), `NoResourceFoundException` (404), and `ConstraintViolationException` (400). The generic handler returns "Something went wrong. Please try again." and logs the exception. Field messages become "<field>: <problem>" so the user knows which input to fix. One private `build(status, message, request)` method replaces the five copies of the builder code.
- **Spring's `ResponseStatusException` for 404 and 409**, not new exception classes. `IllegalArgumentException` stays for "bad input found in the service" (400).
- **Bean Validation on the VOs, not hand-written checks.** `@NotBlank`, `@Size`, `@Positive`/`@PositiveOrZero`, `@DecimalMax("9999999999999.99")`, `@Digits(integer = 13, fraction = 2)`, `@DecimalMin("-100")`, `@PastOrPresent`. Required strings are trimmed by a Jackson `StringDeserializer` registered once in the existing `JacksonConfiguration`, so `"  "` fails `@NotBlank`. The one cross-field rule (sale date ≥ purchase date) is checked in `InvestmentServiceImpl.markAsSold`, where both dates are known, and returns 400.
- **Category domain via one derived query:** `FinancialCategoryRepository.findByCodeAndDomain(code, domain)`. Services call it instead of `findById` and throw 400 "categoryCode is not a <domain> category" on empty. Cash entries map `TransactionType` to `DomainType` by name.
- **Paging cap by configuration:** `spring.data.web.pageable.max-page-size: 100`; Spring already clamps a negative page to 0. No code.
- **UI limits mirror the API** with plain `max`, `min`, `maxlength` attributes on the existing form inputs; no new validators.

## Risks / Trade-offs

- [Existing rows may break the new rules, e.g. a future-dated investment] → rules apply to new requests only; stored data is not rewritten, and editing such a row asks the user to fix the field.
- [Trimming all strings changes stored text with surrounding spaces] → intended.
