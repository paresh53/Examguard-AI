import React, { useEffect, useState } from 'react';
import { apiConfigured, createExam, createTenant, listExams, type Exam, type Tenant } from './api';
import { createRoot } from 'react-dom/client';
import './style.css';

function App() {
  const [tenant, setTenant] = useState<Tenant | null>(null);
  const [tenantName, setTenantName] = useState('');
  const [title, setTitle] = useState('');
  const [exams, setExams] = useState<Exam[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  async function loadExams(id: string) {
    try { setExams(await listExams(id)); } catch (e) { setError(e instanceof Error ? e.message : 'Could not load exams'); }
  }
  useEffect(() => { if (tenant) void loadExams(tenant.id); }, [tenant]);
  async function handleCreateTenant(e: React.FormEvent) {
    e.preventDefault(); setBusy(true); setError(''); setNotice('');
    try { const created = await createTenant(tenantName.trim()); setTenant(created); setTenantName(''); setNotice('Institute workspace created.'); }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not create workspace'); }
    finally { setBusy(false); }
  }
  async function handleCreateExam(e: React.FormEvent) {
    e.preventDefault(); if (!tenant) return; setBusy(true); setError(''); setNotice('');
    try { await createExam(tenant.id, { title: title.trim() }); setTitle(''); await loadExams(tenant.id); setNotice('Exam saved as draft.'); }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not create exam'); }
    finally { setBusy(false); }
  }
  return <main className="shell">
    <header><div className="brand">EG</div><div><strong>ExamGuard AI</strong><small>Examination command center</small></div><span className="pill">FOUNDATION</span></header>
    <section className="hero"><p className="eyebrow">SECURE ASSESSMENT PLATFORM</p><h1>Every exam.<br/><em>Under control.</em></h1><p className="intro">Create assessments, manage candidates and review exam integrity from one workspace.</p></section>
    <section className="workspace">
      <div className="section-head"><div><p className="eyebrow">WORKSPACE</p><h2>Institute and exams</h2></div><span className={apiConfigured ? "state" : "state muted"}>{apiConfigured ? "API configured" : "Preview only · API not connected"}</span></div>
      {!tenant ? <form onSubmit={handleCreateTenant} className="create-form"><label htmlFor="tenant">Create your institute workspace</label><div className="form-row"><input id="tenant" value={tenantName} onChange={e=>setTenantName(e.target.value)} placeholder="Institute name" maxLength={160} required/><button disabled={busy || !tenantName.trim()}>{busy?'Creating…':'Create workspace'}</button></div></form> : <><div className="tenant-bar"><div><small>ACTIVE WORKSPACE</small><strong>{tenant.name}</strong></div><button className="secondary" onClick={()=>{setTenant(null);setExams([]);setNotice('')}}>Switch workspace</button></div><form onSubmit={handleCreateExam} className="create-form"><label htmlFor="exam">Create an exam</label><div className="form-row"><input id="exam" value={title} onChange={e=>setTitle(e.target.value)} placeholder="e.g. Mathematics – Midterm" maxLength={200} required/><button disabled={busy || !title.trim()}>{busy?'Saving…':'Add draft exam'}</button></div></form><div className="exam-list"><div className="list-title">Recent exams <span>{exams.length}</span></div>{exams.length===0?<p className="empty">No exams yet. Create your first draft above.</p>:exams.map(exam=><div className="exam-row" key={exam.id}><div><strong>{exam.title}</strong><small>{exam.createdAt ? new Date(exam.createdAt).toLocaleString() : 'Just created'}</small></div><span className="draft">{exam.status}</span></div>)}</div></>}
      {error && <p className="error" role="alert">{error}</p>}{notice && <p className="notice" role="status">{notice}</p>}
    </section>
    <section className="grid"><article><span className="number">01</span><h2>Exam management</h2><p>Create institute workspaces and draft exams. Question banks, scheduling and evaluation are next.</p><span className="state">API foundation available</span></article><article><span className="number">02</span><h2>Secure exam client</h2><p>A dedicated Windows experience designed for controlled exam sessions.</p><span className="state muted">Planned · device validation required</span></article><article><span className="number">03</span><h2>AI proctoring</h2><p>Surface reviewable signals with transparent evidence and human oversight.</p><span className="state muted">Planned · human review required</span></article></section>
    <footer>Privacy-first by design · Automated flags are not misconduct verdicts.</footer>
  </main>;
}
createRoot(document.getElementById('root')!).render(<React.StrictMode><App /></React.StrictMode>);
