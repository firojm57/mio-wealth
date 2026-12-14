# Tasks

## 1. Texts and pages

- [ ] 1.1 Draft the privacy notice and terms from the product facts (free, India, no advice, user-entered data, retention, rights, grievance contact placeholder); verify every point in the spec's notice and terms requirements is covered
- [ ] 1.2 Add `privacy-page` and `terms-page` components with lazy routes, version date and links from login, sign-up and the side menu, plus the no-advice note; verify both open signed out and on a phone width without sideways scrolling

## 2. Consent

- [ ] 2.1 Add `consented_at` and `consent_version` (both NOT NULL) to `user_login` in shared `V1`, the fields on `User`, `app.legal.version`, and `@AssertTrue consent` on `UserRegisterVO`; store both in `AuthServiceImpl.register`; verify MockMvc tests for 400 without consent (no schema created) and stored values with consent
- [ ] 2.2 Add the unticked checkbox with linked label to the sign-up form, required before submit; verify a component test and a manual sign-up

## 3. Review and docs

- [ ] 3.1 Firoj: have a lawyer review both texts and provide the grievance contact e-mail; apply the changes and set the version date; verify the published pages match the reviewed text
- [ ] 3.2 Describe the personal data handled and where consent is stored in `docs/security-architecture.md`, and where the legal texts live in `README.md`; verify against the code
