export function getSession() {
    const token = localStorage.getItem("prep_token");
    const rawUser = localStorage.getItem("prep_user");
    if (!token || !rawUser) return null;
    try {
        return { token, user: JSON.parse(rawUser) };
    } catch {
        return null;
    }
}

export function saveSession(authResponse) {
    localStorage.setItem("prep_token", authResponse.token);
    localStorage.setItem("prep_user", JSON.stringify({
        name: authResponse.name,
        email: authResponse.email,
        role: authResponse.role
    }));
}

export function logout() {
    localStorage.removeItem("prep_token");
    localStorage.removeItem("prep_user");
    window.location.href = "/index.html";
}

export function requireAuth(requiredRole = null) {
    const session = getSession();
    if (!session) {
        window.location.href = "/index.html";
        return null;
    }
    if (requiredRole && session.user.role !== requiredRole) {
        window.location.href = session.user.role === "ADMIN" ? "/admin/questions.html" : "/dashboard.html";
        return null;
    }
    return session;
}

export function renderNav(containerId, activeKey, user) {
    const el = document.getElementById(containerId);
    if (!el || !user) return;

    el.textContent = "";
    const inner = document.createElement("div");
    inner.className = "navbar-inner";

    const brand = document.createElement("a");
    brand.className = "brand";
    brand.href = user.role === "ADMIN" ? "/admin/questions.html" : "/dashboard.html";
    brand.textContent = "PlacementPrep ";
    const badge = document.createElement("span");
    badge.className = "brand-badge";
    badge.textContent = user.role === "ADMIN" ? "ADMIN" : "BETA";
    brand.appendChild(badge);

    const links = document.createElement("div");
    links.className = "nav-links";

    const navItems = user.role === "ADMIN"
        ? [
            { key: "admin-questions", label: "Question Bank", href: "/admin/questions.html" },
            { key: "admin-tests", label: "Test Builder", href: "/admin/tests.html" },
            { key: "admin-stats", label: "Test Stats", href: "/admin/stats.html" },
            { key: "leaderboard", label: "Leaderboard", href: "/leaderboard.html" }
        ]
        : [
            { key: "dashboard", label: "Dashboard", href: "/dashboard.html" },
            { key: "tests", label: "Browse Tests", href: "/tests.html" },
            { key: "leaderboard", label: "Leaderboard", href: "/leaderboard.html" }
        ];

    for (const item of navItems) {
        const a = document.createElement("a");
        a.href = item.href;
        a.className = "nav-link" + (item.key === activeKey ? " active" : "");
        a.textContent = item.label;
        links.appendChild(a);
    }

    const userBox = document.createElement("div");
    userBox.className = "nav-user";
    const nameSpan = document.createElement("span");
    nameSpan.textContent = user.name;
    const logoutBtn = document.createElement("button");
    logoutBtn.type = "button";
    logoutBtn.className = "btn btn-secondary btn-sm";
    logoutBtn.textContent = "Logout";
    logoutBtn.addEventListener("click", logout);

    userBox.appendChild(nameSpan);
    userBox.appendChild(logoutBtn);

    inner.appendChild(brand);
    inner.appendChild(links);
    inner.appendChild(userBox);
    el.appendChild(inner);
}
