import { apiFetch, formatDuration, showAlert, hideAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth();
const initialTestId = new URLSearchParams(window.location.search).get("testId");

if (session) {
    renderNav("navbar", "leaderboard", session.user);
    initLeaderboard();
}

async function initLeaderboard() {
    const scopeSelect = document.getElementById("lb-scope");
    try {
        const testsPage = await apiFetch("/tests?page=0&size=50");
        for (const t of testsPage.content || []) {
            const opt = document.createElement("option");
            opt.value = String(t.id);
            opt.textContent = `Test: ${t.title}`;
            scopeSelect.appendChild(opt);
        }
        if (initialTestId) {
            scopeSelect.value = initialTestId;
        }
    } catch {
        // Keep overall view even if test list fetch fails
    }

    scopeSelect.addEventListener("change", loadLeaderboard);
    await loadLeaderboard();
}

async function loadLeaderboard() {
    const alertBox = document.getElementById("lb-alert");
    hideAlert(alertBox);
    const scope = document.getElementById("lb-scope").value;
    const path = scope === "overall" ? "/leaderboard/overall" : `/leaderboard/tests/${scope}`;

    try {
        const rows = await apiFetch(path);
        renderRows(rows || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderRows(rows) {
    const tbody = document.getElementById("lb-tbody");
    tbody.textContent = "";

    if (rows.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 5;
        td.className = "subtitle";
        td.textContent = "No submitted attempts yet.";
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    for (const r of rows) {
        const tr = document.createElement("tr");
        if (r.currentUser) tr.classList.add("highlight-row");

        const tdRank = document.createElement("td");
        tdRank.textContent = `#${r.rank}`;

        const tdName = document.createElement("td");
        tdName.textContent = r.currentUser ? `${r.studentName} (You)` : r.studentName;

        const tdScore = document.createElement("td");
        tdScore.textContent = String(r.score);

        const tdTime = document.createElement("td");
        tdTime.textContent = formatDuration(r.timeTakenSec);

        const tdTests = document.createElement("td");
        tdTests.textContent = String(r.testsTaken);

        tr.appendChild(tdRank);
        tr.appendChild(tdName);
        tr.appendChild(tdScore);
        tr.appendChild(tdTime);
        tr.appendChild(tdTests);
        tbody.appendChild(tr);
    }
}
