# Assignment requirements audit

The source is the two-page course handout supplied as `Projet.pdf` for Sécurité mobile, S5 Sécurité IT et Confiance Numérique. The handout gives a three-week project window. This audit makes no claim about team time spent. Word output, explicit CI checks and APK packaging come from the project request.

| Handout section | Requirement | Project evidence |
| --- | --- | --- |
| Page 1, objective and §1 | Analyze an existing mobile app, implement feasible improvements and use OWASP MASVS. | The [README](../README.md) identifies Allsafe, the upstream revision and project scope. The [MASVS crosswalk](MASVS.md) identifies the version and historical terminology. |
| Page 1, §2 | Describe the app's general operation. | The README's architecture section and the French report introduction cover navigation and the local challenge components. |
| Page 1, §2 and page 2 | Identify 3–5 potential weaknesses and explain the security impact and MASVS reference for each. | Four findings are scoped. The [baseline inspection](evidence/baseline/README.md), [control references](MASVS.md) and French report analysis cover component, cause and consequence. |
| Page 1, §3 and page 2 | Implement at least one fix for each finding. Document source changes and how they address the relevant controls. | The [scoped diff](evidence/baseline/scoped-source.diff), report's security section and [CI evidence](evidence/README.md) trace the four fixes to source and test results. |
| Page 1, §3 | Keep the improvements feasible and demonstrate security understanding. | The README and report bound the review to four local paths and explain the retained demo MD5 and other weaknesses. |
| Page 1, §4 | PDF report with 5–10 pages excluding appendices. Cover includes student names, class, title and app. | The [French report](deliverables/Rapport-Allsafe.pdf) uses the supplied names, institution, module and class. The final [compliance check](COMPLIANCE.md) records the rendered page count. |
| Pages 1–2, §4 | Introduction, initial analysis and description and rationale for implemented measures. | The French report has dedicated sections for the application, its scope, each weakness and the corresponding change. |
| Page 2, §4 | Conclusion with assessment, difficulties and learning. | The report describes technical results and documented CI difficulties. Personal reflections remain with the students. [Reflection review](REFLECTIONS_REVIEW.md) |
| Page 2, §4 | Appendices with screenshots and diagrams. | The report includes the upstream app image, the CI emulator screenshot, a provider boundary diagram and evidence references. |
| Page 2, §5 | Deliver written PDF report and presentation in PPT and PDF. | [Report PDF](deliverables/Rapport-Allsafe.pdf) · [PowerPoint](deliverables/Soutenance-Allsafe.pptx) · [Slide PDF](deliverables/Soutenance-Allsafe.pdf) |

See [COMPLIANCE.md](COMPLIANCE.md) for final packaging and outstanding items.
