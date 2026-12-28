# SubmitCheck Accessibility & Security Review

## 1. Accessibility Review (WCAG 2.1 AA)

- **Color Contrast:** Light and dark surface/text tokens (`#111827` on `#ffffff` / `#f4f4f5` on `#12151e`) meet WCAG AA 4.5:1+ contrast ratios. Semantic badges pair high-contrast text with distinct borders and explicit text labels (`Met`, `Partially met`, `Not met`, `Needs manual review`, `Unable to determine`) so status is never conveyed by color alone.
- **Keyboard & Focus Management:** Interactive buttons, links, form controls, and split-view requirement buttons use native `<button>`, `<a>`, `<select>`, and `<input>` elements with visible `focus-visible:ring-2` outlines.
- **Semantic Landmarks & ARIA:** Pages expose `<header>`, `<nav aria-label=...>`, `<main>`, `<section aria-label=...>`, `<article>`, `role="alert"` on error/disclaimer banners, and `role="tablist"` on filter/tool bars.
- **Performance:** Route-level code splitting via `React.lazy` keeps initial bundle loading lean across low-bandwidth campus networks.

## 2. Security Verification Matrix

| Control | Implementation | Verified By |
|---|---|---|
| Password storage | BCrypt (strength 12) | `AuthIntegrationTest` |
| Object-level authorization | Per-user assignment ownership & per-group membership checks | `AssignmentAndDocumentIntegrationTest`, `GroupWorkspaceIntegrationTest` |
| Upload safety | Extension allowlist, magic-byte inspection, OOXML zip path-traversal guard, size limits, UUID storage keys | `DocumentParserServiceTest`, `AssignmentAndDocumentIntegrationTest` |
| Malware scanning | Pluggable `MalwareScanner` + production `ClamAvMalwareScanner` (`INSTREAM`) | Conditional bean config |
| HTTP Security Headers | `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`, `Cache-Control: no-store` | `SecurityHardeningIntegrationTest` |
| Abuse protection | Per-IP sliding-window `RateLimitingFilter` (`429` + `Retry-After`) | `SecurityHardeningIntegrationTest` |
| Ethical AI & integrity | Opt-in consent defaults `false`; experimental AI detection returns `DISABLED`/`UNAVAILABLE` with zero synthetic scores | `Phase3AcademicQualityIntegrationTest`, `AcademicQualityPage.test.tsx` |
