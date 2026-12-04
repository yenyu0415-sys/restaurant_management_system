
/* =====================================================
   TABLE MANAGEMENT
   Traditional Chinese (Taiwan)
   FINAL VERSION - CSRF PROTECTED
===================================================== */

/* =====================================================
   1. API
===================================================== */

const API_URL = "/dining-tables";
const SESSION_URL = "/dining-sessions";
const ORDER_URL = "/orders";

/* =====================================================
   2. DOM ELEMENTS
===================================================== */

const tableList = document.getElementById("tableList");
const sessionList = document.getElementById("sessionList");
const message = document.getElementById("message");

const totalCount = document.getElementById("totalCount");
const availableCount = document.getElementById("availableCount");
const occupiedCount = document.getElementById("occupiedCount");

const refreshButton = document.getElementById("refreshButton");

const tableSelect = document.getElementById("tableSelect");
const guestCountInput = document.getElementById("guestCount");
const guestCountDecreaseButton = document.getElementById("guestCountDecrease");
const guestCountIncreaseButton = document.getElementById("guestCountIncrease");
const startSessionButton = document.getElementById("startSessionButton");
const startSessionForm = document.getElementById("startSessionForm");
const capacityHint = document.getElementById("capacityHint");

const historyToggle = document.getElementById("historyToggle");
const historyList = document.getElementById("historyList");
const historyCount = document.getElementById("historyCount");

/* =====================================================
   3. DATA
===================================================== */

let currentTables = [];
let currentSessions = [];
let currentOrders = [];
let durationTimer = null;
let isSubmitting = false;
const MAX_GUEST_COUNT = 6;
const HISTORY_PAGE_SIZE = 6;
let historyVisibleLimit = HISTORY_PAGE_SIZE;

/* =====================================================
   4. CSRF TOKEN
   Spring Security CookieCsrfTokenRepository
   Cookie: XSRF-TOKEN
   Header: X-XSRF-TOKEN
===================================================== */

async function getCsrfToken() {

    const response = await fetch("/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store"
    });

    if (!response.ok) {
        throw new Error("無法取得 CSRF Token。");
    }

    const data = await response.json();

    if (!data.token) {
        throw new Error("CSRF Token 不存在。");
    }

    return data.token;
}

/* =====================================================
   5. COMMON API REQUEST
===================================================== */

async function apiFetch(url, options = {}) {

    const method = (options.method || "GET").toUpperCase();

    const headers = new Headers(options.headers || {});

    const modifyingMethods = [
        "POST",
        "PUT",
        "PATCH",
        "DELETE"
    ];

    if (modifyingMethods.includes(method)) {

        const csrfToken = await getCsrfToken();

        headers.set("X-XSRF-TOKEN", csrfToken);
    }

    return fetch(url, {
        ...options,
        method,
        headers,
        credentials: "same-origin"
    });
}

/* =====================================================
   6. API ERROR HANDLER
===================================================== */

async function handleApiResponse(response) {

    if (!response.ok) {

        let errorMessage = `HTTP Error: ${response.status}`;

        const responseText = await response.text();

        if (responseText) {

            try {
                const errorData = JSON.parse(responseText);

                errorMessage =
                    errorData.message ||
                    errorData.error ||
                    errorMessage;

            } catch {
                errorMessage = responseText;
            }
        }

        if (response.status === 403) {
            errorMessage =
                "操作遭到拒絕（403）。請確認 CSRF Token 或登入權限。";
        }

        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return null;
    }

    const text = await response.text();

    if (!text) {
        return null;
    }

    try {
        return JSON.parse(text);
    } catch {
        return text;
    }
}

/* =====================================================
   7. MESSAGE
===================================================== */

function showMessage(text, type) {

    if (!message) return;

    message.textContent = text;
    message.className = `message ${type}`;
    message.hidden = false;
}

function hideMessage() {

    if (!message) return;

    message.textContent = "";
    message.className = "message";
    message.hidden = true;
}

/* =====================================================
   8. DATE HELPERS
===================================================== */

function getDateValue(value) {

    if (!value) return null;

    const date = new Date(value);

    return Number.isNaN(date.getTime()) ? null : date;
}

function formatTime(value) {

    const date = getDateValue(value);

    if (!date) return "尚無資料";

    return date.toLocaleString("zh-TW", {
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit",
        hour12: false
    });
}

function formatClock(value) {

    const date = getDateValue(value);

    if (!date) return "尚無資料";

    return date.toLocaleTimeString("zh-TW", {
        hour: "2-digit",
        minute: "2-digit",
        hour12: false
    });
}

function formatDuration(startValue, endValue = new Date()) {

    const start = getDateValue(startValue);
    const end = getDateValue(endValue);

    if (!start || !end) return "無法計算";

    const minutes = Math.max(
        0,
        Math.floor((end - start) / 60000)
    );

    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;

    return hours > 0
        ? `${hours} 小時 ${remainingMinutes} 分鐘`
        : `${remainingMinutes} 分鐘`;
}

/* =====================================================
   9. SESSION HELPERS
===================================================== */

function getSessionStart(session) {

    return session.startedAt ||
        session.startTime ||
        session.createdAt ||
        null;
}

function getSessionEnd(session) {

    return session.endedAt ||
        session.endTime ||
        null;
}

function getSessionTableNumber(session) {

    const table = currentTables.find(item =>
        Number(item.tableId) === Number(session.tableId)
    );

    return table
        ? table.tableNumber
        : `T${session.tableId}`;
}

function getFirstOrder(sessionId) {

    return currentOrders
        .filter(order =>
            Number(order.sessionId) === Number(sessionId)
        )
        .filter(order => getDateValue(order.orderTime))
        .sort((a, b) =>
            new Date(a.orderTime) - new Date(b.orderTime)
        )[0] || null;
}

/* =====================================================
   10. LOAD DATA
===================================================== */

async function loadTables(preserveMessage = false) {

    if (!tableList || !sessionList) return;

    if (!preserveMessage) {
        hideMessage();
    }

    if (refreshButton) {
        refreshButton.disabled = true;
    }

    tableList.textContent = "正在載入桌位資料……";
    sessionList.textContent = "正在載入用餐資料……";

    try {

        const [tableResponse, sessionResponse] =
            await Promise.all([
                fetch(API_URL, {
                    credentials: "same-origin"
                }),
                fetch(SESSION_URL, {
                    credentials: "same-origin"
                })
            ]);

        if (!tableResponse.ok) {
            throw new Error("無法載入桌位資料。");
        }

        if (!sessionResponse.ok) {
            throw new Error("無法載入用餐資料。");
        }

        const [tables, sessions] = await Promise.all([
            tableResponse.json(),
            sessionResponse.json()
        ]);

        if (!Array.isArray(tables) ||
            !Array.isArray(sessions)) {

            throw new Error("伺服器回傳的資料格式不正確。");
        }

        currentTables = tables;
        currentSessions = sessions;

        // Orders are supplementary data.
        // Their failure must not block table loading.

        try {

            const orderResponse = await fetch(ORDER_URL, {
                credentials: "same-origin"
            });

            if (orderResponse.ok) {

                const orders = await orderResponse.json();

                currentOrders = Array.isArray(orders)
                    ? orders
                    : [];

            } else {

                currentOrders = [];

                console.warn("無法取得訂單資料。");
            }

        } catch (orderError) {

            currentOrders = [];

            console.warn(
                "訂單資料載入失敗：",
                orderError
            );
        }

        displayTables();
        displayActiveSessions();
        updateTableSelect();
        updateSummary();
        displayHistory();
        updateDiningTimers();

    } catch (error) {

        console.error("桌位載入錯誤：", error);

        tableList.textContent = "目前無法載入桌位資料。";
        sessionList.textContent = "目前無法載入用餐資料。";

        if (historyList) {

            historyList.innerHTML = "";

            const empty = document.createElement("div");
            empty.className = "empty-state";
            empty.textContent = "目前無法載入歷史紀錄。";

            historyList.appendChild(empty);
        }

        showMessage(error.message, "error");

    } finally {

        if (refreshButton) {
            refreshButton.disabled = false;
        }
    }
}

/* =====================================================
   11. SUMMARY
===================================================== */

function updateSummary() {

    const available = currentTables.filter(
        table => table.status === "AVAILABLE"
    ).length;

    const occupied = currentTables.filter(
        table => table.status === "OCCUPIED"
    ).length;

    if (totalCount) {
        totalCount.textContent = currentTables.length;
    }

    if (availableCount) {
        availableCount.textContent = available;
    }

    if (occupiedCount) {
        occupiedCount.textContent = occupied;
    }
}

/* =====================================================
   12. TABLE ILLUSTRATION
===================================================== */

function createTableIllustration() {

    const container = document.createElement("div");
    container.className = "table-art";

    container.innerHTML = `
        <svg viewBox="0 0 120 120"
             xmlns="http://www.w3.org/2000/svg"
             aria-hidden="true">

            <g fill="#F6C28E"
               stroke="#D88A3E"
               stroke-width="2">

                <rect x="35" y="8" width="20" height="17" rx="6"/>
                <rect x="65" y="8" width="20" height="17" rx="6"/>
                <rect x="5" y="47" width="18" height="20" rx="6"/>
                <rect x="97" y="47" width="18" height="20" rx="6"/>
                <rect x="35" y="95" width="20" height="15" rx="6"/>
                <rect x="65" y="95" width="20" height="15" rx="6"/>

            </g>

            <ellipse cx="60" cy="60"
                     rx="44" ry="29"
                     fill="#C77C38" opacity=".15"/>

            <ellipse cx="60" cy="48"
                     rx="42" ry="22"
                     fill="#F7C58E"
                     stroke="#D88A3E"
                     stroke-width="2"/>

            <path d="M52 66 L55 91 L65 91 L68 66"
                  fill="#D88942"/>

            <ellipse cx="60" cy="92"
                     rx="15" ry="5"
                     fill="#E6A05A"/>

            <circle cx="60" cy="44" r="3"
                    fill="#D3A74C"/>
        </svg>
    `;

    return container;
}

/* =====================================================
   13. TABLE TOOLTIP
===================================================== */

function createTableTooltip(table, session) {

    const tooltip = document.createElement("div");
    tooltip.className = "table-hover-tooltip";

    const title = document.createElement("h4");
    title.textContent = `${table.tableNumber} 用餐資訊`;

    tooltip.appendChild(title);

    const firstOrder = session
        ? getFirstOrder(session.sessionId)
        : null;

    const details = session
        ? [
            [
                "顧客入座時間",
                formatTime(getSessionStart(session))
            ],
            [
                "第一筆訂單時間",
                firstOrder
                    ? formatTime(firstOrder.orderTime)
                    : "尚無訂單"
            ],
            [
                "目前用餐時間",
                formatDuration(getSessionStart(session))
            ],
            [
                "離席時間",
                getSessionEnd(session)
                    ? formatTime(getSessionEnd(session))
                    : "尚未離席"
            ],
            [
                "顧客人數",
                `${session.guestCount ?? "未提供"} 人`
            ]
        ]
        : [
            [
                "桌位狀態",
                table.status === "AVAILABLE"
                    ? "可使用"
                    : "目前無使用紀錄"
            ],
            ["座位數", `${table.capacity} 人`],
            ["顧客入座時間", "尚無資料"],
            ["第一筆訂單時間", "尚無資料"],
            ["目前用餐時間", "尚無資料"],
            ["離席時間", "尚未離席"]
        ];

    details.forEach(([label, value]) => {

        const row = document.createElement("p");
        row.className = "tooltip-row";

        const name = document.createElement("span");
        name.textContent = label;

        const content = document.createElement("strong");
        content.textContent = value;

        if (session &&
            session.status === "ACTIVE" &&
            label === "目前用餐時間") {

            row.dataset.startTime =
                getSessionStart(session) || "";

            row.dataset.liveDuration = "true";

            content.className = "tooltip-duration";
        }

        row.append(name, content);
        tooltip.appendChild(row);
    });

    return tooltip;
}

/* =====================================================
   14. DISPLAY TABLES
===================================================== */

function displayTables() {

    if (!tableList) return;

    tableList.innerHTML = "";

    if (currentTables.length === 0) {

        const empty = document.createElement("div");
        empty.className = "empty-state";
        empty.textContent = "目前沒有桌位資料。";

        tableList.appendChild(empty);
        return;
    }

    currentTables.forEach(table => {

        const activeSession = currentSessions.find(session =>
            Number(session.tableId) === Number(table.tableId) &&
            session.status === "ACTIVE"
        );

        const card = document.createElement("article");
        card.className = "floor-table";

        card.classList.add(
            table.status === "AVAILABLE"
                ? "available"
                : table.status === "OCCUPIED"
                    ? "occupied"
                    : "unknown"
        );

        card.appendChild(createTableIllustration());

        const labelRow = document.createElement("div");
        labelRow.className = "table-label-row";

        const name = document.createElement("span");
        name.className = "table-name";
        name.textContent = table.tableNumber;

        const status = document.createElement("span");
        status.className = "table-status";

        status.classList.add(
            table.status === "AVAILABLE"
                ? "available"
                : table.status === "OCCUPIED"
                    ? "occupied"
                    : "unknown"
        );

        status.textContent =
            table.status === "AVAILABLE"
                ? "可使用"
                : table.status === "OCCUPIED"
                    ? "使用中"
                    : "暫停使用";

        labelRow.append(name, status);

        const capacity = document.createElement("div");
        capacity.className = "table-capacity";
        capacity.textContent = `可容納 ${table.capacity} 人`;

        card.append(labelRow, capacity);
        card.appendChild(
            createTableTooltip(table, activeSession)
        );

        const button = document.createElement("button");

        button.type = "button";
        button.className = "table-action";

        if (table.status === "AVAILABLE") {

            button.textContent = "安排入座";

            button.addEventListener("click", () => {

                if (!tableSelect || !guestCountInput) return;

                tableSelect.value = String(table.tableId);

                updateCapacityHint();

                guestCountInput.focus();

                showMessage(
                    `已選擇 ${table.tableNumber}，請輸入用餐人數。`,
                    "success"
                );
            });

        } else if (activeSession) {

            button.textContent = "確認離席";
            button.classList.add("checkout-button");

            button.addEventListener("click", () => {
                endSession(activeSession.sessionId, button);
            });

        } else {

            button.textContent = "目前無法使用";
            button.disabled = true;
        }

        card.appendChild(button);
        tableList.appendChild(card);
    });
}

/* =====================================================
   15. TABLE SELECT
===================================================== */

function updateTableSelect() {

    if (!tableSelect) return;

    const previousValue = tableSelect.value;

    tableSelect.innerHTML = "";

    const defaultOption = document.createElement("option");

    defaultOption.value = "";
    defaultOption.textContent = "請選擇可使用的桌位";

    tableSelect.appendChild(defaultOption);

    currentTables
        .filter(table => table.status === "AVAILABLE")
        .forEach(table => {

            const option = document.createElement("option");

            option.value = table.tableId;

            option.textContent =
                `${table.tableNumber}（${table.capacity} 個座位）`;

            tableSelect.appendChild(option);
        });

    if ([...tableSelect.options].some(option =>
        option.value === previousValue
    )) {
        tableSelect.value = previousValue;
    }

    updateCapacityHint();
}

/* =====================================================
   16. CAPACITY
===================================================== */

function updateCapacityHint() {

    if (!tableSelect || !guestCountInput || !capacityHint) {
        return;
    }

    const selectedTable = currentTables.find(table =>
        String(table.tableId) === String(tableSelect.value)
    );

    if (!selectedTable) {

        capacityHint.textContent = "請先選擇桌位。";

        guestCountInput.max = String(MAX_GUEST_COUNT);
        updateGuestCountButtons();

        return;
    }

    const maxGuestCount = Math.min(
        MAX_GUEST_COUNT,
        Number(selectedTable.capacity) || MAX_GUEST_COUNT
    );

    capacityHint.textContent =
        `可選 1 至 ${maxGuestCount} 人（桌位容量 ${selectedTable.capacity} 人）。`;

    guestCountInput.max = String(maxGuestCount);

    if (Number(guestCountInput.value) > maxGuestCount) {
        guestCountInput.value = String(maxGuestCount);
    }

    updateGuestCountButtons();
}

function updateGuestCountButtons() {

    if (!guestCountInput) return;

    const count = Number(guestCountInput.value) || 1;
    const maxGuestCount = Number(guestCountInput.max) || MAX_GUEST_COUNT;

    if (guestCountDecreaseButton) {
        guestCountDecreaseButton.disabled = count <= 1;
    }

    if (guestCountIncreaseButton) {
        guestCountIncreaseButton.disabled = count >= maxGuestCount;
    }
}

function changeGuestCount(delta) {

    if (!guestCountInput) return;

    const currentCount = Number(guestCountInput.value);
    const safeCount = Number.isInteger(currentCount) ? currentCount : 1;
    const maxGuestCount = Number(guestCountInput.max) || MAX_GUEST_COUNT;

    guestCountInput.value = String(
        Math.max(1, Math.min(maxGuestCount, safeCount + delta))
    );

    updateGuestCountButtons();
}

/* =====================================================
   17. ACTIVE SESSIONS
===================================================== */

function displayActiveSessions() {

    if (!sessionList) return;

    sessionList.innerHTML = "";

    const activeSessions = currentSessions.filter(
        session => session.status === "ACTIVE"
    );

    if (activeSessions.length === 0) {

        const empty = document.createElement("div");

        empty.className = "empty-state";
        empty.textContent = "目前沒有進行中的用餐時段。";

        sessionList.appendChild(empty);

        return;
    }

    activeSessions.forEach(session => {

        const card = document.createElement("article");
        card.className = "session-card";

        const top = document.createElement("div");
        top.className = "session-top";

        const title = document.createElement("span");
        title.className = "session-title";
        title.textContent = getSessionTableNumber(session);

        const badge = document.createElement("span");
        badge.className = "table-status occupied";
        badge.textContent = "用餐中";

        top.append(title, badge);

        const info = document.createElement("div");
        info.className = "session-info";

        const guest = document.createElement("p");

        guest.textContent =
            `顧客人數：${session.guestCount ?? "未提供"} 人`;

        const start = document.createElement("p");

        start.textContent =
            `入座時間：${formatClock(getSessionStart(session))}`;

        const firstOrder = getFirstOrder(session.sessionId);

        const order = document.createElement("p");

        order.textContent =
            `第一筆訂單：${
                firstOrder
                    ? formatClock(firstOrder.orderTime)
                    : "尚無訂單"
            }`;

        const duration = document.createElement("div");

        duration.className = "duration-box";

        duration.dataset.startTime =
            getSessionStart(session) || "";

        duration.textContent =
            `目前用餐時間：${formatDuration(getSessionStart(session))}`;

        info.append(guest, start, order, duration);

        const checkout = document.createElement("button");

        checkout.type = "button";
        checkout.className = "checkout-button";
        checkout.textContent = "確認離席";

        checkout.addEventListener("click", () => {
            endSession(session.sessionId, checkout);
        });

        const unpaidCheckout = document.createElement("button");
        unpaidCheckout.type = "button";
        unpaidCheckout.className = "unpaid-button";
        unpaidCheckout.textContent = "未付款離席・登記欠款";
        unpaidCheckout.addEventListener("click", () => {
            createUnpaidBill(session.sessionId, unpaidCheckout);
        });

        card.append(top, info, checkout, unpaidCheckout);

        sessionList.appendChild(card);
    });
}

/* =====================================================
   18. LIVE TIMER
===================================================== */

function updateDiningTimers() {

    document.querySelectorAll(".duration-box").forEach(element => {

        const startTime = element.dataset.startTime;

        if (startTime) {

            element.textContent =
                `目前用餐時間：${formatDuration(startTime)}`;
        }
    });

    document.querySelectorAll(
        ".tooltip-row[data-live-duration='true']"
    ).forEach(row => {

        const value = row.querySelector(".tooltip-duration");
        const startTime = row.dataset.startTime;

        if (value && startTime) {
            value.textContent = formatDuration(startTime);
        }
    });
}

function startDiningTimer() {

    if (durationTimer) {
        clearInterval(durationTimer);
    }

    updateDiningTimers();

    durationTimer = setInterval(
        updateDiningTimers,
        60000
    );
}

/* =====================================================
   19. HISTORY
===================================================== */

function displayHistory() {

    if (!historyList || !historyCount) return;

    historyList.innerHTML = "";

    const completedSessions = currentSessions
        .filter(session => session.status === "COMPLETED")
        .sort((a, b) => {

            const dateA = getDateValue(getSessionEnd(a));
            const dateB = getDateValue(getSessionEnd(b));

            return (dateB?.getTime() || 0) -
                (dateA?.getTime() || 0);
        });

    historyCount.textContent =
        `${completedSessions.length} 筆紀錄`;

    if (completedSessions.length === 0) {

        const empty = document.createElement("div");

        empty.className = "empty-state";
        empty.textContent = "目前沒有歷史紀錄。";

        historyList.appendChild(empty);

        return;
    }

    completedSessions.slice(0, historyVisibleLimit).forEach(session => {

        const details = document.createElement("details");
        details.className = "history-details";

        const summary = document.createElement("summary");

        summary.className = "history-summary";

        summary.textContent =
            `${getSessionTableNumber(session)} · 顧客 ${
                session.guestCount ?? "未記錄"
            } 人`;

        const content = document.createElement("div");
        content.className = "history-content";

        const firstOrder = getFirstOrder(session.sessionId);

        const records = [
            [
                "顧客入座時間",
                formatTime(getSessionStart(session))
            ],
            [
                "第一筆訂單時間",
                firstOrder
                    ? formatTime(firstOrder.orderTime)
                    : "尚無訂單"
            ],
            [
                "離席時間",
                formatTime(getSessionEnd(session))
            ],
            [
                "總用餐時間",
                formatDuration(
                    getSessionStart(session),
                    getSessionEnd(session)
                )
            ],
            [
                "顧客人數",
                `${session.guestCount ?? "未記錄"} 人`
            ]
        ];

        records.forEach(([label, value]) => {

            const row = document.createElement("p");

            const strong = document.createElement("strong");
            strong.textContent = `${label}：`;

            const span = document.createElement("span");
            span.textContent = value;

            row.append(strong, span);

            content.appendChild(row);
        });

        details.append(summary, content);

        historyList.appendChild(details);
    });

    if (completedSessions.length > HISTORY_PAGE_SIZE) {
        const moreButton = document.createElement("button");
        moreButton.type = "button";
        moreButton.className = "history-more-button";
        moreButton.setAttribute(
            "aria-expanded",
            String(historyVisibleLimit >= completedSessions.length)
        );
        moreButton.textContent = historyVisibleLimit >= completedSessions.length
            ? "收起較舊紀錄"
            : `顯示較舊紀錄（剩餘 ${completedSessions.length - historyVisibleLimit} 筆）`;
        moreButton.addEventListener("click", () => {
            historyVisibleLimit = historyVisibleLimit >= completedSessions.length
                ? HISTORY_PAGE_SIZE
                : Math.min(historyVisibleLimit + HISTORY_PAGE_SIZE, completedSessions.length);
            displayHistory();
            historyList.querySelector(".history-more-button")?.focus();
        });
        historyList.appendChild(moreButton);
    }
}

/* =====================================================
   20. START SESSION
===================================================== */

async function startSession(event) {

    event.preventDefault();

    if (isSubmitting) return;

    if (!tableSelect || !guestCountInput) return;

    const tableId = tableSelect.value;
    const guestCount = Number(guestCountInput.value);

    if (!tableId) {

        showMessage("請先選擇桌位。", "error");

        return;
    }

    const selectedTable = currentTables.find(table =>
        Number(table.tableId) === Number(tableId)
    );

    if (!selectedTable ||
        selectedTable.status !== "AVAILABLE") {

        showMessage(
            "此桌位目前無法使用，請重新選擇。",
            "error"
        );

        await loadTables(true);

        return;
    }

    const maxGuestCount = Math.min(
        MAX_GUEST_COUNT,
        Number(selectedTable.capacity) || MAX_GUEST_COUNT
    );

    if (!Number.isInteger(guestCount) ||
        guestCount < 1 ||
        guestCount > maxGuestCount) {

        showMessage(`此桌可選擇 1 至 ${maxGuestCount} 人。`, "error");

        guestCountInput.focus();

        return;
    }

    if (guestCount > selectedTable.capacity) {

        showMessage(
            `此桌位最多可容納 ${selectedTable.capacity} 人。`,
            "error"
        );

        guestCountInput.focus();

        return;
    }

    if (!confirm(
        `確定要為 ${guestCount} 位顧客安排 ${selectedTable.tableNumber} 用餐嗎？`
    )) {
        return;
    }

    isSubmitting = true;

    if (startSessionButton) {
        startSessionButton.disabled = true;
        startSessionButton.textContent = "處理中……";
    }

    try {

        const response = await apiFetch(
            `${SESSION_URL}/start/${tableId}?guestCount=${guestCount}`,
            {
                method: "POST"
            }
        );

        await handleApiResponse(response);

        showMessage(
            "已成功安排顧客入座！",
            "success"
        );

        tableSelect.value = "";
        guestCountInput.value = "1";

        await loadTables(true);

    } catch (error) {

        console.error("入座錯誤：", error);

        showMessage(error.message, "error");

        await loadTables(true);

    } finally {

        isSubmitting = false;

        if (startSessionButton) {
            startSessionButton.disabled = false;
            startSessionButton.textContent = "開始用餐";
        }
    }
}

/* =====================================================
   21. CHECKOUT SESSION
===================================================== */

async function endSession(sessionId, button) {

    if (!confirm(
        `確定要執行離席作業嗎？\n用餐時段編號：${sessionId}\n\n請確認已完成結帳。`
    )) {
        return;
    }

    if (!button || button.disabled) return;

    button.disabled = true;
    button.textContent = "處理中……";

    try {

        // IMPORTANT:
        // PATCH request must include CSRF token.

        const response = await apiFetch(
            `${SESSION_URL}/${sessionId}/end`,
            {
                method: "PATCH"
            }
        );

        await handleApiResponse(response);

        showMessage(
            "離席作業完成！桌位資料即將更新。",
            "success"
        );

        await loadTables(true);

    } catch (error) {

        console.error("離席作業錯誤：", error);

        showMessage(error.message, "error");

        await loadTables(true);

    } finally {

        button.disabled = false;
    }
}

async function createUnpaidBill(sessionId, button) {
    const confirmed = confirm(
        `確定登記用餐時段 ${sessionId} 的未付款帳單並執行離席作業嗎？\n\n` +
        "帳單會移至未付款紀錄，桌位將可供下一組顧客使用。"
    );
    if (!confirmed || !button || button.disabled) return;

    button.disabled = true;
    button.textContent = "登記處理中…";
    try {
        const response = await apiFetch(
            `/unpaid-bills?sessionId=${encodeURIComponent(sessionId)}`,
            { method: "POST" }
        );
        await handleApiResponse(response);
        showMessage("未付款帳單已登記；桌位已釋出，可開始下一組用餐。", "success");
        await loadTables(true);
    } catch (error) {
        console.error("未付款離席登記失敗：", error);
        showMessage(error.message, "error");
        await loadTables(true);
    } finally {
        button.disabled = false;
        button.textContent = "未付款離席・登記欠款";
    }
}

/* =====================================================
   22. HISTORY BUTTON
===================================================== */

if (historyToggle && historyList) {

    historyToggle.addEventListener("click", () => {

        const expanded =
            historyToggle.getAttribute("aria-expanded") === "true";

        historyToggle.setAttribute(
            "aria-expanded",
            String(!expanded)
        );

        historyList.hidden = expanded;
    });
}

/* =====================================================
   23. EVENTS
===================================================== */

if (refreshButton) {

    refreshButton.addEventListener("click", () => {
        loadTables();
    });
}

if (startSessionForm) {

    startSessionForm.addEventListener(
        "submit",
        startSession
    );

} else if (startSessionButton) {

    startSessionButton.addEventListener(
        "click",
        startSession
    );
}

if (tableSelect) {

    tableSelect.addEventListener(
        "change",
        updateCapacityHint
    );
}

if (guestCountDecreaseButton) {
    guestCountDecreaseButton.addEventListener("click", () => {
        changeGuestCount(-1);
    });
}

if (guestCountIncreaseButton) {
    guestCountIncreaseButton.addEventListener("click", () => {
        changeGuestCount(1);
    });
}

if (guestCountInput) {
    guestCountInput.addEventListener("input", updateGuestCountButtons);
    guestCountInput.addEventListener("change", () => {
        const count = Number(guestCountInput.value);
        const maxGuestCount = Number(guestCountInput.max) || MAX_GUEST_COUNT;

        guestCountInput.value = String(
            Number.isInteger(count)
                ? Math.max(1, Math.min(maxGuestCount, count))
                : 1
        );

        updateGuestCountButtons();
    });
}

updateGuestCountButtons();

/* =====================================================
   24. INITIALIZATION
===================================================== */

if (historyList) {
    historyList.hidden = true;
}

if (historyToggle) {

    historyToggle.setAttribute(
        "aria-expanded",
        "false"
    );
}

loadTables();

startDiningTimer();
