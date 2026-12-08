# Proposed team plan

The proposed split gives each person four slides at roughly 50 seconds per slide. Use the PowerPoint Notes pane or the comment icon on each PDF slide.

| Team member | Slides | Preparation responsibility |
| --- | --- | --- |
| Aya HAMIDI | 1, 3, 5, 7 | Introduce Allsafe and the course scope. Explain Logcat and the selective preference migration, the provider's UID boundary, and the provenance of the APK pair. |
| Khaoula SHISSAH | 2, 4, 6, 8 | Present the four findings and MASVS version. Explain parameter binding and generic login feedback, then summarize the CI results and the limits of the review. |

Both should be ready to explain why app-private storage can still be plaintext, how the signed in-place upgrade preserves application data, what a bound SQL parameter does, and why the provider test needs two app identities. Both should be able to locate the evidence for each finding and explain why the two new scenarios ran only on the hardened build.

Before submission, review the report and slide claims together against the [CI evidence](evidence/README.md) and the [APK manifest](evidence/APK_MANIFEST.tsv). Rehearse the handoffs and questions, then write your own reflections in the [review file](REFLECTIONS_REVIEW.md).
