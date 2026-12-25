# ExamGuard AI

A secure online examination platform combining exam management, candidate delivery, a dedicated Windows secure-exam client, and human-reviewed AI proctoring.

## Architecture
- `backend/`: Java 21, Spring Boot, PostgreSQL, Flyway.
- `web/`: React, TypeScript, Vite.
- `secure-client/`: Windows C#/.NET client; OS-level lockdown requires a signed installer and platform-specific testing.
- `ai-proctoring/`: Python service; automated signals are review cues, never automatic misconduct verdicts.
- `infra/`: Docker Compose and AWS Terraform.

## Principles
Tenant isolation, server-authoritative timing, role-based authorization, audit trails, accessibility, candidate consent, data minimization, configurable retention, and human review.

## Status
Foundation milestone in progress. Not production-ready for live/high-stakes exams until authentication, authorization, candidate workflows, secure-client enforcement, proctoring review, security testing, load testing, and disaster recovery are complete.
