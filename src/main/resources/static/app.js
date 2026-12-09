let currentUser = null;
let csrfToken = null;
let notificationTimer;

const $ = id => document.getElementById(id);

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}

function notify(message, error = false) {
    const box = $("notification");

    box.textContent = message;
    box.className = error ? "error" : "";
    box.hidden = false;

    clearTimeout(notificationTimer);

    notificationTimer = setTimeout(() => {
        box.hidden = true;
    }, 4000);
}

async function refreshCsrf() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Unable to initialize security token");
    }

    csrfToken = await response.json();
}

async function api(url, method = "GET", data = null) {

    const headers = {};

    if (method !== "GET") {
        if (!csrfToken) await refreshCsrf();

        headers[csrfToken.headerName] = csrfToken.token;
    }

    let body;

    if (data instanceof URLSearchParams) {
        body = data;
    } else if (data !== null) {
        headers["Content-Type"] = "application/json";
        body = JSON.stringify(data);
    }

    const response = await fetch(url, {
        method,
        headers,
        body,
        credentials: "same-origin"
    });

    const text = await response.text();

    let result;

    try {
        result = JSON.parse(text);
    } catch {
        result = text;
    }

    if (!response.ok) {

        const messages = {
            400: "Invalid input. Check the entered values.",
            401: "Invalid credentials or session expired.",
            403: "Access denied.",
            404: "Resource not found.",
            409: "Operation conflicts with existing data or workflow."
        };

        throw new Error(
            result?.message ||
            messages[response.status] ||
            `Request failed: ${response.status}`
        );
    }

    return result;
}

function toggleAuth(register) {
    $("loginForm").hidden = register;
    $("registerForm").hidden = !register;
}

$("loginForm").addEventListener("submit", async event => {

    event.preventDefault();

    try {
        await refreshCsrf();

        const data = new URLSearchParams({
            username: $("loginEmail").value.trim().toLowerCase(),
            password: $("loginPassword").value
        });

        await api("/api/auth/login", "POST", data);

        await refreshCsrf();

        currentUser = await api("/api/auth/me");

        $("loginForm").reset();

        await openWorkspace();

        notify("Signed in successfully");

    } catch (error) {
        notify(error.message, true);
    }
});

$("registerForm").addEventListener("submit", async event => {

    event.preventDefault();

    try {
        await api("/api/auth/register", "POST", {
            name: $("registerName").value,
            email: $("registerEmail").value,
            password: $("registerPassword").value
        });

        $("registerForm").reset();

        toggleAuth(false);

        notify("Account created. Please sign in.");

    } catch (error) {
        notify(error.message, true);
    }
});

async function logout() {

    try {
        await api("/api/auth/logout", "POST");

        currentUser = null;
        csrfToken = null;

        $("workspace").hidden = true;
        $("logoutButton").hidden = true;
        $("authSection").hidden = false;
        $("userInfo").textContent = "";

        toggleAuth(false);

        await refreshCsrf();

        notify("Signed out");

    } catch (error) {
        notify(error.message, true);
    }
}

async function openWorkspace() {

    $("authSection").hidden = true;
    $("workspace").hidden = false;
    $("logoutButton").hidden = false;

    $("userInfo").textContent =
        `${currentUser.name} | ${currentUser.role}`;

    await showPage("dashboard");
}

async function showPage(page) {

    ["dashboard", "requests", "create"].forEach(name => {
        $(name + "Page").hidden = name !== page;
    });

    try {
        if (page === "dashboard") await loadDashboard();
        if (page === "requests") await loadRequests();
    } catch (error) {
        notify(error.message, true);
    }
}

function formatDate(value) {
    return new Date(value).toLocaleString();
}

function requestTable(requests) {

    if (!requests.length) {
        return "<p>No service requests found.</p>";
    }

    return `
        <table>
            <thead>
                <tr>
                    <th>ID</th>
                    <th>TITLE</th>
                    <th>CATEGORY</th>
                    <th>PRIORITY</th>
                    <th>STATUS</th>
                    <th>ACTION</th>
                </tr>
            </thead>

            <tbody>
                ${requests.map(r => `
                    <tr>
                        <td>AL-${Number(r.id)}</td>
                        <td>${escapeHtml(r.title)}</td>
                        <td>${escapeHtml(r.category)}</td>
                        <td>
                            <span class="tag ${escapeHtml(r.priority)}">
                                ${escapeHtml(r.priority)}
                            </span>
                        </td>
                        <td>
                            <span class="tag ${escapeHtml(r.status)}">
                                ${escapeHtml(r.status)}
                            </span>
                        </td>
                        <td>
                            <button onclick="viewRequest(${Number(r.id)})">
                                View
                            </button>
                        </td>
                    </tr>
                `).join("")}
            </tbody>
        </table>
    `;
}

async function loadDashboard() {

    const stats = await api("/api/dashboard");

    const labels = [
        ["total", "Total Requests"],
        ["OPEN", "Open"],
        ["IN_PROGRESS", "In Progress"],
        ["RESOLVED", "Resolved"],
        ["CLOSED", "Closed"],
        ["critical", "Critical"]
    ];

    $("stats").innerHTML = labels.map(([key, label]) => `
        <div class="stat">
            <span>${label}</span>
            <strong>${Number(stats[key] || 0)}</strong>
        </div>
    `).join("");

    $("workflowChart").innerHTML =
        ["OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED"]
        .map(status => {

            const count = Number(stats[status] || 0);

            const percent = stats.total
                ? count / stats.total * 100
                : 0;

            return `
                <div class="chart-row">
                    <div class="chart-label">
                        <span>${status.replaceAll("_", " ")}</span>
                        <span>${count}</span>
                    </div>
                    <div class="chart-track">
                        <div class="chart-fill"
                             style="width:${percent}%"></div>
                    </div>
                </div>
            `;
        }).join("");

    const requests = await api("/api/requests");

    $("recentRequests").innerHTML =
        requestTable(requests.slice(0, 5));
}

async function loadRequests() {

    try {
        const params = new URLSearchParams({
            search: $("search").value,
            status: $("statusFilter").value,
            priority: $("priorityFilter").value
        });

        const requests = await api(
            "/api/requests?" + params.toString()
        );

        $("requestList").innerHTML = requestTable(requests);

    } catch (error) {
        notify(error.message, true);
    }
}

$("createForm").addEventListener("submit", async event => {

    event.preventDefault();

    try {
        const request = await api("/api/requests", "POST", {
            title: $("requestTitle").value,
            description: $("requestDescription").value,
            category: $("requestCategory").value,
            priority: $("requestPriority").value
        });

        $("createForm").reset();

        notify(`Request AL-${request.id} created`);

        await showPage("requests");

    } catch (error) {
        notify(error.message, true);
    }
});

async function viewRequest(id) {

    try {
        const request = await api(`/api/requests/${id}`);

        const history = await api(
            `/api/requests/${id}/audit`
        );

        const admin = currentUser.role === "ADMIN";
        const assigned = currentUser.id === request.assignedTo;
        const creator = currentUser.id === request.createdBy;

        let controls = "";

        if (admin && ["OPEN", "IN_PROGRESS"].includes(request.status)) {

            const users = await api("/api/users");

            controls += `
                <label>Assign request</label>

                <select id="assignee">
                    ${users.map(user => `
                        <option value="${Number(user.id)}"
                            ${user.id === request.assignedTo ? "selected" : ""}>
                            ${escapeHtml(user.name)}
                            (${escapeHtml(user.role)})
                        </option>
                    `).join("")}
                </select>

                <button onclick="assignRequest(${Number(id)})">
                    Assign
                </button>
            `;
        }

        let nextStatus = null;

        if (request.status === "OPEN" &&
            request.assignedTo !== null &&
            (admin || assigned)) {

            nextStatus = "IN_PROGRESS";

        } else if (request.status === "IN_PROGRESS" &&
                   (admin || assigned)) {

            nextStatus = "RESOLVED";

        } else if (request.status === "RESOLVED" &&
                   (admin || creator)) {

            nextStatus = "CLOSED";
        }

        if (nextStatus) {
            controls += `
                <p>
                    <button onclick="changeStatus(
                        ${Number(id)}, '${nextStatus}')">
                        Move to ${nextStatus.replaceAll("_", " ")}
                    </button>
                </p>
            `;
        }

        $("requestDetails").innerHTML = `
            <div class="eyebrow">REQUEST AL-${Number(id)}</div>

            <h1>${escapeHtml(request.title)}</h1>

            <p>${escapeHtml(request.description)}</p>

            <p>Category: ${escapeHtml(request.category)}</p>
            <p>Priority: ${escapeHtml(request.priority)}</p>
            <p>Status: ${escapeHtml(request.status)}</p>
            <p>Created by: User #${Number(request.createdBy)}</p>

            <p>
                Assigned to:
                ${request.assignedTo === null
                    ? "Unassigned"
                    : "User #" + Number(request.assignedTo)}
            </p>

            <p>Created: ${escapeHtml(formatDate(request.createdAt))}</p>

            ${controls}

            <h2>Audit History</h2>

            ${history.map(log => `
                <div class="audit-item">
                    <strong>${escapeHtml(log.action)}</strong>
                    <p>${escapeHtml(log.details)}</p>
                    <small>
                        User #${Number(log.performedBy)} |
                        ${escapeHtml(formatDate(log.timestamp))}
                    </small>
                </div>
            `).join("")}
        `;

        if (!$("requestDialog").open) {
            $("requestDialog").showModal();
        }

    } catch (error) {
        notify(error.message, true);
    }
}

async function assignRequest(id) {

    try {
        const userId = Number($("assignee").value);

        await api(
            `/api/requests/${id}/assign/${userId}`,
            "PUT"
        );

        notify("Request assigned");

        await viewRequest(id);

        await refreshVisiblePage();

    } catch (error) {
        notify(error.message, true);
    }
}

async function changeStatus(id, status) {

    try {
        await api(`/api/requests/${id}/status`, "PUT", {
            status
        });

        notify("Status updated");

        await viewRequest(id);

        await refreshVisiblePage();

    } catch (error) {
        notify(error.message, true);
    }
}

async function refreshVisiblePage() {

    if (!$("dashboardPage").hidden) {
        await loadDashboard();
    }

    if (!$("requestsPage").hidden) {
        await loadRequests();
    }
}

async function initialize() {

    try {
        await refreshCsrf();

        currentUser = await api("/api/auth/me");

        await openWorkspace();

    } catch {
        $("authSection").hidden = false;
    }
}

initialize();