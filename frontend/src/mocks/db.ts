import { createSeedDatabase, type MockDatabase } from "./seed";

const STORAGE_KEY = "bluemoon_mock_db_v1";
const SESSION_KEY = "bluemoon_auth_session_v1";

export function loadDb(): MockDatabase {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      const seed = createSeedDatabase();
      localStorage.setItem(STORAGE_KEY, JSON.stringify(seed));
      return seed;
    }
    return JSON.parse(raw) as MockDatabase;
  } catch {
    const seed = createSeedDatabase();
    localStorage.setItem(STORAGE_KEY, JSON.stringify(seed));
    return seed;
  }
}

export function saveDb(db: MockDatabase): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(db));
}

export function resetDb(): MockDatabase {
  const seed = createSeedDatabase();
  saveDb(seed);
  return seed;
}

export function nextId<T>(items: T[], selector: (item: T) => number): number {
  if (items.length === 0) return 1;
  return Math.max(...items.map(selector)) + 1;
}

export interface StoredSession {
  token: string;
  userId: number;
  expiresAt: string;
}

export function loadSession(): StoredSession | null {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as StoredSession;
    if (new Date(parsed.expiresAt).getTime() <= Date.now()) {
      localStorage.removeItem(SESSION_KEY);
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

export function saveSession(session: StoredSession | null): void {
  if (!session) {
    localStorage.removeItem(SESSION_KEY);
    return;
  }
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}
