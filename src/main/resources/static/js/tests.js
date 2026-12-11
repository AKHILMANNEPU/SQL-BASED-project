import { apiFetch, showAlert, hideAlert } from "/js/api.js";
import { requireAuth, renderNav } from "/js/auth.js";

const session = requireAuth();
let currentPage = 0;
let totalPages = 1;

if (session) {
    renderNav("navbar", "tests", session.user);
    document.getElementById("apply-filters-btn").addEventListener("click", () => {
        currentPage = 0;
        loadTests();
    });
    document.getElementById("prev-page-btn").addEventListener("click", () => {
        if (currentPage > 0) {
            currentPage--;
            loadTests();
        }
    });
    document.getElementById("next-page-btn").addEventListener("click", () => {
        if (currentPage + 1 < totalPages) {
            currentPage++;
            loadTests();
        }
    });
    loadTests();
}

async function loadTests() {
    const alertBox = document.getElementById("tests-alert");
    hideAlert(alertBox);

    const category = document.getElementById("filter-category").value;
    const difficulty = document.getElementById("filter-difficulty").value;
    const params = new URLSearchParams({ page: String(currentPage), size: "9" });
    if (category) params.set("category", category);
    if (difficulty) params.set("difficulty", difficulty);

    try {
        const pageData = await apiFetch(`/tests?${params.toString()}`);
        totalPages = Math.max(1, pageData.totalPages || 1);
        document.getElementById("page-indicator").textContent = `Page ${currentPage + 1} of ${totalPages}`;
        document.getElementById("prev-page-btn").disabled = currentPage <= 0;
        document.getElementById("next-page-btn").disabled = currentPage + 1 >= totalPages;
        renderTests(pageData.content || []);
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
}

function renderTests(tests) {
    const grid = document.getElementById("tests-grid");
    grid.textContent = "";

    if (tests.length === 0) {
        const empty = document.createElement("div");
        empty.className = "card";
        empty.textContent = "No published tests match your selected filters.";
        grid.appendChild(empty);
        return;
    }

    for (const test of tests) {
        const card = document.createElement("article");
        card.className = "card";
        card.style.display = "flex";
        card.style.flexDirection = "column";
        card.style.justifyContent = "space-between";
        card.style.gap = "0.75rem";

        const top = document.createElement("div");

        const badges = document.createElement("div");
        badges.style.display = "flex";
        badges.style.gap = "0.35rem";
        badges.style.flexWrap = "wrap";
        badges.style.marginBottom = "0.5rem";

        for (const cat of test.categories || []) {
            const b = document.createElement("span");
            b.className = "badge badge-primary";
            b.textContent = cat;
            badges.appendChild(b);
        }
        for (const diff of test.difficulties || []) {
            const b = document.createElement("span");
            b.className = "badge";
            b.textContent = diff;
            badges.appendChild(b);
        }

        const title = document.createElement("h2");
        title.style.margin = "0 0 0.35rem";
        title.style.fontSize = "1.15rem";
        title.textContent = test.title;

        const desc = document.createElement("p");
        desc.className = "subtitle";
        desc.textContent = test.description || "Timed placement practice test.";

        const meta = document.createElement("p");
        meta.className = "subtitle";
        meta.style.marginTop = "0.6rem";
        meta.style.fontSize = "0.86rem";
        const negText = Number(test.negativeMarks) > 0 ? ` · -${test.negativeMarks} wrong` : "";
        meta.textContent = `${test.questionCount} Questions · ${test.durationMin} min · +${test.marksPerQ}/q${negText}`;

        top.appendChild(badges);
        top.appendChild(title);
        top.appendChild(desc);
        top.appendChild(meta);

        const actions = document.createElement("div");
        actions.style.display = "flex";
        actions.style.gap = "0.5rem";

        const startBtn = document.createElement("button");
        startBtn.type = "button";
        startBtn.className = "btn btn-primary";
        startBtn.style.flex = "1";
        startBtn.textContent = "Start Test";
        startBtn.addEventListener("click", () => {
            window.location.href = `/test-take.html?testId=${test.id}`;
        });

        const lbLink = document.createElement("a");
        lbLink.href = `/leaderboard.html?testId=${test.id}`;
        lbLink.className = "btn btn-secondary";
        lbLink.textContent = "Rankings";

        actions.appendChild(startBtn);
        actions.appendChild(lbLink);

        card.appendChild(top);
        card.appendChild(actions);
        grid.appendChild(card);
    }
}
