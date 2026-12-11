# Security Policy

JFramework is a personal open-source project maintained on a best-effort
basis. Security reports are welcome and appreciated.

## Supported versions

Only the latest release line receives security fixes.

| Version | Supported          |
| ------- | ------------------ |
| 1.2.x   | :white_check_mark: |
| < 1.2   | :x:                |

Fixes are applied to the `master` branch and included in the next release;
older versions are not patched individually. If you depend on JFramework,
please keep up with the latest 1.2.x release.

## Reporting a vulnerability

Please **do not open a public issue** for security vulnerabilities.

Report them privately through GitHub's private vulnerability reporting:

1. Go to the repository's **Security** tab.
2. Click **Report a vulnerability**
   (https://github.com/richkmeli/JFramework/security/advisories/new).
3. Include, as far as possible:
   - a description of the issue and its impact;
   - the affected version or commit;
   - steps or a minimal proof of concept to reproduce it;
   - any suggested fix.

Please do not include real credentials, private keys, or production
`SecureData` files in your report — use synthetic test data instead.

## What to expect

- This is a spare-time project, so response times may vary; reports are
  typically acknowledged within a few days.
- Valid reports are fixed on `master` and disclosed in the release notes
  of the first release containing the fix, with credit to the reporter
  unless anonymity is requested.
- Please allow a reasonable time for a fix to be released before public
  disclosure (coordinated disclosure).
- There is no bug bounty program.

## Scope

Reports concerning the cryptographic and authentication components
(`crypto`, `auth`, `auth-core` modules) are especially relevant.
Vulnerabilities in third-party dependencies should also be reported
upstream to the affected project; a heads-up here is still useful so the
dependency can be updated.
