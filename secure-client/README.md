# ExamGuard Secure Client (Windows)

This is the Windows endpoint for supervised exam sessions. It is intentionally a starter shell, not a certified lockdown browser.

## Security boundary
A normal desktop application cannot guarantee that a candidate cannot switch desktops, use another device, capture the screen externally, or bypass local controls. Production lockdown requires managed Windows devices and an administrator-enforced Assigned Access / Shell Launcher / Intune policy, a signed installer, tamper testing, and an approved recovery process.

## Planned implementation
- .NET 8 Windows desktop shell
- Exam session launch and server-authoritative timer
- Full-screen supervised exam view
- Connection-loss handling and local event queue
- Device and policy preflight
- Signed installer and managed kiosk policy integration

Do not use this starter shell for high-stakes exams until the controls above are implemented and independently tested.
