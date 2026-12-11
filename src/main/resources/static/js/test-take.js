import { apiFetch, showAlert, hideAlert } from "/js/api.js";
import { requireAuth } from "/js/auth.js";

const session = requireAuth();
const params = new URLSearchParams(window.location.search);
const testIdParam = params.get("testId");
const attemptIdParam = params.get("attemptId");

let attemptData = null;
let currentIdx = 0;
let answersMap = new Map();
let visitedSet = new Set([0]);
let reviewSet = new Set();
let timeSpentMap = new Map();
let questionEnteredAt = Date.now();
let timerInterval = null;
let submitting = false;

if (session) {
    initExam();
}

async function initExam() {
    const alertBox = document.getElementById("exam-alert");
    try {
        if (attemptIdParam) {
            attemptData = await apiFetch(`/attempts/${attemptIdParam}`);
        } else if (testIdParam) {
            try {
                attemptData = await apiFetch(`/tests/${testIdParam}/attempts`, { method: "POST" });
                const url = new URL(window.location.href);
                url.searchParams.set("attemptId", String(attemptData.attemptId));
                window.history.replaceState({}, "", url.toString());
            } catch (err) {
                const match = err.message.match(/attemptId=(\d+)/);
                if (match) {
                    attemptData = await apiFetch(`/attempts/${match[1]}`);
                    const url = new URL(window.location.href);
                    url.searchParams.set("attemptId", match[1]);
                    window.history.replaceState({}, "", url.toString());
                } else {
                    throw err;
                }
            }
        } else {
            throw new Error("Missing testId or attemptId in URL.");
        }

        for (const q of attemptData.questions) {
            if (q.selectedOptionId != null) {
                answersMap.set(q.id, q.selectedOptionId);
            }
        }

        document.getElementById("exam-title").textContent = attemptData.testTitle;
        const neg = Number(attemptData.negativeMarks) > 0 ? ` | Negative: -${attemptData.negativeMarks}` : "";
        document.getElementById("exam-marking").textContent =
            `+${attemptData.marksPerQ} per correct${neg} | ${attemptData.questions.length} questions`;

        bindEvents();
        startTimer();
        renderQuestion();
        renderPalette();
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function bindEvents() {
    document.getElementById("prev-q-btn").addEventListener("click", () => goToQuestion(currentIdx - 1));
    document.getElementById("next-q-btn").addEventListener("click", () => goToQuestion(currentIdx + 1));
    document.getElementById("mark-review-btn").addEventListener("click", toggleReview);
    document.getElementById("clear-answer-btn").addEventListener("click", clearResponse);
    document.getElementById("open-submit-btn").addEventListener("click", openSubmitModal);
    document.getElementById("cancel-submit-btn").addEventListener("click", () => {
        document.getElementById("submit-modal").classList.add("hidden");
    });
    document.getElementById("confirm-submit-btn").addEventListener("click", () => submitExam(false));
}

function startTimer() {
    const endsAtMs = new Date(attemptData.endsAt).getTime();
    const timerEl = document.getElementById("timer-display");

    const tick = () => {
        const remainingSec = Math.max(0, Math.floor((endsAtMs - Date.now()) / 1000));
        const mins = Math.floor(remainingSec / 60);
        const secs = remainingSec % 60;
        timerEl.textContent = `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
        timerEl.classList.toggle("timer-low", remainingSec <= 60);

        if (remainingSec <= 0 && !submitting) {
            clearInterval(timerInterval);
            submitExam(true);
        }
    };

    tick();
    timerInterval = setInterval(tick, 1000);
}

function recordTimeForCurrent() {
    if (!attemptData || !attemptData.questions[currentIdx]) return;
    const qId = attemptData.questions[currentIdx].id;
    const deltaSec = Math.max(0, Math.round((Date.now() - questionEnteredAt) / 1000));
    timeSpentMap.set(qId, (timeSpentMap.get(qId) || 0) + deltaSec);
    questionEnteredAt = Date.now();
}

function goToQuestion(idx) {
    if (!attemptData || idx < 0 || idx >= attemptData.questions.length) return;
    recordTimeForCurrent();
    currentIdx = idx;
    visitedSet.add(idx);
    renderQuestion();
    renderPalette();
}

function renderQuestion() {
    const q = attemptData.questions[currentIdx];
    const total = attemptData.questions.length;

    document.getElementById("q-counter").textContent = `Question ${currentIdx + 1} of ${total}`;
    document.getElementById("q-topic").textContent = q.topicName;
    document.getElementById("q-difficulty").textContent = q.difficulty;
    document.getElementById("q-text").textContent = q.text;

    const markBtn = document.getElementById("mark-review-btn");
    markBtn.textContent = reviewSet.has(q.id) ? "Unmark Review" : "Mark for Review";

    document.getElementById("prev-q-btn").disabled = currentIdx === 0;
    document.getElementById("next-q-btn").disabled = currentIdx === total - 1;

    const container = document.getElementById("options-container");
    container.textContent = "";
    const selectedId = answersMap.get(q.id);

    for (const opt of q.options) {
        const label = document.createElement("label");
        label.className = "option-item" + (selectedId === opt.id ? " selected" : "");

        const radio = document.createElement("input");
        radio.type = "radio";
        radio.name = `question-${q.id}`;
        radio.value = String(opt.id);
        radio.checked = selectedId === opt.id;
        radio.addEventListener("change", () => selectOption(q.id, opt.id));

        const span = document.createElement("span");
        span.textContent = opt.text;

        label.appendChild(radio);
        label.appendChild(span);
        container.appendChild(label);
    }
}

async function selectOption(questionId, optionId) {
    const alertBox = document.getElementById("exam-alert");
    hideAlert(alertBox);
    recordTimeForCurrent();
    answersMap.set(questionId, optionId);
    renderQuestion();
    renderPalette();

    try {
        await apiFetch(`/attempts/${attemptData.attemptId}/answers`, {
            method: "PUT",
            body: JSON.stringify({
                questionId,
                optionId,
                timeSpent: timeSpentMap.get(questionId) || 0
            })
        });
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

async function clearResponse() {
    const q = attemptData.questions[currentIdx];
    const alertBox = document.getElementById("exam-alert");
    hideAlert(alertBox);
    answersMap.delete(q.id);
    renderQuestion();
    renderPalette();

    try {
        await apiFetch(`/attempts/${attemptData.attemptId}/answers`, {
            method: "PUT",
            body: JSON.stringify({
                questionId: q.id,
                optionId: null,
                timeSpent: timeSpentMap.get(q.id) || 0
            })
        });
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function toggleReview() {
    const q = attemptData.questions[currentIdx];
    if (reviewSet.has(q.id)) {
        reviewSet.delete(q.id);
    } else {
        reviewSet.add(q.id);
    }
    renderQuestion();
    renderPalette();
}

function renderPalette() {
    const grid = document.getElementById("palette-grid");
    grid.textContent = "";

    attemptData.questions.forEach((q, idx) => {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "palette-btn";
        btn.textContent = String(idx + 1);

        if (idx === currentIdx) btn.classList.add("q-current");
        if (reviewSet.has(q.id)) {
            btn.classList.add("q-review");
        } else if (answersMap.has(q.id)) {
            btn.classList.add("q-answered");
        } else if (visitedSet.has(idx)) {
            btn.style.borderColor = "#94a3b8";
        }

        btn.addEventListener("click", () => goToQuestion(idx));
        grid.appendChild(btn);
    });
}

function openSubmitModal() {
    const total = attemptData.questions.length;
    const answered = answersMap.size;
    const review = reviewSet.size;
    const unanswered = total - answered;
    document.getElementById("submit-summary").textContent =
        `Answered: ${answered} · Unanswered: ${unanswered} · Marked for review: ${review}. Once submitted, answers cannot be changed.`;
    document.getElementById("submit-modal").classList.remove("hidden");
}

async function submitExam(isAuto) {
    if (submitting) return;
    submitting = true;
    if (timerInterval) clearInterval(timerInterval);
    const alertBox = document.getElementById("exam-alert");

    try {
        await apiFetch(`/attempts/${attemptData.attemptId}/submit`, { method: "POST" });
        window.location.href = `/result.html?attemptId=${attemptData.attemptId}`;
    } catch (err) {
        submitting = false;
        document.getElementById("submit-modal").classList.add("hidden");
        showAlert(alertBox, (isAuto ? "Auto-submit error: " : "") + err.message, "error");
    }
}
