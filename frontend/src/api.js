const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api/v1";

export async function apiRequest(path, options = {}) {
  const token = localStorage.getItem("token");
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {})
  };

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers
  });

  if (response.status === 204) {
    return null;
  }

  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const message = data?.message || data?.error || "Request failed";
    const details = data?.validationErrors ? Object.values(data.validationErrors).join(", ") : "";
    throw new Error(details ? `${message}: ${details}` : message);
  }

  return data;
}

export function socketUrl() {
  const token = localStorage.getItem("token");
  return `ws://localhost:8080/ws/game?token=${encodeURIComponent(token || "")}`;
}

