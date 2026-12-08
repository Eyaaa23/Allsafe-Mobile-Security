# Final compliance check

This checklist follows a second reading of the two-page `Projet.pdf` and the additional project request. The [requirements audit](REQUIREMENTS_AUDIT.md) traces the handout sections in order.

| Requirement | Status | Verified deliverable or evidence |
| --- | --- | --- |
| Existing mobile app and description | Complete | Allsafe comes from the original upstream project. The [README](../README.md) and report introduction describe its Android navigation and local mechanisms. |
| Three to five weaknesses with rationale and MASVS references | Complete | The report describes four scoped findings and their causes and consequences. The [control references](MASVS.md) link to v2.1.0 and map historical V1–V8 themes. The handout's MASVS-NETWORK-3 example is absent from v2.1.0. |
| Implement and explain feasible measures | Complete | The four existing fixes were reviewed against their entry points. The [scoped diff](evidence/baseline/scoped-source.diff) and report explain how each fix addresses the finding. MD5 and the other known training weaknesses remain outside scope. |
| Preserve CI and exercise the pinned builds | Complete | The [Stage 1 run](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175075738) passed 14/14 checks. The [manual baseline-only dispatch](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175252007) built the original. The same workflow is configured on `main` and was triggered by the [merge into main](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48177675642). |
| Corrected-behavior tests and upgrade | Complete | The [delivery run](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175641037) passed 16/16 emulator checks and the separate SQL source check. Both new checks ran on the hardened APK only. The preference migration kept the unrelated setting across a compatible signed upgrade. |
| Evidence upload on failure | Verified in workflow | Both upload steps use `if: always()`. The [historical failed run](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48119653510) published evidence. Upload of the newly added APK artifact after a failing step is non testé in this delivery. |
| Report cover and page count | Complete | The A4 [PDF report](deliverables/Rapport-Allsafe.pdf) has eight numbered pages including the cover, plus two numbered appendix pages. The cover gives both names, class, institution, module, title and application. The [Word version](deliverables/Rapport-Allsafe.docx) was rendered to produce and check the PDF. |
| Report introduction, analysis, measures, conclusion and appendices | Complete | The report covers methods, before/after snippets, results, difficulties and technical lessons. Appendices give two real images, an IPC diagram, instrumentation extracts, code and references. |
| Personal reflections | Team action | Both students complete their own account of their work and learning in the [personal review](REFLECTIONS_REVIEW.md). |
| Presentation in PowerPoint and PDF | Complete | The [PPTX](deliverables/Soutenance-Allsafe.pptx) and [PDF](deliverables/Soutenance-Allsafe.pdf) each have eight rendered slides. Every slide has French notes in PowerPoint and as a PDF comment. The [proposed plan](TEAM_PLAN.md) allocates four slides to each student. |
| Repository, license and no APKs in Git | Complete with license discrepancy recorded | The original license is Apache 2.0 and was preserved byte for byte. The pinned upstream README's GPLv3 wording conflicts with its license file. The project README records both facts and attributes Allsafe upstream. |
| APK manifest and ZIP | Complete | The [manifest](evidence/APK_MANIFEST.tsv) matches both downloaded binaries from the delivery run. The [release ZIP](https://github.com/KHULA-SH/Allsafe-mobile-project/releases/tag/allsafe-course-delivery) includes the pair, the documents and CI evidence. The archive was extracted and both APK hashes were checked again. |

## Scope of validation

The Android results come from an API 34 disposable emulator with local dummy data. The two hardened-only scenarios on the original are **non testé**. Other Android versions, remote challenge screens, backup restoration and Windows execution are **non testé**. The source analysis and the CI evidence are linked from the [evidence index](evidence/README.md).
