# OWASP MASVS references

The project uses OWASP MASVS **v2.1.0**. Each control below was checked on the official MASVS site and in the version-tagged source. The entries describe the relevant control for each finding. The project covers four local paths. [OWASP MASVS](https://mas.owasp.org/MASVS/) · [v2.1.0 release](https://github.com/OWASP/masvs/releases/tag/v2.1.0)

| Finding | Official control | Applicability |
| --- | --- | --- |
| User input in Logcat | [MASVS-STORAGE-2](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-2/) | The app prevents leakage of sensitive data. Logcat is an unintended destination in this path. |
| Plaintext credentials and upgrade cleanup | [MASVS-STORAGE-1](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-1/) | The app securely stores sensitive data. This form has no need for persistence, so the hardened flow eliminates it and removes legacy values. |
| Concatenated login query | [MASVS-CODE-4](https://mas.owasp.org/MASVS/controls/MASVS-CODE-4/) | The app validates and sanitizes untrusted inputs. Bound values cannot change the SQL statement's structure. The login also stops exposing stored hashes in the UI. |
| Exported notes provider | [MASVS-PLATFORM-1](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-1/) | The app uses IPC securely. The notes provider has internal callers, so it is kept private. |

## V1 to V8 crosswalk

The assignment refers to the numbered requirements of MASVS v1.x. This crosswalk matches their principal subjects to v2.1.0 groups. Some requirements were reorganized or absorbed into other controls. [v1.5.0 contents](https://github.com/OWASP/masvs/blob/v1.5.0/Document/SUMMARY.md) · [v2.0.0 refactoring](https://github.com/OWASP/masvs/releases/tag/v2.0.0)

| MASVS v1.x | Main v2.1.0 counterpart |
| --- | --- |
| V1 Architecture, design and threat modeling | Cross-cutting design work. There is no dedicated V1 successor group. |
| V2 Data storage and privacy | MASVS-STORAGE. MASVS-PRIVACY addresses privacy topics and was introduced in v2.1.0. |
| V3 Cryptography | MASVS-CRYPTO |
| V4 Authentication and session management | MASVS-AUTH |
| V5 Network communication | MASVS-NETWORK |
| V6 Platform interaction | MASVS-PLATFORM. Input handling is also covered by MASVS-CODE-4. |
| V7 Code quality and build settings | MASVS-CODE for code quality and updates. Some hardening topics fall under MASVS-RESILIENCE. |
| V8 Resilience | MASVS-RESILIENCE |

The assignment cites `MASVS-NETWORK-3` as an example. The v2.1.0 network group lists [MASVS-NETWORK-1](https://mas.owasp.org/MASVS/controls/MASVS-NETWORK-1/) and [MASVS-NETWORK-2](https://mas.owasp.org/MASVS/controls/MASVS-NETWORK-2/). Network validation was outside this project. [Version-tagged control catalog](https://github.com/OWASP/masvs/tree/v2.1.0/controls)
