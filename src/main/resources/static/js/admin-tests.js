import { apiFetch, showAlert, hideAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth("ADMIN");
let activeTestId = null;

if (session) {
    renderNav("navbar", "admin-tests", session.user);
    bindEvents();
    loadTests();
}

function bindEvents() {
    document.getElementById("open-test-modal-btn").addEventListener("click", () => openTestModal());
    document.getElementById("close-test-modal-btn").addEventListener("click", () => {
        document.getElementById("test-modal").classList.add("hidden");
    });
    document.getElementById("test-form").addEventListener("submit", saveTest);
    document.getElementById("close-builder-btn").addEventListener("click", () => {
        document.getElementById("builder-panel").classList.add("hidden");
        activeTestId = null;
    });
    document.getElementById("random-pick-form").addEventListener("submit", addRandomQuestions);
    document.getElementById("add-selected-btn").addEventListener("click", addSelectedQuestions);
}

async function loadTests() {
    const alertBox = document.getElementById("admin-t-alert");
    hideAlert(alertBox);
    try {
        const tests = await apiFetch("/admin/tests");
        renderTestsTable(tests || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderTestsTable(tests) {
    const tbody = document.getElementById("tests-tbody");
    tbody.textContent = "";

    if (tests.length === 0) {
        const tr = document.createElement("tr");
        const td = document.createElement("td");
        td.colSpan = 7;
        td.className = "subtitle";
        td.textContent = "No tests yet. Click '+ Create Test' to build one.";
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }

    for (const t of tests) {
        const tr = document.createElement("tr");

        const tdId = document.createElement("td");
        tdId.textContent = String(t.id);

        const tdTitle = document.createElement("td");
        tdTitle.textContent = t.title;

        const tdDur = document.createElement("td");
        tdDur.textContent = `${t.durationMin} min`;

        const tdMark = document.createElement("td");
        tdMark.textContent = `+${t.marksPerQ} / -${t.negativeMarks}`;

        const tdCount = document.createElement("td");
        tdCount.textContent = String(t.questionCount);

        const tdStatus = document.createElement("td");
        const badge = document.createElement("span");
        badge.className = "badge " + (t.status === "PUBLISHED" ? "badge-success" : "badge-warning");
        badge.textContent = t.status;
        tdStatus.appendChild(badge);

        const tdActions = document.createElement("td");
        tdActions.style.display = "flex";
        tdActions.style.gap = "0.4rem";
        tdActions.style.flexWrap = "wrap";

        const editBtn = document.createElement("button");
        editBtn.type = "button";
        editBtn.className = "btn btn-secondary btn-sm";
        editBtn.textContent = "Edit";
        editBtn.addEventListener("click", () => openTestModal(t));

        const qBtn = document.createElement("button");
        qBtn.type = "button";
        qBtn.className = "btn btn-secondary btn-sm";
        qBtn.textContent = "Questions";
        qBtn.addEventListener("click", () => openBuilder(t));

        const toggleBtn = document.createElement("button");
        toggleBtn.type = "button";
        toggleBtn.className = t.status === "PUBLISHED" ? "btn btn-secondary btn-sm" : "btn btn-success btn-sm";
        toggleBtn.textContent = t.status === "PUBLISHED" ? "Unpublish" : "Publish";
        toggleBtn.addEventListener("click", () => togglePublish(t));

        tdActions.appendChild(editBtn);
        tdActions.appendChild(qBtn);
        tdActions.appendChild(toggleBtn);

        tr.appendChild(tdId);
        tr.appendChild(tdTitle);
        tr.appendChild(tdDur);
        tr.appendChild(tdMark);
        tr.appendChild(tdCount);
        tr.appendChild(tdStatus);
        tr.appendChild(tdActions);
        tbody.appendChild(tr);
    }
}

function openTestModal(existing = null) {
    hideAlert(document.getElementById("t-modal-alert"));
    document.getElementById("t-modal-title").textContent = existing ? `Edit Test #${existing.id}` : "Create Test";
    document.getElementById("t-id").value = existing ? String(existing.id) : "";
    document.getElementById("t-title").value = existing ? existing.title : "";
    document.getElementById("t-desc").value = existing ? (existing.description || "") : "";
    document.getElementById("t-duration").value = existing ? String(existing.durationMin) : "15";
    document.getElementById("t-marks").value = existing ? String(existing.marksPerQ) : "1.00";
    document.getElementById("t-neg").value = existing ? String(existing.negativeMarks) : "0.00";
    document.getElementById("test-modal").classList.remove("hidden");
}

async function saveTest(e) {
    e.preventDefault();
    const modalAlert = document.getElementById("t-modal-alert");
    hideAlert(modalAlert);

    const id = document.getElementById("t-id").value;
    const payload = {
        title: document.getElementById("t-title").value.trim(),
        description: document.getElementById("t-desc").value.trim(),
        durationMin: Number(document.getElementById("t-duration").value),
        marksPerQ: Number(document.getElementById("t-marks").value),
        negativeMarks: Number(document.getElementById("t-neg").value)
    };

    try {
        if (id) {
            await apiFetch(`/admin/tests/${id}`, { method: "PUT", body: JSON.stringify(payload) });
        } else {
            await apiFetch("/admin/tests", { method: "POST", body: JSON.stringify(payload) });
        }
        document.getElementById("test-modal").classList.add("hidden");
        await loadTests();
    } catch (err) {
        showAlert(modalAlert, err.message, "error");
    }
}

async function togglePublish(test) {
    const alertBox = document.getElementById("admin-t-alert");
    hideAlert(alertBox);
    const nextStatus = test.status === "PUBLISHED" ? "DRAFT" : "PUBLISHED";
    try {
        await apiFetch(`/admin/tests/${test.id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status: nextStatus })
        });
        await loadTests();
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

async function openBuilder(test) {
    activeTestId = test.id;
    document.getElementById("builder-title").textContent = `Manage Questions: ${test.title}`;
    document.getElementById("builder-panel").classList.remove("hidden");
    await refreshBuilderLists();
}

async function refreshBuilderLists() {
    if (!activeTestId) return;
    const [assigned, allPage] = await Promise.all([
        apiFetch(`/admin/tests/${activeTestId}/questions`),
        apiFetch("/admin/questions?page=0&size=100")
    ]);

    const assignedIds = new Set((assigned || []).map(q => q.id));

    const assignedEl = document.getElementById("assigned-list");
    assignedEl.textContent = "";
    if (!assigned || assigned.length === 0) {
        const p = document.createElement("p");
        p.className = "subtitle";
        p.textContent = "No questions assigned to this test yet.";
        assignedEl.appendChild(p);
    } else {
        for (const q of assigned) {
            const item = document.createElement("div");
            item.className = "picker-item";
            item.style.justifyContent = "space-between";

            const text = document.createElement("span");
            text.textContent = `#${q.id} [${q.topicName}] ${q.text}`;

            const remBtn = document.createElement("button");
            remBtn.type = "button";
            remBtn.className = "btn btn-danger btn-sm";
            remBtn.textContent = "Remove";
            remBtn.addEventListener("click", async () => {
                await apiFetch(`/admin/tests/${activeTestId}/questions/${q.id}`, { method: "DELETE" });
                await refreshBuilderLists();
                await loadTests();
            });

            item.appendChild(text);
            item.appendChild(remBtn);
            assignedEl.appendChild(item);
        }
    }

    const pickerEl = document.getElementById("manual-picker");
    pickerEl.textContent = "";
    const available = (allPage.content || []).filter(q => !assignedIds.has(q.id));
    if (available.length === 0) {
        const p = document.createElement("p");
        p.className = "subtitle";
        p.textContent = "All available questions are already assigned.";
        pickerEl.appendChild(p);
    } else {
        for (const q of available) {
            const label = document.createElement("label");
            label.className = "picker-item";

            const cb = document.createElement("input");
            cb.type = "checkbox";
            cb.value = String(q.id);
            cb.className = "manual-q-cb";

            const span = document.createElement("span");
            span.textContent = `#${q.id} [${q.category} · ${q.difficulty}] ${q.text}`;

            label.appendChild(cb);
            label.appendChild(span);
            pickerEl.appendChild(label);
        }
    }
}

async function addRandomQuestions(e) {
    e.preventDefault();
    if (!activeTestId) return;
    const alertBox = document.getElementById("admin-t-alert");
    hideAlert(alertBox);

    const cat = document.getElementById("rand-category").value;
    const diff = document.getElementById("rand-difficulty").value;
    const count = Number(document.getElementById("rand-count").value);

    try {
        await apiFetch(`/admin/tests/${activeTestId}/questions`, {
            method: "POST",
            body: JSON.stringify({
                category: cat || null,
                difficulty: diff || null,
                randomCount: count
            })
        });
        await refreshBuilderLists();
        await loadTests();
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

async function addSelectedQuestions() {
    if (!activeTestId) return;
    const alertBox = document.getElementById("admin-t-alert");
    hideAlert(alertBox);

    const ids = Array.from(document.querySelectorAll(".manual-q-cb:checked"))
        .map(cb => Number(cb.value));

    if (ids.length === 0) {
        showAlert(alertBox, "Select at least one question to add.", "error");
        return;
    }

    try {
        await apiFetch(`/admin/tests/${activeTestId}/questions`, {
            method: "POST",
            body: JSON.stringify({ questionIds: ids })
        });
        await refreshBuilderLists();
        await loadTests();
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}
