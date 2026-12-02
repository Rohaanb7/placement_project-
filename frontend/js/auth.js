function getAuth() {
    const raw = localStorage.getItem("ms_auth");
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch {
        return null;
    }
}

function saveAuth(authData) {
    localStorage.setItem("ms_auth", JSON.stringify(authData));
}

function logout() {
    localStorage.removeItem("ms_auth");
    window.location.href = "index.html";
}

function requireRole(expectedRole) {
    const auth = getAuth();
    if (!auth || !auth.token) {
        window.location.href = "index.html";
        return null;
    }
    if (auth.role !== expectedRole) {
        window.location.href = auth.role === "ORGANIZER" ? "organizer.html" : "participant.html";
        return null;
    }
    return auth;
}

async function apiFetch(path, options = {}) {
    const auth = getAuth();
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };
    if (auth && auth.token) {
        headers["Authorization"] = `Bearer ${auth.token}`;
    }

    const response = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers
    });

    if (response.status === 401) {
        logout();
        throw new Error("Session expired. Please log in again.");
    }

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(data.message || `Request failed (${response.status})`);
    }
    return data;
}

function showAlert(elementId, message, type = "error") {
    const el = document.getElementById(elementId);
    if (!el) return;
    el.textContent = message;
    el.className = `alert alert-${type}`;
    el.classList.remove("hidden");
}

function hideAlert(elementId) {
    const el = document.getElementById(elementId);
    if (!el) return;
    el.classList.add("hidden");
}
