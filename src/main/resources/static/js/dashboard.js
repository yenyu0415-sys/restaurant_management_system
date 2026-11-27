
async function loadDashboard() {

    // 1. Get HTML elements
    const totalTables = document.getElementById("totalTables");
    const activeOrders = document.getElementById("activeOrders");
    const todayPayments = document.getElementById("todayPayments");
    const dashboardError = document.getElementById("dashboardError");

    // 2. Check required HTML elements
    if (
        !totalTables ||
        !activeOrders ||
        !todayPayments ||
        !dashboardError
    ) {
        console.error("Dashboard HTML elements are missing.");
        return;
    }

    // 3. Show loading state
    totalTables.textContent = "載入中...";
    activeOrders.textContent = "載入中...";
    todayPayments.textContent = "載入中...";
    dashboardError.hidden = true;

    try {

        // 4. Request data from Spring Boot
        const response = await fetch("/dashboard/summary");

        // 5. Check HTTP response
        if (!response.ok) {
            throw new Error(`HTTP Error: ${response.status}`);
        }

        // 6. Convert JSON response
        const data = await response.json();

        // 7. Validate response fields
        if (
            data.totalTables === null ||
            data.totalTables === undefined ||
            data.activeOrders === null ||
            data.activeOrders === undefined ||
            data.todayPayments === null ||
            data.todayPayments === undefined
        ) {
            throw new Error("Dashboard data is incomplete.");
        }

        const tables = Number(data.totalTables);
        const orders = Number(data.activeOrders);
        const payments = Number(data.todayPayments);

        if (
            !Number.isFinite(tables) ||
            !Number.isFinite(orders) ||
            !Number.isFinite(payments) ||
            tables < 0 ||
            orders < 0 ||
            payments < 0
        ) {
            throw new Error("Invalid dashboard data.");
        }

        // 8. Format Taiwan Dollar
        const currencyFormatter = new Intl.NumberFormat(
            "zh-TW",
            {
                style: "currency",
                currency: "TWD",
                minimumFractionDigits: 0,
                maximumFractionDigits: 2
            }
        );

        // 9. Display dashboard data
        totalTables.textContent =
            tables.toLocaleString("zh-TW");

        activeOrders.textContent =
            orders.toLocaleString("zh-TW");

        todayPayments.textContent =
            currencyFormatter.format(payments);

        // 10. Hide error message
        dashboardError.hidden = true;
        dashboardError.textContent = "";

    } catch (error) {

        // 11. Log error
        console.error("Dashboard loading error:", error);

        // 12. Display fallback values
        totalTables.textContent = "-";
        activeOrders.textContent = "-";
        todayPayments.textContent = "-";

        // 13. Display error message
        dashboardError.textContent =
            "目前無法載入儀表板資料，請確認伺服器是否正常運作。";

        dashboardError.hidden = false;
    }
}

// 14. Load dashboard after page is ready
document.addEventListener("DOMContentLoaded", loadDashboard);
