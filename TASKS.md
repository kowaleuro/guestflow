# Tasks

Keep one task in progress at a time. Start commit messages with the task ID, e.g. `GF-2 Return 401 for unauthenticated requests`.

## In progress

## To do

- [ ] **GF-1** Move the JWT secret to an environment variable
  - Done when: `application.properties` uses `${JWT_SECRET}`, the secret has a new value, and tests run with a dummy one
- [ ] **GF-2** Return 401 instead of 403 when the user is not authenticated
  - Done when: a missing token, a bad token and a wrong password all return 401
- [ ] **GF-3** Add `AuthenticationTest`
  - Done when: it covers valid, missing, expired and malformed tokens, an unknown user, and login with a correct and a wrong password
  - Also add `getMe_returns401_whenNotLoggedIn` to `GuestControllerTest`
  - Needs: GF-2
- [ ] **GF-4** Let guests log in
  - Done when: a newly registered guest can log in and read `GET /guest/me`
- [ ] **GF-5** Limit sponsors to their own guests
  - Done when: a sponsor gets 403 when listing or approving another sponsor's guests
  - Decide first: who approves self-registered guests, since they have no sponsor?
- [ ] **GF-6** Fill in `sponsorSummary` in `GuestMapper`
  - Done when: a sponsored guest's response includes the sponsor
- [ ] **GF-7** Remove `isTokenExpired`
  - Done when: `JwtFilter` relies on the exception thrown for expired tokens

## Later

- [ ] Send guests a temporary access code after approval, instead of a password
- [ ] Explore RADIUS integration

## Done

- [x] Add role rules for sponsor and guest endpoints
- [x] Add `GET /guest/me`
- [x] Set up security in the controller tests
