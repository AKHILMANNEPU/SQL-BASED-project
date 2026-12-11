import { apiFetch, formatDuration, showAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth();
if (session) {
    renderNav("navbar", "dashboard", session.user);
    document.getElementById("welcome-title").textContent = `Welcome back, ${session.user.name}`;
    loadDashboard();
}

let trendChart = null;
let topicChart = null;

async function loadDashboard() {
    const alertBox = document.getElementById("dash-alert");
    try {
        const [analytics, attempts] = await Promise.all([
            apiFetch("/analytics/me/topics"),
            apiFetch("/attempts/my")
        ]);

        document.getElementById("stat-attempts").textContent = String(analytics.totalAttempts);
        document.getElementById("stat-accuracy").textContent = `${analytics.averageAccuracy}%`;
        document.getElementById("stat-best").textContent = String(analytics.bestScore ?? 0);

        renderWeakTopics(analytics.weakestTopics || []);
        renderAttemptsTable(attempts || []);
        renderCharts(attempts || [], analytics.topics || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderWeakTopics(weakTopics) {
    const container = document.getElementById("weak-topics-list");
    container.textContent = "";
    if (weakTopics.length === 0) {
        const p = document.createElement("p");
        p.className = "subtitle";
        p.textContent = "Complete a test to unlock topic-by-topic weakness insights.";
        container.appendChild(p);
        return;
    }

    for (const item of weakTopics) {
        const row = document.createElement("div");
        row.className = "weak-topic-item";

        const left = document.createElement("div");
        const title = document.createElement("strong");
        title.textContent = item.topic;
        const meta = document.createElement("div");
        meta.className = "subtitle";
        meta.style.fontSize = "0.82rem";
        meta.textContent = `${item.category} · ${item.correct}/${item.attempted} correct`;
        left.appendChild(title);
        left.appendChild(meta);

        const badge = document.createElement("span");
        badge.className = "badge badge-danger";
        badge.textContent = `${item.accuracy}%`;

        row.appendChild(left);
        row.appendChild(badge);
        container.appendChild(row);
    }
}

function renderAttemptsTable(attempts) {
    const tbody = document.getElementById("attempts-tbody");
    tbody.textContent = "";
    if (attempts.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 5;
        td.className = "subtitle";
        td.textContent = "No test attempts yet.";
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    for (const a of attempts) {
        const tr = document.createElement("tr");

        const tdTitle = document.createElement("td");
        tdTitle.textContent = a.testTitle;

        const tdScore = document.createElement("td");
        tdScore.textContent = a.status === "SUBMITTED" ? `${a.score} / ${a.maxScore}` : "In Progress";

        const tdAcc = document.createElement("td");
        tdAcc.textContent = a.status === "SUBMITTED" ? `${a.accuracy}%` : "-";

        const tdTime = document.createElement("td");
        tdTime.textContent = a.status === "SUBMITTED" ? formatDuration(a.timeTakenSec) : "-";

        const tdAction = document.createElement("td");
        const link = document.createElement("a");
        link.className = "btn btn-secondary btn-sm";
        if (a.status === "SUBMITTED") {
            link.href = `/result.html?attemptId=${a.attemptId}`;
            link.textContent = "Review";
        } else {
            link.href = `/test-take.html?attemptId=${a.attemptId}`;
            link.textContent = "Resume";
        }
        tdAction.appendChild(link);

        tr.appendChild(tdTitle);
        tr.appendChild(tdScore);
        tr.appendChild(tdAcc);
        tr.appendChild(tdTime);
        tr.appendChild(tdAction);
        tbody.appendChild(tr);
    }
}

function renderCharts(attempts, topics) {
    if (typeof Chart === "undefined") return;

    const submitted = attempts.filter(a => a.status === "SUBMITTED").slice().reverse();
    const trendCtx = document.getElementById("score-trend-chart");
    if (trendChart) trendChart.destroy();
    trendChart = new Chart(trendCtx, {
        type: "line",
        data: {
            labels: submitted.map((a, idx) => `${a.testTitle.slice(0, 14)} (#${idx + 1})`),
            datasets: [{
                label: "Accuracy %",
                data: submitted.map(a => a.accuracy),
                borderColor: "#2563eb",
                backgroundColor: "rgba(37, 99, 235, 0.12)",
                tension: 0.25,
                fill: true
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: { y: { beginAtZero: true, max: 100 } }
        }
    });

    const topicCtx = document.getElementById("topic-accuracy-chart");
    if (topicChart) topicChart.destroy();
    topicChart = new Chart(topicCtx, {
        type: "bar",
        data: {
            labels: topics.map(t => t.topic),
            datasets: [{
                label: "Accuracy %",
                data: topics.map(t => t.accuracy),
                backgroundColor: topics.map(t => t.accuracy < 50 ? "#dc2626" : t.accuracy < 75 ? "#d97706" : "#16a34a")
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: { y: { beginAtZero: true, max: 100 } }
        }
    });
}
