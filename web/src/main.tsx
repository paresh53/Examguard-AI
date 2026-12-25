import React, { useEffect, useState } from 'react';
import { apiConfigured, createCandidate, createExam, createQuestion, createTenant, listCandidates, listExams, listQuestions, type Candidate, type Exam, type Question, type Tenant } from './api';
import { createRoot } from 'react-dom/client';
import './style.css';

function App() {
  const [tenant, setTenant] = useState<Tenant | null>(null);
  const [tenantName, setTenantName] = useState('');
  const [title, setTitle] = useState('');
  const [exams, setExams] = useState<Exam[]>([]);
  const [selectedExamId, setSelectedExamId] = useState('');
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [candidateName, setCandidateName] = useState('');
  const [candidateEmail, setCandidateEmail] = useState('');
  const [questionPrompt, setQuestionPrompt] = useState('');
  const [questionOptions, setQuestionOptions] = useState('Option A\nOption B');
  const [correctOption, setCorrectOption] = useState('0');
  const [points, setPoints] = useState('1');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  async function loadExams(id: string) {
    try {
      const rows = await listExams(id);
      setExams(rows);
      if (!selectedExamId && rows.length) setSelectedExamId(rows[0].id);
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not load exams'); }
  }
  async function loadCandidates(id: string) {
    try { setCandidates(await listCandidates(id)); }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not load candidates'); }
  }
  async function loadQuestions(tenantId: string, examId: string) {
    try { setQuestions(await listQuestions(tenantId, examId)); }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not load questions'); }
  }
  useEffect(() => {
    if (!tenant) return;
    void loadExams(tenant.id);
    void loadCandidates(tenant.id);
  }, [tenant]);
  useEffect(() => {
    if (tenant && selectedExamId) void loadQuestions(tenant.id, selectedExamId);
    else setQuestions([]);
  }, [tenant, selectedExamId]);

  async function handleCreateTenant(e: React.FormEvent) {
    e.preventDefault(); setBusy(true); setError(''); setNotice('');
    try { const created = await createTenant(tenantName.trim()); setTenant(created); setTenantName(''); setNotice('Institute workspace created.'); }
    catch (e) { setError(e instanceof Error ? e.message : 'Could not create workspace'); }
    finally { setBusy(false); }
  }
  async function handleCreateExam(e: React.FormEvent) {
    e.preventDefault(); if (!tenant) return; setBusy(true); setError(''); setNotice('');
    try {
      const created = await createExam(tenant.id, { title: title.trim() });
      setTitle(''); await loadExams(tenant.id); setSelectedExamId(created.id); setNotice('Exam saved as draft.');
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not create exam'); }
    finally { setBusy(false); }
  }
  async function handleCreateCandidate(e: React.FormEvent) {
    e.preventDefault(); if (!tenant) return; setBusy(true); setError(''); setNotice('');
    try {
      await createCandidate(tenant.id, { fullName: candidateName.trim(), email: candidateEmail.trim() });
      setCandidateName(''); setCandidateEmail(''); await loadCandidates(tenant.id); setNotice('Candidate added to this workspace.');
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not add candidate'); }
    finally { setBusy(false); }
  }
  async function handleCreateQuestion(e: React.FormEvent) {
    e.preventDefault(); if (!tenant || !selectedExamId) return;
    const options = questionOptions.split('\n').map(x => x.trim()).filter(Boolean);
    const answer = Number(correctOption);
    if (options.length < 2 || !Number.isInteger(answer) || answer < 0 || answer >= options.length) {
      setError('Add at least two options and choose a valid correct option index.'); return;
    }
    setBusy(true); setError(''); setNotice('');
    try {
      await createQuestion(tenant.id, selectedExamId, { prompt: questionPrompt.trim(), options, correctOption: answer, points: Number(points) });
      setQuestionPrompt(''); await loadQuestions(tenant.id, selectedExamId); setNotice('Question added to the selected exam.');
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not add question'); }
    finally { setBusy(false); }
  }

  return <main className="shell">
    <header><div className="brand">EG</div><div><strong>ExamGuard AI</strong><small>Examination command center</small></div><span className="pill">FOUNDATION</span></header>
    <section className="hero"><p className="eyebrow">SECURE ASSESSMENT PLATFORM</p><h1>Every exam.<br/><em>Under control.</em></h1><p className="intro">Create assessments, manage candidates and review exam integrity from one workspace.</p></section>
    <section className="workspace">
      <div className="section-head"><div><p className="eyebrow">WORKSPACE</p><h2>Institute and exams</h2></div><span className={apiConfigured ? "state" : "state muted"}>{apiConfigured ? "API configured" : "Preview only · API not connected"}</span></div>
      {!tenant ? <form onSubmit={handleCreateTenant} className="create-form"><label htmlFor="tenant">Create your institute workspace</label><div className="form-row"><input id="tenant" value={tenantName} onChange={e=>setTenantName(e.target.value)} placeholder="Institute name" maxLength={160} required/><button disabled={busy || !tenantName.trim()}>{busy?'Creating…':'Create workspace'}</button></div></form> : <>
        <div className="tenant-bar"><div><small>ACTIVE WORKSPACE</small><strong>{tenant.name}</strong></div><button className="secondary" onClick={()=>{setTenant(null);setExams([]);setCandidates([]);setQuestions([]);setSelectedExamId('');setNotice('')}}>Switch workspace</button></div>
        <form onSubmit={handleCreateExam} className="create-form"><label htmlFor="exam">Create an exam</label><div className="form-row"><input id="exam" value={title} onChange={e=>setTitle(e.target.value)} placeholder="e.g. Mathematics – Midterm" maxLength={200} required/><button disabled={busy || !title.trim()}>{busy?'Saving…':'Add draft exam'}</button></div></form>
        <div className="exam-list"><div className="list-title">Recent exams <span>{exams.length}</span></div>{exams.length===0?<p className="empty">No exams yet. Create your first draft above.</p>:exams.map(exam=><button type="button" className={selectedExamId===exam.id?'exam-row selected':'exam-row'} key={exam.id} onClick={()=>setSelectedExamId(exam.id)}><span><strong>{exam.title}</strong><small>{exam.createdAt ? new Date(exam.createdAt).toLocaleString() : 'Just created'}</small></span><span className="draft">{exam.status}</span></button>)}</div>
        <div className="management-grid">
          <section className="management-panel"><div className="panel-heading"><h3>Candidate register</h3><span>{candidates.length} total</span></div>
            <form onSubmit={handleCreateCandidate} className="stack-form"><label htmlFor="candidate-name">Full name</label><input id="candidate-name" value={candidateName} onChange={e=>setCandidateName(e.target.value)} placeholder="Candidate name" maxLength={160} required/><label htmlFor="candidate-email">Email</label><input id="candidate-email" type="email" value={candidateEmail} onChange={e=>setCandidateEmail(e.target.value)} placeholder="candidate@example.com" maxLength={254} required/><button disabled={busy || !candidateName.trim() || !candidateEmail.trim()}>Add candidate</button></form>
            <ul className="compact-list">{candidates.slice(0,6).map(c=><li key={c.id}><span>{c.fullName}</span><small>{c.email}</small></li>)}</ul>
          </section>
          <section className="management-panel"><div className="panel-heading"><h3>Question bank</h3><span>{questions.length} questions</span></div>
            {!selectedExamId?<p className="empty">Create or select an exam first.</p>:<><form onSubmit={handleCreateQuestion} className="stack-form"><label htmlFor="question-prompt">Question</label><textarea id="question-prompt" value={questionPrompt} onChange={e=>setQuestionPrompt(e.target.value)} placeholder="Enter the question" maxLength={10000} required/><label htmlFor="question-options">Options (one per line)</label><textarea id="question-options" value={questionOptions} onChange={e=>setQuestionOptions(e.target.value)} rows={3} required/><div className="inline-fields"><div><label htmlFor="correct-option">Correct option index (starts at zero)</label><input id="correct-option" type="number" min="0" value={correctOption} onChange={e=>setCorrectOption(e.target.value)} required/></div><div><label htmlFor="question-points">Points</label><input id="question-points" type="number" min="1" max="1000" value={points} onChange={e=>setPoints(e.target.value)} required/></div></div><button disabled={busy || !questionPrompt.trim()}>Add question</button></form><ul className="compact-list">{questions.slice(0,5).map((q,i)=><li key={q.id}><span>{i+1}. {q.prompt}</span><small>{q.points} points</small></li>)}</ul></>}
          </section>
        </div>
      </>}
      {error && <p className="error" role="alert">{error}</p>}{notice && <p className="notice" role="status">{notice}</p>}
    </section>
    <section className="grid"><article><span className="number">01</span><h2>Exam management</h2><p>Create exams, maintain a candidate register and build question banks.</p><span className="state">Workspace APIs connected</span></article><article><span className="number">02</span><h2>Secure exam client</h2><p>Cross-platform client architecture with operating-system-specific security enforcement.</p><span className="state muted">In development · platform controls pending</span></article><article><span className="number">03</span><h2>AI proctoring</h2><p>Surface reviewable signals with transparent evidence and human oversight.</p><span className="state muted">In development · human review required</span></article></section>
    <footer>Privacy-first by design · Automated flags are not misconduct verdicts.</footer>
  </main>;
}
createRoot(document.getElementById('root')!).render(<React.StrictMode><App /></React.StrictMode>);
