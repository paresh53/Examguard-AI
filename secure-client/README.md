# ExamGuard Cross-Platform Secure Exam Client

The product requirement is cross-platform: the exam experience must not be tied to one desktop operating system. The browser-based institute dashboard and Java API remain OS-independent. Desktop enforcement is implemented through platform adapters because Windows and macOS expose different security controls.

## Target architecture

- **Shared client core:** exam-session lifecycle, server-authoritative timer, question rendering, answer queue, network recovery, telemetry contracts, accessibility and update checks.
- **Windows adapter:** managed kiosk deployment using Windows Assigned Access / Shell Launcher / Intune policies. The existing `ExamGuard.SecureClient` WPF project is a Windows prototype only.
- **macOS adapter:** managed-device deployment using Apple MDM configuration and supported single-app / assessment-mode capabilities where applicable. Do not claim lockdown on unmanaged Macs.
- **Linux adapter:** future managed-kiosk adapter; not part of the current supported release.
- **Backend contract:** clients authenticate a candidate session and obtain exam policy from the server. The client must never decide the official start/end time or final submission state.

## Repository status

- `ExamGuard.SecureClient/`: Windows WPF starter shell; not a certified lockdown browser.
- Shared cross-platform client core and macOS adapter: not implemented yet.
- Candidate authentication, session token exchange and signed installers: not implemented yet.

## Security boundary

A normal desktop application cannot guarantee that a candidate cannot switch desktops, use another device, capture the screen externally, or bypass local controls. Production lockdown requires managed devices, OS-enforced policy, signed installers, tamper testing, a documented recovery process and independent security testing.

Do not use the current starter shell for high-stakes exams. Any proctoring signal is a review cue, not an automatic misconduct verdict. Provide candidate notice and consent, minimize collected data, apply retention limits, and keep a human review and appeal process.
