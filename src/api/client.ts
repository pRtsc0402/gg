export const API_BASE = 'http://localhost:8080';

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...init,
  });
  if (!res.ok) throw new Error(`HTTP ${res.status}: ${await res.text()}`);
  return res.json() as Promise<T>;
}

export type LatestMetric = { metric: string; value: number; ts: string };
export type ZoneSensor = { id: number; metric: string; unit: string };
export type BucketReading = { bucketStart: string; avgValue: number };
export type ZoneDevice = { id: number; name: string; status: 'online' | 'offline'; updatedAt: string };
export type Zone = { id: number; name: string; description?: string };
export type ZoneAvg = { zoneId: number; zoneName: string; avgTemp: number | null; avgHum: number | null };

export const api = {
  getLatestMetrics(zoneId: number) {
    return request<LatestMetric[]>(`/zones/${zoneId}/metrics/latest`);
  },
  getZoneSensors(zoneId: number, metric?: string) {
    const q = metric ? `?metric=${encodeURIComponent(metric)}` : '';
    return request<ZoneSensor[]>(`/zones/${zoneId}/sensors${q}`);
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
  getSensorBucketReadings(sensorId: number, fromISO: string, toISO: string, bucket = '5m') {
    const bucketSeconds = bucket;
    const url = `/sensors/${sensorId}/readings?from=${encodeURIComponent(fromISO)}&to=${encodeURIComponent(toISO)}&bucket=${encodeURIComponent(bucketSeconds)}`;
    return request<BucketReading[]>(url);
  },
};
