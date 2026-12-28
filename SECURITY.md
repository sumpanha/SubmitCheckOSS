# Security Policy

## Reporting a Vulnerability

Academic documents often contain sensitive or unpublished student research. Please **do not** open public GitHub issues for security vulnerabilities.

Instead, report vulnerabilities privately through GitHub Security Advisories on this repository. Include:
- Affected component (backend endpoint, parser, storage layer, frontend)
- Reproduction steps or proof-of-concept
- Expected vs. actual impact

We aim to acknowledge reports within 72 hours and publish fixes promptly.

## Security Guarantees & Boundaries

- Student uploads are validated by file extension, MIME type, magic bytes, and size limits before parsing.
- Uploaded files are stored under opaque UUID keys outside public web roots.
- External AI providers are **disabled by default** and require explicit user opt-in.
- Uploaded documents are never used for model training by default.
