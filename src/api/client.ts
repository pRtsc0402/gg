export const API_BASE = 'http://localhost:8081';

let authToken: string | null = null;
export function setAuthToken(token: string | null) {
  authToken = token;
  if (token) localStorage.setItem('auth_token', token);
  else localStorage.removeItem('auth_token');
}

function getTokenFromStorage() {
  if (authToken) return authToken;
  const t = localStorage.getItem('auth_token');
  authToken = t;
  return t;
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  const token = getTokenFromStorage();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  const res = await fetch(`${API_BASE}${path}`, {
    headers,
    ...init,
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}: ${await res.text()}`);
  return parseJsonIfAny<T>(res);
}

async function requestForm<T>(path: string, form: FormData, extra?: RequestInit): Promise<T> {
  const headers: Record<string, string> = {};
  const token = getTokenFromStorage();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  const res = await fetch(`${API_BASE}${path}`, {
    method: 'POST',
    headers,
    body: form,
    ...extra,
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}: ${await res.text()}`);
  return parseJsonIfAny<T>(res);
}

async function parseJsonIfAny<T>(res: Response): Promise<T> {
  if (res.status === 204) return undefined as unknown as T;
  const ct = res.headers.get('content-type') || '';
  // If not JSON, or empty body, return undefined
  if (!/application\/json/i.test(ct)) {
    const text = await res.text();
    if (!text || !text.trim().length) return undefined as unknown as T;
    // Try JSON parse if server accidentally sent JSON without header
    try { return JSON.parse(text) as T } catch { return undefined as unknown as T }
  }
  // JSON content-type: guard empty body
  const text = await res.text();
  if (!text || !text.trim().length) return undefined as unknown as T;
  return JSON.parse(text) as T;
}

export type LatestMetric = { metric: string; value: number; ts: string };
export type ZoneSensor = { id: number; metric: string; unit: string };
export type BucketReading = { bucketStart: string; avgValue: number };
export type ZoneDevice = { id: number; name: string; status: 'online' | 'offline'; updatedAt: string };
export type Zone = { id: number; name: string; description?: string };
export type ZoneAvg = { zoneId: number; zoneName: string; avgTemp: number | null; avgHum: number | null; avgSoil: number | null };
export type Species = {
  id: number;
  name: string;
  description?: string;
  imageUrl?: string;
  type?: string;
  tempMin?: number;
  tempMax?: number;
  soilMoistureMin?: number;
  soilMoistureMax?: number;
};
export type DeviceCreate = { name: string; model?: string; serialNo?: string; isActive?: boolean };
export type DeviceUpdate = Partial<DeviceCreate>;
export type SpeciesHint = {
  speciesId: number;
  name: string;
  currentTemp?: number | null;
  tempMin?: number | null;
  tempMax?: number | null;
  tempStatus: 'ok' | 'low' | 'high' | 'unknown';
  tempMessage: string;
  currentMoisture?: number | null;
  moistureMin?: number | null;
  moistureMax?: number | null;
  moistureStatus: 'ok' | 'low' | 'high' | 'unknown';
  moistureMessage: string;
};

export function toImageUrl(u?: string): string {
  if (!u) return '';
  try {
    const base = new URL(API_BASE);
    // Absolute URL handling
    if (/^https?:\/\//i.test(u)) {
      const url = new URL(u);
      // Normalize '/uploads/...' -> '/...'
      if (url.pathname.startsWith('/uploads/')) {
        url.pathname = url.pathname.replace(/^\/uploads\//, '/');
      }
      // Align localhost port with API_BASE
      const isLocal = (url.hostname === 'localhost' || url.hostname === '127.0.0.1');
      if (isLocal && base.port && url.port && url.port !== base.port) {
        url.port = base.port;
      }
      return url.toString();
    }
    // Relative path handling
    let p = u;
    if (p.startsWith('/uploads/')) {
      p = p.replace(/^\/uploads\//, '/');
    }
    if (p.startsWith('/')) return `${API_BASE}${p}`;
    return p;
  } catch {
    return u || '';
  }
}

export const api = {
  // auth
  register(username: string, password: string, email?: string) {
    return request<{ token: string; username: string }>(`/auth/register`, {
      method: 'POST',
      body: JSON.stringify({ username, password, email }),
    });
  },
  login(username: string, password: string) {
    return request<{ token: string; username: string }>(`/auth/login`, {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
  },
  me() {
    return request<{ id: number; username: string; email?: string; isAdmin?: boolean }>(`/auth/me`);
  },
  getLatestMetrics(zoneId: number) {
    return request<LatestMetric[]>(`/zones/${zoneId}/metrics/latest`);
  },
  getZoneSensors(zoneId: number, metric?: string) {
    const q = metric ? `?metric=${encodeURIComponent(metric)}` : '';
    return request<ZoneSensor[]>(`/zones/${zoneId}/sensors${q}`);
  },
  getDeviceSensors(deviceId: number, metric?: string) {
    const q = metric ? `?metric=${encodeURIComponent(metric)}` : '';
    return request<ZoneSensor[]>(`/devices/${deviceId}/sensors${q}`);
  },
  getZoneDevices(zoneId: number) {
    return request<ZoneDevice[]>(`/zones/${zoneId}/devices`);
  },
  getZones() {
    return request<Zone[]>(`/zones`);
  },
  getZoneAverages(fromISO?: string, toISO?: string) {
    const q: string[] = [];
    if (fromISO) q.push(`from=${encodeURIComponent(fromISO)}`);
    if (toISO) q.push(`to=${encodeURIComponent(toISO)}`);
    const qs = q.length ? `?${q.join('&')}` : '';
    return request<ZoneAvg[]>(`/monitor/avg-by-zone${qs}`);
  },
  getDeviceLatestMetrics(deviceId: number) {
    return request<LatestMetric[]>(`/devices/${deviceId}/metrics/latest`);
  },
  getSensorBucketReadings(sensorId: number, fromISO: string, toISO: string, bucket = '5m') {
    const bucketSeconds = bucket;
    const url = `/sensors/${sensorId}/readings?from=${encodeURIComponent(fromISO)}&to=${encodeURIComponent(toISO)}&bucket=${encodeURIComponent(bucketSeconds)}`;
    return request<BucketReading[]>(url);
  },
  uploadSpeciesImage(file: File) {
    const form = new FormData();
    form.append('file', file);
    return requestForm<{ url: string }>(`/uploads/species`, form);
  },
  // admin
  listUsers() {
    return request<{ id: number; username: string; email?: string; createdAt?: string }[]>(`/admin/users`);
  },
  deleteUser(userId: number) {
    return request<void>(`/admin/users/${userId}`, { method: 'DELETE' });
  },
  listAllDevices() {
    return request<{ id: number; name: string; model?: string; serialNo?: string; isActive?: boolean; zoneId?: number; zoneName?: string }[]>(`/admin/devices`);
  },
  listAllSensors() {
    return request<{ id: number; metric: string; unit: string; isActive?: boolean; deviceId?: number; deviceName?: string; zoneId?: number; zoneName?: string }[]>(`/admin/sensors`);
  },
  // device CRUD
  createDevice(zoneId: number, payload: DeviceCreate) {
    return request(`/zones/${zoneId}/devices`, { method: 'POST', body: JSON.stringify(payload) });
  },
  updateDevice(deviceId: number, payload: DeviceUpdate) {
    return request(`/devices/${deviceId}`, { method: 'PUT', body: JSON.stringify(payload) });
  },
  deleteDevice(deviceId: number) {
    return request<void>(`/devices/${deviceId}`, { method: 'DELETE' });
  },
  // species CRUD under device
  getDeviceSpecies(deviceId: number) {
    return request<Species[]>(`/devices/${deviceId}/species`);
  },
  getDeviceSpeciesHints(deviceId: number) {
    return request<SpeciesHint[]>(`/devices/${deviceId}/species/hints`);
  },
  createDeviceSpecies(deviceId: number, payload: Omit<Species, 'id'>) {
    return request<Species>(`/devices/${deviceId}/species`, { method: 'POST', body: JSON.stringify(payload) });
  },
  updateDeviceSpecies(deviceId: number, speciesId: number, payload: Omit<Species, 'id'>) {
    return request<Species>(`/devices/${deviceId}/species/${speciesId}`, { method: 'PUT', body: JSON.stringify(payload) });
  },
  deleteDeviceSpecies(deviceId: number, speciesId: number) {
    return request<void>(`/devices/${deviceId}/species/${speciesId}`, { method: 'DELETE' });
  },
};
