# Tasks

## 1. Error handling

- [ ] 1.1 Refactor `GlobalExceptionHandler` to one `build(status, message, request)` helper; add handlers for `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `ConstraintViolationException`, `ResponseStatusException`, `NoResourceFoundException`; make the generic handler return the fixed message; format field errors as "<field>: <problem>"; verify MockMvc tests for malformed JSON, bad enum in body and query, unknown path, unexpected exception (no class name in body)
- [ ] 1.2 Replace the 9 "not found" `IllegalArgumentException` throws with `ResponseStatusException(NOT_FOUND)`; verify GET/PUT/DELETE of an unknown investment, cash entry and debt return 404

## 2. Validation

- [ ] 2.1 Add Bean Validation limits (money, quantity, percentage, interest, dates, text length) to the request VOs in `vo/investment`, `vo/cashflow`, `vo/balance`, `vo/category`, `vo/tag`; verify one test per rule from the spec
- [ ] 2.2 Trim incoming strings once with a string deserializer registered in `JacksonConfiguration`; verify a blank name fails and "  Gold " is stored as "Gold"
- [ ] 2.3 In `InvestmentServiceImpl` reject negative/zero quantity or unit price instead of defaulting, and reject a sale date before the investment date; verify tests
- [ ] 2.4 Add `FinancialCategoryRepository.findByCodeAndDomain` and use it in investment and cash entry create/update; verify wrong-type category tests return 400
- [ ] 2.5 Set `spring.data.web.pageable.max-page-size: 100` in `application.yml`; verify `size=100000` returns at most 100 rows

## 3. UI

- [ ] 3.1 Rewrite the fixed messages in `error.interceptor.ts` (unreachable, 403, 404, 500) in plain words without "offline resilient mode"; verify the interceptor spec
- [ ] 3.2 Add matching `min`, `max`, `maxlength` attributes to investment and cash entry form inputs; verify a too-large amount shows a field error before saving
- [ ] 3.3 Verify no template uses `innerHTML` (`grep -rn innerHTML imui/src`)

## 4. Docs

- [ ] 4.1 Update `docs/low-level-design.md` section 5 with the status code table and the fixed 500 message; add field limits to `docs/api-reference.md`; verify they match the code
