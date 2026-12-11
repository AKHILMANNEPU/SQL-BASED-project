import { apiFetch, formatDuration, showAlert, hideAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth("ADMIN");

if (session) {
    renderNav("navbar", "admin-stats", session.user);
    initStats();
}

async function initStats() {
    const select = document.getElementById("stats-test-select");
    const alertBox = document.getElementById("stats-alert");
    try {
        const tests = await apiFetch("/admin/tests");
        select.textContent = "";
        if (!tests || tests.length === 0) {
            const opt = document.createElement("option");
            opt.value = "";
            opt.textContent = "No tests created yet";
            select.appendChild(opt);
            return;
        }
        for (const t of tests) {
            const opt = document.createElement("option");
            opt.value = String(t.id);
            opt.textContent = `${t.title} (${t.status})`;
            select.appendChild(opt);
        }
        select.addEventListener("change", () => loadTestStats(select.value));
        await loadTestStats(select.value);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

async function loadTestStats(testId) {
    if (!testId) return;
    const alertBox = document.getElementById("stats-alert");
    hideAlert(alertBox);

    try {
        const stats = await apiFetch(`/admin/tests/${testId}/stats`);
        document.getElementById("st-attempts").textContent = String(stats.totalAttempts);
        document.getElementById("st-avg").textContent = String(stats.averageScore);
        document.getElementById("st-max").textContent = String(stats.highestScore);
        document.getElementById("st-time").textContent = formatDuration(stats.averageTimeSec);

        const tbody = document.getElementById("hardest-tbody");
        tbody.textContent = "";
        const rows = stats.hardestQuestions || [];
        if (rows.length === 0) {
            const tr = document.createElement("tr");
            const td = document.createElement("td");
            td.colSpan = 6;
            td.className = "subtitle";
            td.textContent = "No submitted attempt data for this test yet.";
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }

        for (const q of rows) {
            const tr = document.createElement("tr");

            const tdId = document.createElement("td");
            tdId.textContent = String(q.questionId);

            const tdTopic = document.createElement("td");
            tdTopic.textContent = q.topicName;

            const tdText = document.createElement("td");
            tdText.textContent = q.questionText.length > 90 ? q.questionText.slice(0, 90) + "..." : q.questionText;

            const tdAns = document.createElement("td");
            tdAns.textContent = String(q.totalAnswered);

            const tdCorr = document.createElement("td");
            tdCorr.textContent = String(q.correctCount);

            const tdAcc = document.createElement("td");
            tdAcc.textContent = `${q.accuracy}%`;

            tr.appendChild(tdId);
            tr.appendChild(tdTopic);
            tr.appendChild(tdText);
            tr.appendChild(tdAns);
            tr.appendChild(tdCorr);
            tr.appendChild(tdAcc);
            tbody.appendChild(tr);
        }
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}
