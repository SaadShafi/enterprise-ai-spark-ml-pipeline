# Threat model: Scalable ML Pipeline on Spark (Lakehouse)

Method: STRIDE per data flow, reviewed at every release. Assets: model decisions, input
data (may contain personal data), model artifacts, credentials and the audit trail.

| Threat (STRIDE) | Example | Mitigation |
| --- | --- | --- |
| Spoofing | Caller forges identity | OAuth2 JWT validated against the issuer; service token between Java and Python |
| Tampering | Modified request or model artifact | TLS in transit; input validation; signed, checksummed model artifacts (roadmap) |
| Repudiation | "I never made that decision" | Audit record per decision with model version and masked subject |
| Information disclosure | Personal data in logs or errors | Masking in logs; no stack traces or internal messages in responses |
| Denial of service | Huge payloads, slow model | Body and feature limits; timeouts; circuit breaker; rate limiting (roadmap) |
| Elevation of privilege | Calling the API without the right scope | Scope-based authorisation, deny by default, ArchUnit-enforced layering |

## Project-specific risks

- Column-level masking
- Table access control
- Audit of data access

## Out of scope for the starter

Network policies, WAF and secret rotation belong to the deployment platform and are
documented in the deploy tutorial.
