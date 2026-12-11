import { apiFetch, showAlert, hideAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth("ADMIN");
let topicsCache = [];

if (session) {
    renderNav("navbar", "admin-questions", session.user);
    bindEvents();
    initPage();
}

function bindEvents() {
    document.getElementById("q-apply-filter-btn").addEventListener("click", loadQuestions);
    document.getElementById("open-q-modal-btn").addEventListener("click", () => openQuestionModal());
    document.getElementById("close-q-modal-btn").addEventListener("click", () => {
        document.getElementById("question-modal").classList.add("hidden");
    });
    document.getElementById("open-topic-modal-btn").addEventListener("click", () => {
        hideAlert(document.getElementById("topic-modal-alert"));
        document.getElementById("topic-form").reset();
        document.getElementById("topic-modal").classList.remove("hidden");
    });
    document.getElementById("close-topic-modal-btn").addEventListener("click", () => {
        document.getElementById("topic-modal").classList.add("hidden");
    });
    document.getElementById("open-csv-modal-btn").addEventListener("click", () => {
        hideAlert(document.getElementById("csv-modal-alert"));
        document.getElementById("csv-form").reset();
        document.getElementById("csv-modal").classList.remove("hidden");
    });
    document.getElementById("close-csv-modal-btn").addEventListener("click", () => {
        document.getElementById("csv-modal").classList.add("hidden");
    });

    document.getElementById("question-form").addEventListener("submit", saveQuestion);
    document.getElementById("topic-form").addEventListener("submit", saveTopic);
    document.getElementById("csv-form").addEventListener("submit", importCsv);
}

async function initPage() {
    await loadTopics();
    await loadQuestions();
}

async function loadTopics() {
    topicsCache = await apiFetch("/admin/topics");
    const filterSel = document.getElementById("q-filter-topic");
    const modalSel = document.getElementById("q-topic");

    filterSel.textContent = "";
    const allOpt = document.createElement("option");
    allOpt.value = "";
    allOpt.textContent = "All Topics";
    filterSel.appendChild(allOpt);

    modalSel.textContent = "";
    for (const t of topicsCache) {
        const opt1 = document.createElement("option");
        opt1.value = String(t.id);
        opt1.textContent = `${t.name} (${t.category})`;
        filterSel.appendChild(opt1);

        const opt2 = document.createElement("option");
        opt2.value = String(t.id);
        opt2.textContent = `${t.name} (${t.category})`;
        modalSel.appendChild(opt2);
    }
}

async function loadQuestions() {
    const alertBox = document.getElementById("admin-q-alert");
    hideAlert(alertBox);

    const category = document.getElementById("q-filter-category").value;
    const topicId = document.getElementById("q-filter-topic").value;
    const difficulty = document.getElementById("q-filter-difficulty").value;
    const params = new URLSearchParams({ page: "0", size: "50" });
    if (category) params.set("category", category);
    if (topicId) params.set("topicId", topicId);
    if (difficulty) params.set("difficulty", difficulty);

    try {
        const page = await apiFetch(`/admin/questions?${params.toString()}`);
        renderQuestions(page.content || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderQuestions(questions) {
    const tbody = document.getElementById("questions-tbody");
    tbody.textContent = "";

    if (questions.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 6;
        td.className = "subtitle";
        td.textContent = "No questions found. Add a question or import a CSV.";
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    for (const q of questions) {
        const tr = document.createElement("tr");

        const tdId = document.createElement("td");
        tdId.textContent = String(q.id);

        const tdTopic = document.createElement("td");
        tdTopic.textContent = q.topicName;

        const tdCat = document.createElement("td");
        tdCat.textContent = q.category;

        const tdDiff = document.createElement("td");
        tdDiff.textContent = q.difficulty;

        const tdText = document.createElement("td");
        tdText.textContent = q.text.length > 90 ? q.text.slice(0, 90) + "..." : q.text;

        const tdActions = document.createElement("td");
        tdActions.style.display = "flex";
        tdActions.style.gap = "0.4rem";

        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "btn btn-secondary btn-sm";
        editBtn.textContent = "Edit";
        editBtn.addEventListener("click", () => openQuestionModal(q));

        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "btn btn-danger btn-sm";
        delBtn.textContent = "Delete";
        delBtn.addEventListener("click", () => deleteQuestion(q.id));

        tdActions.appendChild(editBtn);
        tdActions.appendChild(delBtn);

        tr.appendChild(tdId);
        tr.appendChild(tdTopic);
        tr.appendChild(tdCat);
        tr.appendChild(tdDiff);
        tr.appendChild(tdText);
        tr.appendChild(tdActions);
        tbody.appendChild(tr);
    }
}

function openQuestionModal(existing = null) {
    hideAlert(document.getElementById("q-modal-alert"));
    document.getElementById("q-modal-title").textContent = existing ? `Edit Question #${existing.id}` : "New Question";
    document.getElementById("q-id").value = existing ? String(existing.id) : "";

    if (existing) {
        document.getElementById("q-topic").value = String(existing.topicId);
        document.getElementById("q-difficulty").value = existing.difficulty;
        document.getElementById("q-text").value = existing.text;
        document.getElementById("q-explanation").value = existing.explanation || "";
        existing.options.forEach((opt, idx) => {
            document.getElementById(`opt-${idx}`).value = opt.text;
            if (opt.correct) {
                document.querySelector(`input[name="correct-opt"][value="${idx}"]`).checked = true;
            }
        });
    } else {
        document.getElementById("question-form").reset();
        document.querySelector('input[name="correct-opt"][value="0"]').checked = true;
    }

    document.getElementById("question-modal").classList.remove("hidden");
}

async function saveQuestion(e) {
    e.preventDefault();
    const modalAlert = document.getElementById("q-modal-alert");
    hideAlert(modalAlert);

    const id = document.getElementById("q-id").value;
    const correctIdx = Number(document.querySelector('input[name="correct-opt"]:checked').value);
    const payload = {
        topicId: Number(document.getElementById("q-topic").value),
        difficulty: document.getElementById("q-difficulty").value,
        text: document.getElementById("q-text").value.trim(),
        explanation: document.getElementById("q-explanation").value.trim(),
        options: [0, 1, 2, 3].map(idx => ({
            text: document.getElementById(`opt-${idx}`).value.trim(),
            correct: idx === correctIdx
        }))
    };

    try {
        if (id) {
            await apiFetch(`/admin/questions/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        } else {
            await apiFetch("/admin/questions", { method: "POST", body: JSON.stringify(payload) });
        }
        document.getElementById("question-modal").classList.add("hidden");
        await loadQuestions();
    } catch (err) {
        showAlert(modalAlert, err.message, "error");
    }
}

async function deleteQuestion(id) {
    if (!confirm(`Delete question #${id}?`)) return;
    const alertBox = document.getElementById("admin-q-alert");
    hideAlert(alertBox);
    try {
        await apiFetch(`/admin/questions/${id}`, { method: "DELETE" });
        await loadQuestions();
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

async function saveTopic(e) {
    e.preventDefault();
    const modalAlert = document.getElementById("topic-modal-alert");
    hideAlert(modalAlert);
    try {
        await apiFetch("/admin/topics", {
            method: "POST",
            body: JSON.stringify({
                name: document.getElementById("topic-name").value.trim(),
                category: document.getElementById("topic-category").value
            })
        });
        document.getElementById("topic-modal").classList.add("hidden");
        await loadTopics();
    } catch (err) {
        showAlert(modalAlert, err.message, "error");
    }
}

async function importCsv(e) {
    e.preventDefault();
    const modalAlert = document.getElementById("csv-modal-alert");
    hideAlert(modalAlert);
    const fileInput = document.getElementById("csv-file");
    if (!fileInput.files || fileInput.files.length === 0) {
        showAlert(modalAlert, "Please choose a CSV file.", "error");
        return;
    }

    const formData = new FormData();
    formData.append("file", fileInput.files[0]);

    try {
        const res = await apiFetch("/admin/questions/import", {
            method: "POST",
            body: formData
        });
        document.getElementById("csv-modal").classList.add("hidden");
        showAlert(document.getElementById("admin-q-alert"), res.message, "success");
        await loadTopics();
        await loadQuestions();
    } catch (err) {
        showAlert(modalAlert, err.message, "error");
    }
}
