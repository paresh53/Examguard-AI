export type Tenant = { id: string; name: string; createdAt: string };
export type Exam = { id: string; tenantId: string; title: string; description: string | null; status: 'DRAFT' | 'PUBLISHED' | 'CLOSED'; startsAt: string | null; endsAt: string | null; createdAt: string };
const API = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';
async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API}${path}`, { ...init, headers: { 'Content-Type': 'application/json', ...init?.headers } });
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
