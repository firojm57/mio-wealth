# Proposal

## Why

Mio Wealth asks Indian users for their name, e-mail, phone and a full record of what they own and owe, but shows no privacy notice, no terms and asks for no consent. India's Digital Personal Data Protection Act, 2023 and the DPDP Rules notified in November 2025 require a clear notice of what personal data is collected and why, consent given by a clear action, an easy way to withdraw it, and a way to raise grievances; most of these duties apply from about May 2027, and building them before the public launch avoids collecting data now without consent. Because the app shows financial figures, users also need to be told plainly that it does not give investment advice and is not registered with SEBI.

## What Changes

- Two public pages, `/privacy` and `/terms`, in plain English, readable without signing in and linked from the login and sign-up pages and from the side menu:
  - **Privacy notice:** what is collected, why (only to show the user their own records), that it is stored in India and not sold or shared, how long it is kept, the user's rights (access, correction, erasure, withdrawing consent, nominating someone, grievances), the grievance contact, and the right to complain to the Data Protection Board of India. States that only strictly necessary cookies are used.
  - **Terms of use:** free service, no investment advice and not SEBI-registered, user is responsible for what they enter, keeping their password safe, service provided as is.
- Sign-up requires an unticked "I agree to the Terms of use and have read the Privacy notice" checkbox; the server rejects a registration without it and records when the user agreed and to which version.
- A one-line "Mio Wealth does not give investment advice" note in the app footer area of the side menu.

## Capabilities

### New Capabilities
- `legal-and-consent`: the privacy notice, terms and the consent recorded at sign-up.

### Modified Capabilities
<!-- None. -->

## Impact

- UI: new `privacy` and `terms` page components and routes, `signup` (checkbox), `login` (links), `side-menu` (links and note), i18n file.
- Server: `UserRegisterVO` (`consent` flag), `User` (`consentedAt`, `consentVersion`), `AuthServiceImpl.register`, the two columns in the shared `V1` script, `app.legal.version` property, `SecurityConfiguration` only if needed for the public routes (covered by `fix-spa-routing`'s permit-all for non-API paths).
- Docs: `docs/security-architecture.md` (personal data handled), `README.md` (where the legal texts live).
- **Firoj's steps (outside the code):** have a lawyer review both texts before launch; provide the grievance contact e-mail; confirm the operator's name to show.

## Out of scope

- Asking existing users to accept a new version when the texts change: the version is recorded now; a re-consent screen is added the first time a material change is made.
- Data export and account deletion (the rights the notice promises): `add-data-rights`.
- Notices in the other 22 Eighth Schedule languages: the Rules require offering them; English goes first, translations are tracked before the obligations apply.
- Breach notification procedures: an operational runbook in `docs/deployment.md` written with the lawyer's review.
