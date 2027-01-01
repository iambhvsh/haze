# Security Policy

## Supported Versions

Security fixes are maintained on the current platform branches of `iambhvsh/haze`:

| Branch | Platform | Supported |
| --- | --- | --- |
| `android` | Android / Android TV | Yes |
| `apple` | macOS / iOS | Yes |
| `windows` | Windows | Yes |

## Reporting a Vulnerability

Do not open a public GitHub issue for security vulnerabilities.

Instead, report vulnerabilities privately using GitHub Security Advisories on this repository:
https://github.com/iambhvsh/haze/security/advisories/new

Include as much of the following as you can:

- Affected branch, version, and platform
- Clear steps to reproduce or a minimal proof of concept
- Potential impact (data exposure, remote execution, bypass, etc.)
- Any suggested fix or mitigation

You can expect an acknowledgment within 7 days. Once confirmed, we will coordinate a fix and credit
you in the advisory if you would like.

## Scope Notes

- Keep API keys, keystores, and signing credentials out of reports and issues.
- Reports about third-party streaming sources or external websites should be directed to those
  services unless the vulnerability is in Haze itself (for example, URL validation, WebView
  isolation, Cast LAN proxy exposure, or unsafe intent handling).
