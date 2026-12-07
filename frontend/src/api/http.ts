import { ApiError, type ErrorResponse } from "@/types/api";

const env: Record<string, string | undefined> = import.meta.env;
const BASE_URL = env.VITE_API_URL ?? "http://localhost:8080";
const TOKEN_KEY = "bluemoon_token";
const LOGIN_PATH = "/api/auth/login";

export const getToken = () => localStorage.getItem(TOKEN_KEY);
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

let unauthorizedHandler: () => void = () => {};

export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

function toApiError(status: number, text: string): ApiError {
  let body: Partial<ErrorResponse>;
  try {
    body = JSON.parse(text) as Partial<ErrorResponse>;
  } catch {
    body = {};
  }
  const message = body.message ?? `Máy chủ trả về lỗi ${status}`;
  const fieldErrors = body.fieldErrors ?? null;
  if (!fieldErrors) return new ApiError(status, message);

  const details = Object.entries(fieldErrors).map(([field, error]) => `${field}: ${error}`);
  return new ApiError(status, `${message}: ${details.join("; ")}`, fieldErrors);
}

export type Query = Record<string, string | number | null | undefined>;

async function request<T>(method: string, path: string, body?: unknown, query: Query = {}): Promise<T> {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value != null && value !== "") params.set(key, String(value));
  }
  const url = `${BASE_URL}${path}${params.size > 0 ? `?${params}` : ""}`;

  const isLogin = path === LOGIN_PATH;
  const token = isLogin ? null : getToken();
  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers["Content-Type"] = "application/json";

  let res: Response;
  let text: string;
  try {
    res = await fetch(url, { method, headers, body: JSON.stringify(body) });
    text = await res.text();
  } catch {
    throw new ApiError(0, "Không kết nối được máy chủ. Vui lòng kiểm tra mạng hoặc thử lại sau.");
  }

  if (!res.ok) {
    if (res.status === 401 && !isLogin) {
      clearToken();
      unauthorizedHandler();
    }
    throw toApiError(res.status, text);
  }

  if (!text) return undefined as T;
  try {
    return JSON.parse(text) as T;
  } catch {
    throw new ApiError(res.status, "Phản hồi của máy chủ không hợp lệ. Kiểm tra lại VITE_API_URL.");
  }
}

export const http = {
  get: <T>(path: string, query?: Query) => request<T>("GET", path, undefined, query),
  post: <T>(path: string, body?: unknown) => request<T>("POST", path, body),
  put: <T>(path: string, body?: unknown) => request<T>("PUT", path, body),
  patch: <T>(path: string, body?: unknown) => request<T>("PATCH", path, body),
};
