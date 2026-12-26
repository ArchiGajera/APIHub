# Security status
"Tested" means an automated check passed here. "Written" means the code has never been built or run.

| Control | Status |
|---|---|
| SSRF address rules, local allowlist | Tested (unit) |
| Forwarder: pinned address, no redirects, timeout, size limit, header injection | Tested (unit, HTTP only; TLS untested) |
| Atomic quota, Redis rate limit | Tested standalone |
| 256-bit keys and hashing | Tested (unit) |
| BCrypt, JWT, refresh rotation and reuse revocation | Written |
| Role, organization and ownership checks | Written |
| Gateway header allowlist, sandboxed responses, correlation ID | Written |
| Safe error responses | Written, partial: only API and validation errors are formatted |
| CORS | Not configured; the frontend uses a same-origin proxy |
| Login rate limiting, audit log, encrypted upstream credentials | Not built |
