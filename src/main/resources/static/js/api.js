const API_BASE = "/api";

export async function apiFetch(path, options = {}) {
    const token = localStorage.getItem("prep_token");
    const headers = new Headers(options.headers || {});
    if (token) {
        headers.set("Authorization", "Bearer " + token);
    }
    if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
    }

    const res = await fetch(API_BASE + path, {
        ...options,
        headers
    });

    if (res.status === 401) {
        localStorage.removeItem("prep_token");
        localStorage.removeItem("prep_user");
        if (!window.location.pathname.endsWith("/index.html") && window.location.pathname !== "/") {
            window.location.href = "/index.html";
        }
        const errBody = await safeJson(res);
        throw new Error(errBody?.message || "Session expired. Please sign in again.");
    }

    if (res.status === 204) {
        return null;
    }

    const data = await safeJson(res);
    if (!res.ok) {
        throw new Error(data?.message || `Request failed (${res.status})`);
    }
    return data;
}

async function safeJson(res) {
    const text = await res.text();
    if (!text) return null;
    try {
        return JSON.parse(text);
    } catch {
        return { message: text };
    }
}

export function formatDuration(seconds) {
    const s = Math.max(0, Math.floor(seconds || 0));
    const mins = Math.floor(s / 60);
    const secs = s % 60;
    return `${mins}m ${String(secs).padStart(2, "0")}s`;
}

export function showAlert(el, message, type = "error") {
    if (!el) return;
    el.textContent = message;
    el.className = `alert alert-${type}`;
    el.classList.remove("hidden");
}

export function hideAlert(el) {
    if (!el) return;
    el.classList.add("hidden");
    el.textContent = "";
}
