export type Tenant = { id: string; name: string; createdAt: string };
export type Exam = { id: string; tenantId: string; title: string; description: string | null; status: 'DRAFT' | 'PUBLISHED' | 'CLOSED'; startsAt: string | null; endsAt: string | null; createdAt: string };

const configuredApi = import.meta.env.VITE_API_BASE_URL?.trim();
const localDevelopment = ['localhost', '127.0.0.1'].includes(window.location.hostname);
export const apiConfigured = Boolean(configuredApi || localDevelopment);
const API = configuredApi || (localDevelopment ? 'http://localhost:8080' : '');

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  if (!API) {
    throw new Error('The online preview is live, but its backend API has not been deployed or connected yet. Workspace creation will work after the API is hosted and configured.');
  }
  let response: Response;
  try {
    response = await fetch(`${API}${path}`, { ...init, headers: { 'Content-Type': 'application/json', ...init?.headers } });
  } catch {
    throw new Error('Could not reach the ExamGuard API. The backend may be offline or not configured.');
  }
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed (${response.status})`);
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}
export const createTenant = (name: string) => request<Tenant>('/api/v1/tenants', { method: 'POST', body: JSON.stringify({ name }) });
export const listExams = (tenantId: string) => request<Exam[]>('/api/v1/exams', { headers: { 'X-Tenant-Id': tenantId } });
export const createExam = (tenantId: string, input: { title: string; description?: string; startsAt?: string; endsAt?: string }) => request<Exam>('/api/v1/exams', { method: 'POST', headers: { 'X-Tenant-Id': tenantId }, body: JSON.stringify(input) });
