# 0015. Cloud credentials outside the application

- Status: Accepted
- Date: 2026-12-02

## Context

The `cloud-eu` profile needs the Supabase database password and the S3 keys
for cover storage. They lived in `src/main/resources/application-cloud-eu.properties`.
The file was ignored by Git, but every local build copied it into the jar, so
any executable built on the owner's machine carried the credentials. The
application is going to be shared as a Windows executable (stage 9).

## Decision

- The build never packages `application-cloud*.properties`: the parent
  `pom.xml` excludes them from resources, and a test checks that the profile
  file is not on the classpath.
- The application imports optional configuration from the user's folder:
  `spring.config.import=optional:file:${LOCALAPPDATA}/HomeApp/config/`
  (falls back to the home folder outside Windows). Spring reads
  `application.properties` and `application-<profile>.properties` from there,
  so `application-cloud-eu.properties` in that folder enables the cloud
  profile with its credentials.
- Each person keeps their own file; nothing secret is in the repository, the
  jar, the executable or the GitHub release.

## Consequences

### Positive
- A leaked or shared executable does not reveal any credentials.
- Credentials can be changed without rebuilding the application.

### Negative / trade-offs
- The file is stored in plain text in the user's profile folder; anyone with
  access to that Windows account can read it (accepted for a home application,
  see decision D11 in the plan; revisit when users and roles arrive).
- Credentials that were packaged before this change must be rotated.
