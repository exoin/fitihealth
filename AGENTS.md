# AGENTS.md

Mandatory engineering rules for all agents working on FiTi Health:

1. **Scope discipline:** Implement only the current milestone. Do not add features, modules, or scaffolding for future milestones.
2. **Evidence and citations:** Cite an official source (such as `developer.android.com`, `kotlinlang.org`, or `docs.gradle.org`) for every Android API used. Mark any unsourced or unverified claim as `UNVERIFIED`.
3. **Permissions and dependencies:** Never add a permission or a dependency without explicitly asking the project owner first.
4. **Offline-first boundary:** No network code until milestone M12. The merged manifest must not contain `android.permission.INTERNET` before M12.
5. **Verification required:** Every change needs an automated test or a documented manual check.
6. **Traceability sync:** Update `TRACEABILITY.md` in the same change as any requirement, test, or research claim.
