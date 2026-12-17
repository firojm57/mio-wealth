# Tasks

## 1. Error handling

- [x] 1.1 Refactor `GlobalExceptionHandler` to one `build(status, message, request)` helper; add handlers for `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `ConstraintViolationException`, `ResponseStatusException`, `NoResourceFoundException`; make the generic handler return the fixed message; format field errors as "<field>: <problem>"; verify MockMvc tests for malformed JSON, bad enum in body and query, unknown path, unexpected exception (no class name in body)
- [x] 1.2 Replace the 9 "not found" `IllegalArgumentException` throws with `ResponseStatusException(NOT_FOUND)`; verify GET/PUT/DELETE of an unknown investment, cash entry and debt return 404

## 2. Validation

- [x] 2.1 Add Bean Validation limits (money, quantity, percentage, interest, dates, text length) to the request VOs in `vo/investment`, `vo/cashflow`, `vo/balance`, `vo/category`; verify one test per rule from the spec
- [x] 2.2 Trim incoming strings once with a string deserializer registered in `JacksonConfiguration`; verify a blank name fails and "  Gold " is stored as "Gold"
- [x] 2.3 In `InvestmentServiceImpl` reject negative/zero quantity or unit price instead of defaulting, and reject a sale date before the investment date; verify tests
- [x] 2.4 Add `FinancialCategoryRepository.findByCodeAndDomain` and use it in investment and cash entry create/update; verify wrong-type category tests return 400
- [x] 2.5 Set `spring.data.web.pageable.max-page-size: 100` in `application.yml`; verify `size=100000` returns at most 100 rows

## 3. UI

- [x] 3.1 Rewrite the fixed messages in `error.interceptor.ts` (unreachable, 403, 404, 500) in plain words without "offline resilient mode"; verify the interceptor spec
- [x] 3.2 Add matching `min`, `max`, `maxlength` attributes to investment and cash entry form inputs; verify a too-large amount shows a field error before saving
- [x] 3.3 Verify no template uses `innerHTML` (`grep -rn innerHTML imui/src`)
- [x] 3.4 The investment form leaves an empty quantity or unit price out of the request (instead of sending 0, which 2.3 rejects), so the server works them out; verify a spec test and adding a holding with only a total cost in the browser

## 4. Docs

- [x] 4.1 Update `docs/low-level-design.md` section 5 with the status code table and the fixed 500 message; add field limits to `docs/api-reference.md`; verify they match the code
