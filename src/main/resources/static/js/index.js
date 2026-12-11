import { apiFetch, showAlert, hideAlert } from "/js/api.js";
import { getSession, saveSession } from "/js/auth.js";

const existing = getSession();
if (existing) {
    window.location.href = existing.user.role === "ADMIN" ? "/admin/questions.html" : "/dashboard.html";
}

const tabLogin = document.getElementById("tab-login");
const tabRegister = document.getElementById("tab-register");
const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");
const alertBox = document.getElementById("auth-alert");

tabLogin.addEventListener("click", () => {
    tabLogin.classList.add("active");
    tabRegister.classList.remove("active");
    loginForm.classList.remove("hidden");
    registerForm.classList.add("hidden");
    hideAlert(alertBox);
});

tabRegister.addEventListener("click", () => {
    tabRegister.classList.add("active");
    tabLogin.classList.remove("active");
    registerForm.classList.remove("hidden");
    loginForm.classList.add("hidden");
    hideAlert(alertBox);
});

loginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideAlert(alertBox);
    const email = document.getElementById("login-email").value.trim();
    const password = document.getElementById("login-password").value;

    try {
        const res = await apiFetch("/auth/login", {
            method: "POST",
            body: JSON.stringify({ email, password })
        });
        saveSession(res);
        window.location.href = res.role === "ADMIN" ? "/admin/questions.html" : "/dashboard.html";
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
});

registerForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    hideAlert(alertBox);
    const name = document.getElementById("reg-name").value.trim();
    const email = document.getElementById("reg-email").value.trim();
    const password = document.getElementById("reg-password").value;

    if (password.length < 8) {
        showAlert(alertBox, "Password must be at least 8 characters.", "error");
        return;
    }

    try {
        const res = await apiFetch("/auth/register", {
            method: "POST",
            body: JSON.stringify({ name, email, password })
        });
        saveSession(res);
        window.location.href = "/dashboard.html";
    } catch (err) {
        showAlert(alertBox, err.message, "error");
    }
});
