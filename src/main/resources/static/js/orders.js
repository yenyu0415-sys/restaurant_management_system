/* =====================================================
   RESTAURANT MANAGEMENT SYSTEM
   ORDER MANAGEMENT
   FINAL VERSION - CSRF PROTECTED
===================================================== */


/* =====================================================
   1. STATE
===================================================== */

let allOrders = [];
let activeMenus = [];
let activeSessions = [];
let activeTables = [];
let currentEmployeeId = null;
let draftOrderItems = [];
let paidSessionIds = new Set();

const statusLabels = {
    PENDING: '待備餐',
    PREPARING: '準備中',
    COMPLETED: '已完成',
    CANCELLED: '已取消'
};


/* =====================================================
   2. DOM ELEMENTS
===================================================== */

const orderList = document.getElementById('orderList');
const orderCount = document.getElementById('orderCount');
const orderMessage = document.getElementById('orderMessage');

const statusFilter = document.getElementById('statusFilter');
const orderSearch = document.getElementById('orderSearch');
const refreshButton = document.getElementById('refreshButton');
const createOrderForm = document.getElementById('createOrderForm');
const createOrderSession = document.getElementById('createOrderSession');
const createOrderMenu = document.getElementById('createOrderMenu');
const createOrderQuantity = document.getElementById('createOrderQuantity');
const addDraftItemButton = document.getElementById('addDraftItemButton');
const draftOrderItemsElement = document.getElementById('draftOrderItems');
const draftOrderTotal = document.getElementById('draftOrderTotal');
const createOrderButton = document.getElementById('createOrderButton');
const createOrderEmployee = document.getElementById('createOrderEmployee');


/* =====================================================
   3. CSRF TOKEN
===================================================== */

async function getCsrfToken() {

    const response = await fetch('/csrf', {
        method: 'GET',
        credentials: 'same-origin',
        cache: 'no-store'
    });

    if (!response.ok) {
        throw new Error('無法取得 CSRF Token，請重新整理頁面。');
    }

    const data = await response.json();

    if (!data.token) {
        throw new Error('CSRF Token 不存在，請重新登入後再試。');
    }

    return data.token;
}


/* =====================================================
   4. COMMON API REQUEST
===================================================== */

async function apiFetch(url, options = {}) {

    const method = (options.method || 'GET').toUpperCase();

    const headers = new Headers(options.headers || {});

    if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)) {

        const csrfToken = await getCsrfToken();

        headers.set('X-XSRF-TOKEN', csrfToken);
    }

    const response = await fetch(url, {
        ...options,
        method,
        headers,
        credentials: 'same-origin'
    });

    if (response.redirected && /\/login(?:\.html)?(?:\?|$)/i.test(response.url)) {
        throw new Error('登入狀態已失效，請重新登入後再操作。');
    }

    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('text/html')) {
        if (response.ok) {
            throw new Error('伺服器回傳了網頁而非 API 資料。請重新啟動後端，載入最新的訂單 API。');
        }
    }

    return response;
}


/* =====================================================
   5. API ERROR HANDLER
===================================================== */

async function getErrorMessage(response, defaultMessage) {

    let message = defaultMessage;

    try {

        const responseText = await response.text();

        if (responseText) {

            try {

                const data = JSON.parse(responseText);

                message =
                    data.message ||
                    data.error ||
                    defaultMessage;

            } catch {

                message = responseText;

            }
        }

    } catch (error) {

        console.error('Error response parsing failed:', error);

    }

    if (response.status === 403) {
        return '操作遭到拒絕（403）。請確認 CSRF Token 或登入權限。';
    }

    if (response.status === 401) {
        return '登入已失效，請重新登入。';
    }

    return `${message} (HTTP ${response.status})`;
}


/* =====================================================
   6. FORMAT AMOUNT
===================================================== */

function formatAmount(amount) {

    const value = Number(amount);

    if (!Number.isFinite(value)) {
        return 'NT$ 0';
    }

    return `NT$ ${value.toLocaleString('en-US', {
        minimumFractionDigits: 0,
        maximumFractionDigits: 2
    })}`;
}


/* =====================================================
   7. FORMAT DATE
===================================================== */

function formatDate(dateValue) {

    if (!dateValue) {
        return '時間未提供';
    }

    const date = new Date(dateValue);

    if (Number.isNaN(date.getTime())) {
        return String(dateValue).replace('T', ' ');
    }

    return date.toLocaleString('zh-TW', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        hour12: false
    });
}


/* =====================================================
   8. MESSAGE
===================================================== */

function showMessage(message, type = 'success') {

    orderMessage.textContent = message;
    orderMessage.className = `order-message ${type}`;

}


function clearMessage() {

    orderMessage.textContent = '';
    orderMessage.className = 'order-message';

}


/* =====================================================
   9. UPDATE SUMMARY
===================================================== */

function updateSummary() {

    const unpaidOrders = allOrders.filter(order =>
        !paidSessionIds.has(Number(order.sessionId))
    );

    document.getElementById('totalOrders').textContent =
        unpaidOrders.length;

    document.getElementById('pendingOrders').textContent =
        unpaidOrders.filter(order => order.status === 'PENDING').length;

    document.getElementById('preparingOrders').textContent =
        unpaidOrders.filter(order => order.status === 'PREPARING').length;

    document.getElementById('completedOrders').textContent =
        unpaidOrders.filter(order => order.status === 'COMPLETED').length;

}

function updateCreateOrderAvailability() {
    const quantity = Number(createOrderQuantity.value);
    addDraftItemButton.disabled =
        !createOrderMenu.value ||
        !Number.isInteger(quantity) ||
        quantity < 1 ||
        quantity > 99;

    createOrderButton.disabled =
        !createOrderSession.value ||
        !currentEmployeeId ||
        draftOrderItems.length === 0;
}

function populateCreateOrderOptions() {
    const selectedSessionId = createOrderSession.value;
    createOrderSession.replaceChildren();

    const sessionPlaceholder = document.createElement('option');
    sessionPlaceholder.value = '';
    sessionPlaceholder.textContent = '請選擇使用中的桌位';
    createOrderSession.appendChild(sessionPlaceholder);

    activeSessions
        .filter(session =>
            session.status === 'ACTIVE' &&
            !paidSessionIds.has(Number(session.sessionId))
        )
        .sort((first, second) => Number(first.sessionId) - Number(second.sessionId))
        .forEach(session => {
            const table = activeTables.find(candidate =>
                Number(candidate.tableId) === Number(session.tableId)
            );
            const option = document.createElement('option');
            option.value = String(session.sessionId);
            option.textContent = `${table?.tableNumber ? `${table.tableNumber} 桌` : `桌位 ${session.tableId}`}`;
            createOrderSession.appendChild(option);
        });

    if (createOrderSession.options.length === 1) {
        sessionPlaceholder.textContent = '目前沒有可建立訂單的用餐時段';
    } else if (selectedSessionId) {
        createOrderSession.value = selectedSessionId;
    }

    const selectedMenuId = createOrderMenu.value;
    createOrderMenu.replaceChildren();

    const menuPlaceholder = document.createElement('option');
    menuPlaceholder.value = '';
    menuPlaceholder.textContent = activeMenus.length > 0
        ? '請選擇餐點'
        : '目前沒有啟用中的餐點';
    createOrderMenu.appendChild(menuPlaceholder);

    activeMenus.forEach(menu => {
        const option = document.createElement('option');
        option.value = String(menu.id);
        option.textContent = `${menu.menuName} · ${formatAmount(menu.price)}`;
        createOrderMenu.appendChild(option);
    });

    if (selectedMenuId && activeMenus.some(menu => String(menu.id) === selectedMenuId)) {
        createOrderMenu.value = selectedMenuId;
    }

    createOrderMenu.disabled = activeMenus.length === 0;
    createOrderEmployee.textContent = currentEmployeeId
        ? `目前員工：#${currentEmployeeId}`
        : '無法確認目前員工';
    updateCreateOrderAvailability();
}

function renderDraftOrderItems() {
    draftOrderItemsElement.replaceChildren();

    if (draftOrderItems.length === 0) {
        const empty = document.createElement('div');
        empty.className = 'draft-order-empty';
        empty.textContent = '尚未加入餐點';
        draftOrderItemsElement.appendChild(empty);
        draftOrderTotal.textContent = formatAmount(0);
        updateCreateOrderAvailability();
        return;
    }

    const total = draftOrderItems.reduce((sum, item) =>
        sum + item.unitPrice * item.quantity, 0);

    draftOrderItems.forEach((item, index) => {
        const row = document.createElement('div');
        row.className = 'draft-order-row';

        const name = document.createElement('span');
        name.className = 'draft-order-name';
        name.textContent = item.menuName;

        const quantity = document.createElement('span');
        quantity.className = 'draft-order-quantity';
        quantity.textContent = `× ${item.quantity}`;

        const subtotal = document.createElement('span');
        subtotal.className = 'draft-order-subtotal';
        subtotal.textContent = formatAmount(item.unitPrice * item.quantity);

        const removeButton = createButton('移除', 'draft-remove-button', () => {
            draftOrderItems.splice(index, 1);
            renderDraftOrderItems();
        });

        row.append(name, quantity, subtotal, removeButton);
        draftOrderItemsElement.appendChild(row);
    });

    draftOrderTotal.textContent = formatAmount(total);
    updateCreateOrderAvailability();
}

function addDraftMenuItem() {
    const menu = activeMenus.find(candidate =>
        Number(candidate.id) === Number(createOrderMenu.value)
    );
    const quantity = Number(createOrderQuantity.value);

    if (!menu || !Number.isInteger(quantity) || quantity < 1 || quantity > 99) {
        showMessage('請選擇餐點並輸入 1 至 99 的數量。', 'error');
        return;
    }

    const existingItem = draftOrderItems.find(item =>
        Number(item.menuId) === Number(menu.id)
    );
    if (existingItem) {
        existingItem.quantity += quantity;
    } else {
        draftOrderItems.push({
            menuId: Number(menu.id),
            menuName: menu.menuName,
            unitPrice: Number(menu.price),
            quantity
        });
    }

    createOrderMenu.value = '';
    createOrderQuantity.value = '1';
    clearMessage();
    renderDraftOrderItems();
}

async function submitNewOrder(event) {
    event.preventDefault();

    if (!createOrderSession.value || !currentEmployeeId || draftOrderItems.length === 0) {
        showMessage('請選擇用餐時段並加入至少一項餐點。', 'error');
        return;
    }

    createOrderButton.disabled = true;
    createOrderButton.textContent = '建立中…';

    try {
        const response = await apiFetch('/orders', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                sessionId: Number(createOrderSession.value),
                employeeId: Number(currentEmployeeId),
                items: draftOrderItems.map(item => ({
                    menuId: item.menuId,
                    quantity: item.quantity
                }))
            })
        });

        if (!response.ok) {
            throw new Error(await getErrorMessage(response, '建立訂單失敗。'));
        }

        const createdOrder = await response.json();
        draftOrderItems = [];
        renderDraftOrderItems();
        statusFilter.value = 'ALL';
        orderSearch.value = '';
        showMessage(`訂單 #${createdOrder.orderId} 已建立。`);
        await loadOrders();
    } catch (error) {
        showMessage(error.message, 'error');
    } finally {
        createOrderButton.textContent = '建立訂單';
        updateCreateOrderAvailability();
    }
}


/* =====================================================
   10. CREATE BUTTON
===================================================== */

function createButton(label, className, handler) {

    const button = document.createElement('button');

    button.type = 'button';
    button.textContent = label;
    button.className = className;

    button.addEventListener('click', () => handler(button));

    return button;

}


/* =====================================================
   11. UPDATE ORDER STATUS
===================================================== */

async function updateOrderStatus(orderId, nextStatus, button) {

    if (!confirm(
        `確定要將訂單 #${orderId} 更新為「${statusLabels[nextStatus]}」嗎？`
    )) {
        return;
    }

    button.disabled = true;
    button.textContent = '更新中...';

    try {

        const response = await apiFetch(
            `/orders/${orderId}/status?status=${encodeURIComponent(nextStatus)}`,
            {
                method: 'PATCH'
            }
        );

        if (!response.ok) {

            throw new Error(
                await getErrorMessage(response, '更新訂單狀態失敗。')
            );

        }

        showMessage(
            `訂單 #${orderId} 已更新為「${statusLabels[nextStatus]}」。`
        );

        await loadOrders();

    } catch (error) {

        console.error('Update order status error:', error);

        showMessage(error.message, 'error');

        button.disabled = false;

        button.textContent =
            nextStatus === 'PREPARING'
                ? '開始備餐'
                : '完成訂單';

    }

}


/* =====================================================
   12. CANCEL ORDER
===================================================== */

async function cancelOrder(orderId, button) {

    const confirmed = confirm(
        `確定要取消訂單 #${orderId} 嗎？\n` +
        `取消後，此訂單將不會計入帳單。`
    );

    if (!confirmed) {
        return;
    }

    button.disabled = true;
    button.textContent = '取消中...';

    try {

        const response = await apiFetch(
            `/orders/${orderId}/cancel`,
            {
                method: 'PATCH'
            }
        );

        if (!response.ok) {

            throw new Error(
                await getErrorMessage(response, '取消訂單失敗。')
            );

        }

        showMessage(`訂單 #${orderId} 已取消。`);

        await loadOrders();

    } catch (error) {

        console.error('Cancel order error:', error);

        showMessage(error.message, 'error');

        button.disabled = false;
        button.textContent = '取消';

    }

}


/* =====================================================
   13. DELETE CANCELLED ORDER
===================================================== */

async function deleteOrder(orderId, button) {

    if (!confirm(
        `確定要永久刪除已取消的訂單 #${orderId} 嗎？`
    )) {
        return;
    }

    button.disabled = true;
    button.textContent = '刪除中...';

    try {

        const response = await apiFetch(
            `/orders/${orderId}`,
            {
                method: 'DELETE'
            }
        );

        if (!response.ok) {

            throw new Error(
                await getErrorMessage(response, '刪除訂單失敗。')
            );

        }

        showMessage(`訂單 #${orderId} 已刪除。`);

        await loadOrders();

    } catch (error) {

        console.error('Delete order error:', error);

        showMessage(error.message, 'error');

        button.disabled = false;
        button.textContent = '刪除';

    }

}


async function addMenuItem(orderId, menuId, quantity, button) {
    button.disabled = true;
    try {
        const response = await apiFetch(`/orders/${orderId}/items`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ menuId: Number(menuId), quantity: Number(quantity) })
        });
        if (!response.ok) throw new Error(await getErrorMessage(response, '新增餐點失敗'));
        showMessage(`訂單 #${orderId} 已新增餐點`);
        await loadOrders();
    } catch (error) {
        showMessage(error.message, 'error');
        button.disabled = false;
    }
}

async function updateMenuItemQuantity(itemId, orderId, quantity, button) {
    const quantityControl = button.closest('.item-quantity-control');
    if (quantityControl?.dataset.updating === 'true') return;

    if (quantityControl) {
        quantityControl.dataset.updating = 'true';
        quantityControl.querySelectorAll('button').forEach(stepButton => {
            stepButton.disabled = true;
        });
    }

    try {
        const response = await apiFetch(
            `/orders/${orderId}/items/${itemId}`,
            {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ quantity })
            }
        );

        if (!response.ok) {
            throw new Error(await getErrorMessage(response, '更新餐點數量失敗'));
        }

        showMessage(`餐點數量已更新，訂單 #${orderId} 金額已重算`);
        await loadOrders();
    } catch (error) {
        showMessage(error.message, 'error');

        if (quantityControl) {
            quantityControl.dataset.updating = 'false';
            quantityControl.querySelectorAll('button').forEach(stepButton => {
                stepButton.disabled =
                    stepButton.dataset.step === 'down' &&
                    Number(quantityControl.dataset.remaining) <= 1;
            });
        }
    }
}

async function removeMenuItem(itemId, orderId, button) {
    if (!confirm('確定要刪除這項餐點嗎？')) return;
    button.disabled = true;
    try {
        const response = await apiFetch(`/order-items/${itemId}`, { method: 'DELETE' });
        if (!response.ok) throw new Error(await getErrorMessage(response, '刪除餐點失敗'));
        showMessage(`訂單 #${orderId} 餐點已刪除，金額已更新`);
        await loadOrders();
    } catch (error) {
        showMessage(error.message, 'error');
        button.disabled = false;
    }
}


/* =====================================================
   14. CREATE ORDER CARD
===================================================== */

function createOrderCard(order) {

    const card = document.createElement('article');
    card.className = 'order-card';

    /* HEADER */

    const header = document.createElement('div');
    header.className = 'order-card-header';

    const title = document.createElement('h3');
    title.textContent = `訂單編號 #${order.orderId}`;

    const status = document.createElement('span');

    status.className =
        `order-status status-${String(order.status).toLowerCase()}`;

    status.textContent =
        statusLabels[order.status] || '未知狀態';

    header.append(title, status);

    /* BODY */

    const body = document.createElement('div');
    body.className = 'order-card-body';

    /* META: SEATING TIME + EMPLOYEE */

    const meta = document.createElement('div');
    meta.className = 'order-meta';

    // 取得此訂單所屬用餐時段的實際入座時間
    const sessionInfo = document.createElement('div');
    sessionInfo.className = 'meta-item';

    const sessionIcon = document.createElement('span');
    sessionIcon.className = 'meta-icon';
    sessionIcon.textContent = '◷';

    const sessionStartedAt = getSessionStartedAt(order.sessionId);

    sessionInfo.append(
        sessionIcon,
        document.createTextNode(` 入座時間：${formatDate(sessionStartedAt)}`)
    );

    // 員工編號
    const employeeInfo = document.createElement('div');
    employeeInfo.className = 'meta-item';

    const employeeIcon = document.createElement('span');
    employeeIcon.className = 'meta-icon';
    employeeIcon.textContent = '♟';

    employeeInfo.append(
        employeeIcon,
        document.createTextNode(` 員工：${order.employeeId ?? '-'}`)
    );

    meta.append(sessionInfo, employeeInfo);

    /* ITEMS */

    const itemsSection = document.createElement('div');
    itemsSection.className = 'order-items';

    const items = Array.isArray(order.items)
        ? order.items
        : Array.isArray(order.itemResponses)
            ? order.itemResponses
            : [];

    if (items.length > 0) {

        items.forEach(item => {

            const row = document.createElement('div');
            row.className = 'order-item';

            const name = document.createElement('span');
            name.className = 'item-name';

            name.textContent = item.menuName || '未命名餐點';

            const price = document.createElement('span');
            price.className = 'item-price';

            price.textContent = formatAmount(item.subtotal);

            const remainingQuantity = Number(
                item.remainingQuantity ?? item.quantity ?? 0
            );
            const cancelledQuantity = Number(item.cancelledQuantity ?? 0);
            const canEditQuantity =
                ['PENDING', 'PREPARING'].includes(order.status) &&
                cancelledQuantity === 0;

            if (canEditQuantity) {
                const quantityControl = document.createElement('span');
                quantityControl.className = 'item-quantity-control';
                quantityControl.dataset.remaining = String(remainingQuantity);

                const decreaseButton = createButton(
                    '−',
                    'quantity-step',
                    button => updateMenuItemQuantity(
                        item.orderItemId,
                        order.orderId,
                        Number(item.quantity) - 1,
                        button
                    )
                );
                decreaseButton.dataset.step = 'down';
                decreaseButton.setAttribute('aria-label', `${item.menuName} 數量減少`);
                decreaseButton.disabled = remainingQuantity <= 1;

                const quantity = document.createElement('span');
                quantity.className = 'item-quantity';
                quantity.textContent = String(remainingQuantity);

                const increaseButton = createButton(
                    '+',
                    'quantity-step',
                    button => updateMenuItemQuantity(
                        item.orderItemId,
                        order.orderId,
                        Number(item.quantity) + 1,
                        button
                    )
                );
                increaseButton.dataset.step = 'up';
                increaseButton.setAttribute('aria-label', `${item.menuName} 數量增加`);

                quantityControl.append(decreaseButton, quantity, increaseButton);
                name.appendChild(quantityControl);
            } else {
                const quantity = document.createElement('span');
                quantity.className = 'item-quantity-readonly';
                quantity.textContent = `× ${remainingQuantity}`;
                name.appendChild(quantity);
            }

            if (item.cancelledQuantity > 0) {
                const cancelled = document.createElement('small');
                cancelled.textContent = `（已取消 ${item.cancelledQuantity}）`;
                name.appendChild(cancelled);
            }

            row.append(name);

            const lineActions = document.createElement('span');
            lineActions.style.cssText = 'display:flex;align-items:center;gap:5px;white-space:nowrap';
            lineActions.appendChild(price);

            if (
                ['PENDING', 'PREPARING'].includes(order.status) &&
                (item.cancelledQuantity ?? 0) === 0
            ) {
                lineActions.appendChild(
                    createButton('刪除', 'item-edit-button', button =>
                        removeMenuItem(item.orderItemId, order.orderId, button)
                    )
                );
            }

            row.appendChild(lineActions);
            itemsSection.appendChild(row);

        });

    } else {

        const empty = document.createElement('span');
        empty.className = 'no-items';
        empty.textContent = '目前沒有餐點明細';

        itemsSection.appendChild(empty);

    }

    if (['PENDING', 'PREPARING'].includes(order.status)) {
        const controls = document.createElement('div');
        controls.className = 'add-item-controls';

        const menuSelect = document.createElement('select');
        menuSelect.setAttribute('aria-label', '選擇新增餐點');

        const placeholder = document.createElement('option');
        placeholder.value = '';
        placeholder.textContent = '選擇餐點…';
        menuSelect.appendChild(placeholder);

        activeMenus.forEach(menu => {
            const option = document.createElement('option');
            option.value = menu.id;
            option.textContent = `${menu.menuName}（${formatAmount(menu.price)}）`;
            menuSelect.appendChild(option);
        });

        const quantityInput = document.createElement('input');
        quantityInput.type = 'number';
        quantityInput.min = '1';
        quantityInput.step = '1';
        quantityInput.value = '1';
        quantityInput.setAttribute('aria-label', '數量');

        const addButton = createButton('＋新增', 'item-edit-button', button => {
            if (
                !menuSelect.value ||
                !Number.isInteger(Number(quantityInput.value)) ||
                Number(quantityInput.value) < 1
            ) {
                showMessage('請選擇餐點並輸入有效數量', 'error');
                return;
            }

            addMenuItem(
                order.orderId,
                menuSelect.value,
                quantityInput.value,
                button
            );
        });

        if (activeMenus.length === 0) {
            menuSelect.disabled = true;
            addButton.disabled = true;
        }

        controls.append(menuSelect, quantityInput, addButton);
        itemsSection.appendChild(controls);
    }

    /* TOTAL */

    const total = document.createElement('div');
    total.className = 'order-total';

    const totalLabel = document.createElement('span');

    totalLabel.textContent =
        order.status === 'CANCELLED'
            ? '取消金額（不列入帳單）'
            : '總金額';

    const totalAmount = document.createElement('span');
    totalAmount.className = 'order-total-amount';
    totalAmount.textContent = formatAmount(order.totalAmount);

    if (order.status === 'CANCELLED') {
        totalAmount.style.textDecoration = 'line-through';
        totalAmount.style.color = '#999999';
    }

    total.append(totalLabel, totalAmount);

    if (order.status === 'CANCELLED') {

        const cancelledNote = document.createElement('div');

        cancelledNote.textContent =
            '此訂單已取消，不會計入帳單。';

        cancelledNote.style.width = '100%';
        cancelledNote.style.fontSize = '11px';
        cancelledNote.style.fontWeight = '400';
        cancelledNote.style.color = '#999999';
        cancelledNote.style.marginTop = '5px';

        total.appendChild(cancelledNote);
    }

    /* FOOTER */

    const footer = document.createElement('div');
    footer.className = 'order-card-footer';

    const time = document.createElement('span');
    time.className = 'order-time';
    time.textContent = `◷ ${formatDate(order.orderTime)}`;

    const actions = document.createElement('div');
    actions.className = 'order-actions';

    if (order.status === 'PENDING') {

        actions.appendChild(
            createButton(
                '開始備餐',
                'start-button',
                button => updateOrderStatus(
                    order.orderId,
                    'PREPARING',
                    button
                )
            )
        );

        actions.appendChild(
            createButton(
                '取消',
                'cancel-button',
                button => cancelOrder(order.orderId, button)
            )
        );

    } else if (order.status === 'PREPARING') {

        actions.appendChild(
            createButton(
                '✓ 完成訂單',
                'complete-button',
                button => updateOrderStatus(
                    order.orderId,
                    'COMPLETED',
                    button
                )
            )
        );

        actions.appendChild(
            createButton(
                '取消',
                'cancel-button',
                button => cancelOrder(order.orderId, button)
            )
        );

    } else if (order.status === 'COMPLETED') {

        const label = document.createElement('span');

        label.style.color = '#2E9D68';
        label.style.fontSize = '11px';
        label.style.fontWeight = '700';
        label.textContent = '✓ 已完成';

        actions.appendChild(label);

    } else if (order.status === 'CANCELLED') {

        actions.appendChild(
            createButton(
                '刪除',
                'delete-button',
                button => deleteOrder(order.orderId, button)
            )
        );

    }

    footer.append(time, actions);

    body.append(meta, itemsSection, total, footer);

    card.append(header, body);

    return card;
}


/* =====================================================
   14-1. GET DINING SESSION START TIME
===================================================== */

function getSessionStartedAt(sessionId) {

    if (sessionId === null || sessionId === undefined) {
        return null;
    }

    const session = activeSessions.find(candidate =>
        Number(candidate.sessionId) === Number(sessionId)
    );

    return session?.startedAt ?? null;
}


/* =====================================================
   14-2. GET TABLE NUMBER
===================================================== */

function getSessionTableNumber(sessionId) {

    const session = activeSessions.find(candidate =>
        Number(candidate.sessionId) === Number(sessionId)
    );

    if (!session) return null;

    const table = activeTables.find(candidate =>
        Number(candidate.tableId) === Number(session.tableId)
    );

    return table?.tableNumber ?? null;
}


/* =====================================================
   14-3. GROUPED SESSION ORDER CARD
===================================================== */

function createSessionOrderCard(sessionId, tableNumber, orders, allSessionOrders = orders) {

    const card = document.createElement('article');
    card.className = 'order-card session-order-group';

    const header = document.createElement('div');
    header.className = 'session-order-group-header';

    const title = document.createElement('h3');
    title.textContent = tableNumber
        ? `${tableNumber} 桌`
        : '桌號未提供';

    // 合併群組內訂單與此用餐時段的所有未結帳訂單
    const employeeSourceOrders = [...allSessionOrders, ...orders];

    const employeeIds = [...new Set(
        employeeSourceOrders
            .map(order => order.employeeId)
            .filter(employeeId =>
                employeeId !== null &&
                employeeId !== undefined &&
                String(employeeId).trim() !== ''
            )
            .map(employeeId => String(employeeId).trim())
    )].sort((first, second) => {
        const firstNumber = Number(first);
        const secondNumber = Number(second);

        if (Number.isFinite(firstNumber) && Number.isFinite(secondNumber)) {
            return firstNumber - secondNumber;
        }

        return first.localeCompare(second);
    });

    const employeeInfo = document.createElement('span');
    employeeInfo.className = 'session-order-count';
    employeeInfo.textContent = employeeIds.length > 0
        ? `員工：${employeeIds.join('、')}`
        : '員工：未提供';

    const count = document.createElement('span');
    count.className = 'session-order-count';
    count.textContent = `${orders.length} 筆訂單`;

    header.append(title, employeeInfo, count);
    card.appendChild(header);

    const entries = document.createElement('div');
    entries.className = 'session-order-entries';

    orders.forEach(order => {
        const orderCard = createOrderCard(order);
        orderCard.classList.add('session-order-entry');
        entries.appendChild(orderCard);
    });

    card.appendChild(entries);

    const sessionTotal = allSessionOrders.reduce((total, order) => {
        if (order.status === 'CANCELLED') return total;
        return total + Number(order.totalAmount || 0);
    }, 0);

    const total = document.createElement('div');
    total.className = 'session-order-total';

    const totalLabel = document.createElement('span');
    totalLabel.textContent = '本桌累計金額';

    const totalAmount = document.createElement('strong');
    totalAmount.className = 'session-order-total-amount';
    totalAmount.textContent = formatAmount(sessionTotal);

    total.append(totalLabel, totalAmount);
    card.appendChild(total);

    return card;
}


/* =====================================================
   15. FILTER AND SEARCH
===================================================== */

function renderOrders() {

    const selectedStatus = statusFilter.value;
    const searchValue = orderSearch.value.trim().toLowerCase();

    const unpaidOrders = allOrders.filter(order =>
        !paidSessionIds.has(Number(order.sessionId))
    );

    const filteredOrders = unpaidOrders.filter(order => {

        const matchesStatus =
            selectedStatus === 'ALL' ||
            order.status === selectedStatus;

        const tableNumber = order.sessionId == null
            ? ''
            : String(getSessionTableNumber(order.sessionId) ?? '').toLowerCase();

        const matchesSearch =
            String(order.orderId).toLowerCase().includes(searchValue) ||
            tableNumber.includes(searchValue);

        return matchesStatus && matchesSearch;
    });

    orderList.replaceChildren();

    const groupedOrders = new Map();

    filteredOrders.forEach(order => {

        const groupKey = order.sessionId == null
            ? `order-${order.orderId}`
            : `session-${order.sessionId}`;

        if (!groupedOrders.has(groupKey)) {

            groupedOrders.set(groupKey, {
                sessionId: order.sessionId,
                tableNumber: order.sessionId == null
                    ? null
                    : getSessionTableNumber(order.sessionId),
                orders: []
            });

        }

        groupedOrders.get(groupKey).orders.push(order);

    });

    const sessionGroups = [...groupedOrders.values()];

    orderCount.textContent =
        `顯示 ${filteredOrders.length} 筆訂單（${sessionGroups.length} 個群組；未結帳共 ${unpaidOrders.length} 筆）`;

    if (filteredOrders.length === 0) {

        const empty = document.createElement('div');
        empty.className = 'order-empty';
        empty.textContent = unpaidOrders.length === 0
            ? '目前沒有未結帳訂單。已結帳紀錄可於付款管理查看。'
            : '目前沒有符合條件的訂單。';

        orderList.appendChild(empty);
        return;
    }

    sessionGroups.forEach(group => {

        group.orders.sort((first, second) =>
            Number(first.orderId) - Number(second.orderId)
        );

        if (group.sessionId == null) {
            orderList.appendChild(createOrderCard(group.orders[0]));
            return;
        }

        const allSessionOrders = unpaidOrders.filter(order =>
            Number(order.sessionId) === Number(group.sessionId)
        );

        orderList.appendChild(
            createSessionOrderCard(
                group.sessionId,
                group.tableNumber,
                group.orders,
                allSessionOrders
            )
        );

    });

}


/* =====================================================
   16. LOAD ORDERS
===================================================== */

async function loadOrders() {

    refreshButton.disabled = true;
    refreshButton.textContent = '載入中...';

    try {

        const [response, paymentsResponse] = await Promise.all([
            apiFetch('/orders'),
            apiFetch('/payments')
        ]);

        if (!response.ok) {

            throw new Error(
                await getErrorMessage(response, '無法載入訂單資料。')
            );

        }

        const orders = await response.json();

        if (!paymentsResponse.ok) {
            throw new Error(
                await getErrorMessage(paymentsResponse, '無法確認訂單付款狀態，請重新整理。')
            );
        }

        const payments = await paymentsResponse.json();

        if (!Array.isArray(orders)) {
            throw new Error('收到的訂單資料格式不正確。');
        }

        if (!Array.isArray(payments)) {
            throw new Error('付款資料格式錯誤，無法確認訂單付款狀態。');
        }

        allOrders = orders;

        paidSessionIds = new Set(
            payments
                .filter(payment => payment.paymentStatus === 'COMPLETED')
                .map(payment => Number(payment.sessionId))
        );

        try {

            const [
                menusResponse,
                sessionsResponse,
                tablesResponse,
                employeeResponse
            ] = await Promise.all([
                apiFetch('/menus/active'),
                apiFetch('/dining-sessions'),
                apiFetch('/dining-tables'),
                apiFetch('/employees/me')
            ]);

            if (
                ![
                    menusResponse,
                    sessionsResponse,
                    tablesResponse,
                    employeeResponse
                ].every(item => item.ok)
            ) {
                throw new Error('無法載入建立訂單所需資料，請重新整理頁面。');
            }

            [activeMenus, activeSessions, activeTables] = await Promise.all([
                menusResponse.json(),
                sessionsResponse.json(),
                tablesResponse.json()
            ]);

            const employee = await employeeResponse.json();
            currentEmployeeId = Number(employee.employeeId) || null;

            populateCreateOrderOptions();

        } catch (optionError) {

            console.error('Load create-order options error:', optionError);

            activeMenus = [];
            activeSessions = [];
            activeTables = [];
            currentEmployeeId = null;

            populateCreateOrderOptions();

            showMessage(
                optionError.message || '無法載入建立訂單所需資料。',
                'error'
            );

        }

        updateSummary();
        renderOrders();

    } catch (error) {

        console.error('Load orders error:', error);

        orderCount.textContent = '無法載入訂單';

        orderList.replaceChildren();

        const errorElement = document.createElement('div');

        errorElement.className = 'order-empty';
        errorElement.textContent = error.message;

        orderList.appendChild(errorElement);

        showMessage(error.message, 'error');

    } finally {

        refreshButton.disabled = false;
        refreshButton.textContent = '↻ 重新整理';

    }

}


/* =====================================================
   17. EVENT LISTENERS
===================================================== */

statusFilter.addEventListener('change', renderOrders);

orderSearch.addEventListener('input', renderOrders);

refreshButton.addEventListener('click', () => {

    clearMessage();
    loadOrders();

});

createOrderMenu.addEventListener('change', updateCreateOrderAvailability);
createOrderQuantity.addEventListener('input', updateCreateOrderAvailability);
createOrderSession.addEventListener('change', updateCreateOrderAvailability);
addDraftItemButton.addEventListener('click', addDraftMenuItem);
createOrderForm.addEventListener('submit', submitNewOrder);

renderDraftOrderItems();


/* =====================================================
   18. INITIAL LOAD
===================================================== */

loadOrders();