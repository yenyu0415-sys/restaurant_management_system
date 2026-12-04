
// ========================================
// RESTAURANT MANAGEMENT SYSTEM
// Menu Management - FINAL
// ========================================

let allMenus = [];
let isSubmitting = false;

// ========================================
// DOM ELEMENTS
// ========================================

const menuTableBody = document.getElementById("menuTableBody");
const menuForm = document.getElementById("menuForm");

const menuSearch = document.getElementById("menuSearch");
const menuCategoryFilter = document.getElementById("menuCategoryFilter");
const menuStatusFilter = document.getElementById("menuStatusFilter");
const resetMenuFilters = document.getElementById("resetMenuFilters");

const menuTotalCount = document.getElementById("menuTotalCount");
const menuActiveCount = document.getElementById("menuActiveCount");
const menuInactiveCount = document.getElementById("menuInactiveCount");

const menuFormMessage = document.getElementById("menuFormMessage");
const menuListMessage = document.getElementById("menuListMessage");

const addMenuButton = document.getElementById("addMenuButton");

// ========================================
// MESSAGE HELPER
// ========================================

function showMessage(element, message, type) {
    if (!element) return;

    element.textContent = message;
    element.className = `message ${type}-message`;
    element.hidden = false;
}

function hideMessage(element) {
    if (!element) return;

    element.textContent = "";
    element.hidden = true;
}

// ========================================
// API ERROR HANDLER
// ========================================

async function handleApiResponse(response) {

    if (!response.ok) {

        let errorMessage = `HTTP Error: ${response.status}`;

        try {
            const errorData = await response.json();

            errorMessage =
                errorData.message ||
                errorData.error ||
                errorMessage;

        } catch {
            // Keep default error message.
        }

        throw new Error(errorMessage);
    }

    if (response.status === 204) {
        return null;
    }

    const text = await response.text();

    return text ? JSON.parse(text) : null;
}

// ========================================
// CSRF TOKEN
// Spring Security CookieCsrfTokenRepository
// ========================================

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

// ========================================
// COMMON API REQUEST
// ========================================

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

// ========================================
// CURRENCY FORMAT
// ========================================

function formatPrice(price) {

    const amount = Number(price);

    if (!Number.isFinite(amount)) {
        return "NT$ 0";
    }

    return new Intl.NumberFormat("zh-TW", {
        style: "currency",
        currency: "TWD",
        maximumFractionDigits: 0
    }).format(amount);
}

// ========================================
// LOAD MENUS
// ========================================

async function loadMenus() {

    if (!menuTableBody) return;

    menuTableBody.innerHTML = `
        <tr>
            <td colspan="5">載入中...</td>
        </tr>
    `;

    try {

        const response = await apiFetch("/menus");

        const menus = await handleApiResponse(response);

        if (!Array.isArray(menus)) {
            throw new Error("餐點資料格式錯誤。");
        }

        allMenus = menus;

        updateMenuSummary();
        updateCategoryOptions();
        renderMenus();

        hideMessage(menuListMessage);

        console.log("Menu data loaded:", allMenus);

    } catch (error) {

        console.error("Menu loading error:", error);

        menuTableBody.innerHTML = `
            <tr>
                <td colspan="5">
                    無法載入餐點資料，請確認伺服器是否正常運作。
                </td>
            </tr>
        `;

        showMessage(
            menuListMessage,
            "餐點資料載入失敗，請稍後再試。",
            "error"
        );
    }
}

// ========================================
// UPDATE MENU SUMMARY
// ========================================

function updateMenuSummary() {

    const total = allMenus.length;

    const active = allMenus.filter(
        menu => menu.active === true
    ).length;

    const inactive = total - active;

    if (menuTotalCount) {
        menuTotalCount.textContent = total;
    }

    if (menuActiveCount) {
        menuActiveCount.textContent = active;
    }

    if (menuInactiveCount) {
        menuInactiveCount.textContent = inactive;
    }
}

// ========================================
// UPDATE CATEGORY OPTIONS
// ========================================

function updateCategoryOptions() {

    if (!menuCategoryFilter) return;

    const currentValue = menuCategoryFilter.value;

    const categories = [
        ...new Set(
            allMenus
                .map(menu => menu.category)
                .filter(category =>
                    typeof category === "string" &&
                    category.trim()
                )
        )
    ].sort((a, b) => a.localeCompare(b, "en"));

    menuCategoryFilter.innerHTML = `
        <option value="">所有分類</option>
    `;

    categories.forEach(category => {

        const option = document.createElement("option");

        option.value = category;
        option.textContent = category;

        menuCategoryFilter.appendChild(option);
    });

    if (categories.includes(currentValue)) {
        menuCategoryFilter.value = currentValue;
    }
}

// ========================================
// FILTER AND SORT MENUS
// ========================================

function getFilteredMenus() {

    const keyword = menuSearch
        ? menuSearch.value.trim().toLowerCase()
        : "";

    const category = menuCategoryFilter
        ? menuCategoryFilter.value
        : "";

    const status = menuStatusFilter
        ? menuStatusFilter.value
        : "all";

    // Custom category display order
    const categoryOrder = [
        "Rice",
        "Noodle",
        "Burger",
        "Side",
        "Soup",
        "Dessert"
    ];

    return allMenus

        // 1. Search and filter
        .filter(menu => {

            const name = String(menu.menuName || "").toLowerCase();

            const matchesKeyword = name.includes(keyword);

            const matchesCategory =
                !category || menu.category === category;

            const matchesStatus =
                status === "all" ||
                (status === "active" && menu.active === true) ||
                (status === "inactive" && menu.active === false);

            return (
                matchesKeyword &&
                matchesCategory &&
                matchesStatus
            );
        })

        // 2. Sort by custom category order
        .sort((a, b) => {

            const categoryA = String(a.category || "");
            const categoryB = String(b.category || "");

            const indexA = categoryOrder.indexOf(categoryA);
            const indexB = categoryOrder.indexOf(categoryB);

            const orderA = indexA === -1
                ? categoryOrder.length
                : indexA;

            const orderB = indexB === -1
                ? categoryOrder.length
                : indexB;

            if (orderA !== orderB) {
                return orderA - orderB;
            }

            // 3. Sort menu names inside each category
            return String(a.menuName || "")
                .localeCompare(String(b.menuName || ""), "en");
        });
}

// ========================================
// RENDER MENUS
// ========================================

function renderMenus() {

    if (!menuTableBody) return;

    const filteredMenus = getFilteredMenus();

    menuTableBody.innerHTML = "";

    if (filteredMenus.length === 0) {

        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 5;

        cell.textContent = allMenus.length === 0
            ? "目前沒有餐點資料。"
            : "找不到符合條件的餐點。";

        row.appendChild(cell);
        menuTableBody.appendChild(row);

        return;
    }

    filteredMenus.forEach(menu => {

        const row = document.createElement("tr");

        // Menu Name
        const nameCell = document.createElement("td");
        nameCell.textContent = menu.menuName || "-";

        // Category
        const categoryCell = document.createElement("td");
        categoryCell.textContent = menu.category || "-";

        // Price
        const priceCell = document.createElement("td");
        priceCell.textContent = formatPrice(menu.price);

        // Status
        const statusCell = document.createElement("td");
        const statusBadge = document.createElement("span");

        statusBadge.className = menu.active
            ? "status status-active"
            : "status status-inactive";

        statusBadge.textContent = menu.active
            ? "啟用中"
            : "已停用";

        statusCell.appendChild(statusBadge);

        // Actions
        const actionCell = document.createElement("td");
        actionCell.className = "actions";

        // Unified sliding action control
        const actionSwitch = document.createElement("div");

        actionSwitch.className = "menu-action-switch";
        actionSwitch.setAttribute("role", "group");

        actionSwitch.setAttribute(
            "aria-label",
            `餐點操作：${menu.menuName || ""}`
        );

        const slider = document.createElement("span");

        slider.className = "menu-action-slider";
        slider.setAttribute("aria-hidden", "true");

        // Edit option
        const editButton = document.createElement("button");

        editButton.type = "button";
        editButton.className = "menu-action-option edit-option";
        editButton.textContent = "編輯";

        editButton.addEventListener("click", () => {

            actionSwitch.classList.remove("delete-selected");
            actionSwitch.classList.add("edit-selected");

            editMenu(menu.id);
        });

        // Permanent delete option
        const deleteButton = document.createElement("button");

        deleteButton.type = "button";
        deleteButton.className = "menu-action-option delete-option";
        deleteButton.textContent = "永久刪除";

        deleteButton.addEventListener("click", () => {

            actionSwitch.classList.remove("edit-selected");
            actionSwitch.classList.add("delete-selected");

            permanentlyDeleteMenu(menu.id);
        });

        actionSwitch.appendChild(slider);
        actionSwitch.appendChild(editButton);
        actionSwitch.appendChild(deleteButton);

        actionCell.appendChild(actionSwitch);

        // Availability switch
        const statusSwitch = document.createElement("input");

        statusSwitch.type = "checkbox";
        statusSwitch.className = "menu-status-switch";
        statusSwitch.checked = menu.active === true;

        statusSwitch.setAttribute("role", "switch");

        statusSwitch.setAttribute(
            "aria-label",
            `${menu.active ? "停用" : "啟用"}餐點 ${menu.menuName || ""}`
        );

        statusSwitch.addEventListener("change", () => {

            if (menu.active) {
                deactivateMenu(menu.id, statusSwitch);
            } else {
                activateMenu(menu.id, statusSwitch);
            }
        });

        const switchLabel = document.createElement("label");

        switchLabel.className = "menu-status-control";
        switchLabel.appendChild(statusSwitch);

        actionCell.appendChild(switchLabel);

        row.appendChild(nameCell);
        row.appendChild(categoryCell);
        row.appendChild(priceCell);
        row.appendChild(statusCell);
        row.appendChild(actionCell);

        menuTableBody.appendChild(row);
    });
}

// ========================================
// ADD MENU
// ========================================

if (menuForm) {

    menuForm.addEventListener("submit", async function(event) {

        event.preventDefault();

        if (isSubmitting) return;

        hideMessage(menuFormMessage);

        const menuName =
            document.getElementById("menuName").value.trim();

        const category =
            document.getElementById("category").value.trim();

        const priceValue =
            document.getElementById("price").value.trim();

        const price = Number(priceValue);

        if (!menuName || !category) {

            showMessage(
                menuFormMessage,
                "請輸入餐點名稱及餐點分類。",
                "error"
            );

            return;
        }

        if (!Number.isInteger(price) || price <= 0) {

            showMessage(
                menuFormMessage,
                "請輸入有效的整數價格。",
                "error"
            );

            return;
        }

        const newMenu = {
            menuName: menuName,
            category: category,
            price: price
        };

        try {

            isSubmitting = true;

            if (addMenuButton) {
                addMenuButton.disabled = true;
                addMenuButton.textContent = "新增中...";
            }

            const response = await apiFetch("/menus", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(newMenu)
            });

            await handleApiResponse(response);

            menuForm.reset();

            await loadMenus();

            // Hide success message after adding a menu
            hideMessage(menuFormMessage);

        } catch (error) {

            console.error("Add menu error:", error);

            showMessage(
                menuFormMessage,
                `新增失敗：${error.message}`,
                "error"
            );

        } finally {

            isSubmitting = false;

            if (addMenuButton) {
                addMenuButton.disabled = false;
                addMenuButton.textContent = "+ 新增餐點";
            }
        }
    });
}

// ========================================
// EDIT MENU
// ========================================

async function editMenu(id) {

    const menu = allMenus.find(
        item => String(item.id) === String(id)
    );

    if (!menu) {
        alert("找不到這項餐點。");
        return;
    }

    const newMenuName = prompt(
        "請輸入新的餐點名稱：",
        menu.menuName
    );

    if (newMenuName === null) return;

    if (!newMenuName.trim()) {
        alert("餐點名稱不可空白。");
        return;
    }

    const newCategory = prompt(
        "請輸入新的餐點分類：",
        menu.category
    );

    if (newCategory === null) return;

    if (!newCategory.trim()) {
        alert("餐點分類不可空白。");
        return;
    }

    const newPrice = prompt(
        "請輸入新的餐點價格（NT$）：",
        menu.price
    );

    if (newPrice === null) return;

    const price = Number(newPrice.trim());

    if (!Number.isInteger(price) || price <= 0) {
        alert("請輸入有效的整數價格。");
        return;
    }

    const updatedMenu = {
        menuName: newMenuName.trim(),
        category: newCategory.trim(),
        price: price
    };

    try {

        const response = await apiFetch(`/menus/${id}`, {
            method: "PUT",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(updatedMenu)
        });

        await handleApiResponse(response);

        await loadMenus();

        alert("餐點更新成功！");

    } catch (error) {

        console.error("Edit menu error:", error);

        alert(`更新失敗：${error.message}`);
    }
}

// ========================================
// PERMANENT DELETE MENU
// ========================================

async function permanentlyDeleteMenu(id) {

    const menu = allMenus.find(
        item => String(item.id) === String(id)
    );

    if (!menu) {
        alert("找不到這項餐點。");
        return;
    }

    const confirmed = confirm(
        `確定要永久刪除「${menu.menuName}」嗎？\n\n` +
        "此操作無法復原。\n" +
        "若此餐點已有訂單紀錄，系統將拒絕刪除。"
    );

    if (!confirmed) return;

    try {

        const response = await apiFetch(
            `/menus/${id}/permanent`,
            {
                method: "DELETE"
            }
        );

        await handleApiResponse(response);

        await loadMenus();

        // Hide success message after permanent deletion
        hideMessage(menuListMessage);

    } catch (error) {

        console.error("Permanent delete error:", error);

        showMessage(
            menuListMessage,
            `無法永久刪除：${error.message}`,
            "error"
        );
    }
}

// ========================================
// ACTIVATE MENU
// ========================================

async function activateMenu(id, button) {

    const confirmed = confirm(
        "確定要啟用這項餐點嗎？"
    );

    if (!confirmed) {
        button.checked = false;
        return;
    }

    try {

        button.disabled = true;

        const response = await apiFetch(
            `/menus/${id}/activate`,
            {
                method: "PATCH"
            }
        );

        await handleApiResponse(response);

        await loadMenus();

        showMessage(
            menuListMessage,
            "餐點已成功啟用！",
            "success"
        );

    } catch (error) {

        console.error("Activate menu error:", error);

        button.disabled = false;
        button.checked = false;

        showMessage(
            menuListMessage,
            `啟用失敗：${error.message}`,
            "error"
        );
    }
}

// ========================================
// DEACTIVATE MENU
// ========================================

async function deactivateMenu(id, button) {

    const confirmed = confirm(
        "確定要停用這項餐點嗎？"
    );

    if (!confirmed) {
        button.checked = true;
        return;
    }

    try {

        button.disabled = true;

        const response = await apiFetch(`/menus/${id}`, {
            method: "DELETE"
        });

        await handleApiResponse(response);

        await loadMenus();

        showMessage(
            menuListMessage,
            "餐點已成功停用！",
            "success"
        );

    } catch (error) {

        console.error("Deactivate menu error:", error);

        button.disabled = false;
        button.checked = true;

        showMessage(
            menuListMessage,
            `停用失敗：${error.message}`,
            "error"
        );
    }
}

// ========================================
// SEARCH AND FILTER EVENTS
// ========================================

if (menuSearch) {
    menuSearch.addEventListener("input", renderMenus);
}

if (menuCategoryFilter) {
    menuCategoryFilter.addEventListener("change", renderMenus);
}

if (menuStatusFilter) {
    menuStatusFilter.addEventListener("change", renderMenus);
}

if (resetMenuFilters) {

    resetMenuFilters.addEventListener("click", () => {

        if (menuSearch) {
            menuSearch.value = "";
        }

        if (menuCategoryFilter) {
            menuCategoryFilter.value = "";
        }

        if (menuStatusFilter) {
            menuStatusFilter.value = "all";
        }

        renderMenus();

        hideMessage(menuListMessage);
    });
}

// ========================================
// INITIAL LOAD
// ========================================

loadMenus();
