export type Tenant = { id: string; name: string; createdAt: string };
export type Exam = { id: string; tenantId: string; title: string; description: string | null; status: 'DRAFT' | 'PUBLISHED' | 'CLOSED'; startsAt: string | null; endsAt: string | null; createdAt: string };
export type Candidate = { id: string; fullName: string; email: string; createdAt: string };
export type Question = { id: string; examId: string; prompt: string; optionsJson: string; correctOption: number; points: number; createdAt: string };
export type Session = { id: string; examId: string; candidateId: string; status: string; startedAt: string | null; submittedAt: string | null; createdAt: string };
export type ProctoringEvent = { id: string; sessionId: string; eventType: string; severity: string; details: string | null; reviewStatus: string; createdAt: string };

const configuredApi = import.meta.env.VITE_API_BASE_URL?.trim();
const localDevelopment = ['localhost', '127.0.0.1'].includes(window.location.hostname);
export const apiConfigured = Boolean(configuredApi || localDevelopment);
const API = configuredApi || (localDevelopment ? 'http://localhost:8080' : '');

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  if (!API) throw new Error('The online preview is live, but its backend API has not been deployed or connected yet. Deploy the API and set VITE_API_BASE_URL to enable workspace data.');
  let response: Response;
  try { response = await fetch(`${API}${path}`, { ...init, headers: { 'Content-Type': 'application/json', ...init?.headers } }); }
  catch { throw new Error('Could not reach the ExamGuard API. The backend may be offline or not configured.'); }
  if (!response.ok) { const message = await response.text(); throw new Error(message || `Request failed (${response.status})`); }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}
const tenantHeader=(tenantId:string)=>({'X-Tenant-Id':tenantId});
export const createTenant = (name: string) => request<Tenant>('/api/v1/tenants', { method:'POST', body:JSON.stringify({name}) });
export const listExams = (tenantId:string) => request<Exam[]>('/api/v1/exams',{headers:tenantHeader(tenantId)});
export const createExam = (tenantId:string,input:{title:string;description?:string;startsAt?:string;endsAt?:string}) => request<Exam>('/api/v1/exams',{method:'POST',headers:tenantHeader(tenantId),body:JSON.stringify(input)});
export const listCandidates = (tenantId:string) => request<Candidate[]>('/api/v1/candidates',{headers:tenantHeader(tenantId)});
export const createCandidate = (tenantId:string,input:{fullName:string;email:string}) => request<Candidate>('/api/v1/candidates',{method:'POST',headers:tenantHeader(tenantId),body:JSON.stringify(input)});
export const listQuestions = (tenantId:string,examId:string) => request<Question[]>(`/api/v1/exams/${examId}/questions`,{headers:tenantHeader(tenantId)});
export const createQuestion = (tenantId:string,examId:string,input:{prompt:string;options:string[];correctOption:number;points:number}) => request<Question>(`/api/v1/exams/${examId}/questions`,{method:'POST',headers:tenantHeader(tenantId),body:JSON.stringify(input)});
export const createSession = (tenantId:string,examId:string,candidateId:string) => request<Session>(`/api/v1/exams/${examId}/sessions`,{method:'POST',headers:tenantHeader(tenantId),body:JSON.stringify({candidateId})});
export const listEvents = (tenantId:string) => request<ProctoringEvent[]>('/api/v1/proctoring-events',{headers:tenantHeader(tenantId)});
export const reviewEvent = (tenantId:string,eventId:string,reviewStatus:'CONFIRMED'|'DISMISSED'|'PENDING') => request<ProctoringEvent>(`/api/v1/proctoring-events/${eventId}/review`,{method:'PATCH',headers:tenantHeader(tenantId),body:JSON.stringify({reviewStatus})});
export const addProctoringEvent = (tenantId:string,sessionId:string,input:{eventType:string;severity:string;details?:string}) => request<ProctoringEvent>(`/api/v1/sessions/${sessionId}/proctoring-events`,{method:'POST',headers:tenantHeader(tenantId),body:JSON.stringify(input)});
