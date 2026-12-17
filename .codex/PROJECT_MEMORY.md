# Nothing Lab project memory

## Dead-code audit claim, 2026-12-13

- Mistake: Claimed the whole codebase had been checked after removing only two unused Compose files. The evidence did not support that claim.
- Correction: Scanned all 178 production Kotlin/Java files for declarations with no source references, then checked Android manifest entry points. Removed `ChevronBadge`, `WidgetPreviewDialog`, and three unused `ThemeDimensions` properties in addition to the earlier two files. The search is a source-reference audit, not proof that every line is needed or that all runtime paths work.
- Status: Claim corrected. Do not call a partial or text-based audit a proof that every variable and function is used. Check framework, manifest, resource, and reflective entry points before deletion. Do not run builds or tests unless requested by the project workflow.
