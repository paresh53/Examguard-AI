import React from 'react';
import { createRoot } from 'react-dom/client';
import './style.css';

function App() {
  return <main className="shell">
    <header><div className="brand">EG</div><div><strong>ExamGuard AI</strong><small>Examination command center</small></div><span className="pill">FOUNDATION</span></header>
    <section className="hero"><p className="eyebrow">SECURE ASSESSMENT PLATFORM</p><h1>Every exam.<br/><em>Under control.</em></h1><p className="intro">Create assessments, manage candidates and review exam integrity from one workspace.</p></section>
    <section className="grid">
      <article><span className="number">01</span><h2>Exam management</h2><p>Build question banks, schedule assessments and manage candidate attempts.</p><span className="state">API foundation in progress</span></article>
      <article><span className="number">02</span><h2>Secure exam client</h2><p>A dedicated Windows experience designed for controlled exam sessions.</p><span className="state muted">Planned · device validation required</span></article>
      <article><span className="number">03</span><h2>AI proctoring</h2><p>Surface reviewable signals with transparent evidence and human oversight.</p><span className="state muted">Planned · human review required</span></article>
    </section>
    <footer>Privacy-first by design · Automated flags are not misconduct verdicts.</footer>
  </main>;
}

createRoot(document.getElementById('root')!).render(<React.StrictMode><App /></React.StrictMode>);
