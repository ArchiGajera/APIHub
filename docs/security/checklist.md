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
| Safe error responses | Written (API, validation, malformed, method, 404, 403, and generic 500 fallback formatted without stack traces) |
| CORS | Not configured; the frontend uses a same-origin proxy |
| Login rate limiting | Implemented (per-account+IP and per-IP hashed Redis keys, fail closed; unit-tested policy, Spring wiring uncompiled) |
| Audit log, encrypted upstream credentials | Audit log written; encrypted upstream credentials not built |
