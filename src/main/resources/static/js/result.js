import { apiFetch, formatDuration, showAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth();
const attemptId = new URLSearchParams(window.location.search).get("attemptId");

if (session) {
    renderNav("navbar", "", session.user);
    loadResult();
}

async function loadResult() {
    const alertBox = document.getElementById("result-alert");
    if (!attemptId) {
        showAlert(alertBox, "Missing attemptId in URL.", "error");
        return;
    }

    try {
        const res = await apiFetch(`/attempts/${attemptId}/result`);
        document.getElementById("result-title").textContent = res.testTitle;
        document.getElementById("result-subtitle").textContent =
            `Marking: +${res.marksPerQ} correct, -${res.negativeMarks} wrong`;
        document.getElementById("view-lb-link").href = `/leaderboard.html?testId=${res.testId}`;

        document.getElementById("res-score").textContent = `${res.score} / ${res.maxScore}`;
        document.getElementById("res-accuracy").textContent = `${res.accuracy}%`;
        document.getElementById("res-breakdown").textContent = `${res.correct} / ${res.wrong} / ${res.skipped}`;
        document.getElementById("res-time").textContent = formatDuration(res.timeTakenSec);

        renderQuestions(res.questions || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderQuestions(questions) {
    const list = document.getElementById("review-list");
    list.textContent = "";

    for (const q of questions) {
        const card = document.createElement("article");
        card.className = "card review-card";

        const header = document.createElement("div");
        header.style.display = "flex";
        header.style.justifyContent = "space-between";
        header.style.gap = "0.5rem";
        header.style.flexWrap = "wrap";
        header.style.marginBottom = "0.5rem";

        const leftMeta = document.createElement("div");
        leftMeta.style.display = "flex";
        leftMeta.style.gap = "0.4rem";

        const numBadge = document.createElement("span");
        numBadge.className = "badge badge-primary";
        numBadge.textContent = `Q${q.position}`;

        const topicBadge = document.createElement("span");
        topicBadge.className = "badge";
        topicBadge.textContent = `${q.topicName} · ${q.difficulty}`;

        leftMeta.appendChild(numBadge);
        leftMeta.appendChild(topicBadge);

        const statusBadge = document.createElement("span");
        if (q.skipped) {
            statusBadge.className = "badge badge-warning";
            statusBadge.textContent = "Skipped";
        } else if (q.correct) {
            statusBadge.className = "badge badge-success";
            statusBadge.textContent = "Correct";
        } else {
            statusBadge.className = "badge badge-danger";
            statusBadge.textContent = "Incorrect";
        }

        header.appendChild(leftMeta);
        header.appendChild(statusBadge);

        const qText = document.createElement("div");
        qText.style.fontWeight = "600";
        qText.style.marginBottom = "0.5rem";
        qText.textContent = q.text;

        card.appendChild(header);
        card.appendChild(qText);

        for (const opt of q.options || []) {
            const row = document.createElement("div");
            row.className = "review-option";
            const isSelected = q.selectedOptionId === opt.id;
            if (opt.correct) {
                row.classList.add("opt-correct");
            } else if (isSelected && !opt.correct) {
                row.classList.add("opt-wrong");
            }

            const optLabel = document.createElement("span");
            optLabel.textContent = opt.text;

            const tag = document.createElement("span");
            tag.style.fontSize = "0.82rem";
            tag.style.fontWeight = "600";
            if (opt.correct && isSelected) {
                tag.textContent = "Your Answer (Correct)";
            } else if (opt.correct) {
                tag.textContent = "Correct Answer";
            } else if (isSelected) {
                tag.textContent = "Your Answer";
            }

            row.appendChild(optLabel);
            row.appendChild(tag);
            card.appendChild(row);
        }

        if (q.explanation) {
            const exp = document.createElement("div");
            exp.className = "explanation-box";
            const strong = document.createElement("strong");
            strong.textContent = "Explanation: ";
            const body = document.createElement("span");
            body.textContent = q.explanation;
            exp.appendChild(strong);
            exp.appendChild(body);
            card.appendChild(exp);
        }

        list.appendChild(card);
    }
}
