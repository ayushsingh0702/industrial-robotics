const API_BASE = `http://${window.location.hostname}:8000`;
const WS_URL = `ws://${window.location.hostname}:8000/ws`;
const GRID_GAP = 1;
const GRID_PADDING = 4;

let state = null;
// Multi-select: set of robot IDs the user has toggled ON
let selectedRobotIds = new Set();
// Task queue: list of { robotId, pickup: [x,y], drop: [x,y] } to be sent on Execute
let pendingTasks = [];
let cellSize = 30;
let ws = null;

// DOM Elements
const engineStatus = document.getElementById('engineStatus');
const tickCount    = document.getElementById('tickCount');
const stepDelay    = document.getElementById('stepDelay');
const networkStatus = document.getElementById('networkStatus');
const collisionCount = document.getElementById('collisionCount');
const queueCount   = document.getElementById('queueCount');
const speedRange   = document.getElementById('speedRange');
const speedValue   = document.getElementById('speedValue');
const gridContainer = document.getElementById('gridContainer');
const pathLayer    = document.getElementById('pathLayer');
const robotLayer   = document.getElementById('robotLayer');
const unitDiagnostics = document.getElementById('unitDiagnostics');
const taskQueueBanner = document.getElementById('taskQueueBanner');
const taskQueueBannerText = document.getElementById('taskQueueBannerText');

// ──────────────────────────── Init ────────────────────────────
async function init() {
    setupEventListeners();
    await loadInitialState();
    connectWebSocket();
    handleResize();
}

function setupEventListeners() {
    document.getElementById('startBtn').onclick   = startSimulation;
    document.getElementById('stopBtn').onclick    = () => callApi('/stop');
    document.getElementById('resetBtn').onclick   = doReset;
    document.getElementById('initScenarioBtn').onclick = () => callApi('/scenario/sample');
    document.getElementById('queueTaskBtn').onclick    = queueTaskForSelected;
    document.getElementById('executeBtn').onclick      = executeAll;

    speedRange.oninput = (e) => {
        speedValue.innerText = e.target.value + 's';
    };

    window.onresize = handleResize;
}

function handleResize() {
    const width = window.innerWidth;
    if (width < 900) cellSize = 20;
    else if (width < 1200) cellSize = 24;
    else cellSize = 30;
    render();
}

// ──────────────────────────── API helpers ────────────────────────────
async function loadInitialState() {
    try {
        const response = await fetch(`${API_BASE}/state`);
        if (!response.ok) throw new Error("Backend not reachable");
        state = await response.json();
        render();
        networkStatus.innerText = "System ready";
    } catch (err) {
        console.error("Fetch error:", err);
        networkStatus.innerText = "Waiting for backend...";
    }
}

function connectWebSocket() {
    ws = new WebSocket(WS_URL);
    ws.onopen    = () => { networkStatus.innerText = "Live Link Active"; };
    ws.onmessage = (event) => { state = JSON.parse(event.data); render(); };
    ws.onclose   = () => {
        networkStatus.innerText = "Reconnecting...";
        setTimeout(connectWebSocket, 2000);
    };
}

async function callApi(path, options = {}) {
    try {
        const response = await fetch(`${API_BASE}${path}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: "{}",
            ...options,
        });
        if (!response.ok) throw new Error(await response.text() || "Request failed");
        return await response.json();
    } catch (error) {
        console.error("API error:", error);
    }
}

// ──────────────────────────── Robot Selection ────────────────────────────
function toggleRobot(id) {
    if (selectedRobotIds.has(id)) {
        selectedRobotIds.delete(id);
    } else {
        selectedRobotIds.add(id);
    }
    renderUnitGrid();
    renderDiagnostics();
}

const defaultPickups = [[2,2], [17,2], [2,17], [17,17]];
const defaultDrops = [[10,2], [2,10], [17,10], [10,17]];

function queueTaskForSelected() {
    if (selectedRobotIds.size === 0) {
        showToast('⚠️ Select at least one robot first');
        return;
    }

    const pickupX = document.getElementById('pickupX').value;
    const pickupY = document.getElementById('pickupY').value;
    const dropX   = document.getElementById('dropX').value;
    const dropY   = document.getElementById('dropY').value;

    let index = 0;
    for (const id of selectedRobotIds) {
        const existing = pendingTasks.findIndex(t => t.robotId === id);
        if (existing !== -1) pendingTasks.splice(existing, 1);
        
        let pX, pY, dX, dY;
        if (selectedRobotIds.size > 1 && (!pickupX || !pickupY || !dropX || !dropY)) {
            // Assign distinct points dynamically
            const p = defaultPickups[index % defaultPickups.length];
            const d = defaultDrops[index % defaultDrops.length];
            pX = p[0]; pY = p[1];
            dX = d[0]; dY = d[1];
        } else {
            pX = parseInt(pickupX) || 2;
            pY = parseInt(pickupY) || 2;
            dX = parseInt(dropX) || 17;
            dY = parseInt(dropY) || 17;
        }

        pendingTasks.push({ robotId: id, pickup: [pX, pY], drop: [dX, dY] });
        index++;
    }

    updateQueueBanner();
    document.getElementById('executeBtn').disabled = false;
    showToast(`✅ Task queued for ${selectedRobotIds.size} robot(s)`);
}

function updateQueueBanner() {
    queueCount.innerText = `${pendingTasks.length} tasks`;
    if (pendingTasks.length > 0) {
        taskQueueBanner.style.display = 'block';
        taskQueueBannerText.innerHTML = pendingTasks.map(t =>
            `<span class="queue-tag">U-${t.robotId}: (${t.pickup[0]},${t.pickup[1]}) → (${t.drop[0]},${t.drop[1]})</span>`
        ).join('');
    } else {
        taskQueueBanner.style.display = 'none';
    }
}

// ──────────────────────────── Execute All ────────────────────────────
async function executeAll() {
    if (pendingTasks.length === 0) {
        showToast('⚠️ No tasks queued');
        return;
    }

    // 1. Assign all tasks simultaneously
    const assignPromises = pendingTasks.map(t =>
        callApi("/assign-task", {
            body: JSON.stringify({
                robot_id: t.robotId,
                pickup: t.pickup,
                drop: t.drop,
            }),
        })
    );
    await Promise.all(assignPromises);

    // 2. Start the simulation engine
    await callApi('/start', {
        body: JSON.stringify({ tick_interval: parseFloat(speedRange.value) })
    });

    // Clear queue
    pendingTasks = [];
    updateQueueBanner();
    document.getElementById('executeBtn').disabled = true;
    showToast(`🚀 All robots deployed!`);
}

async function startSimulation() {
    await callApi('/start', {
        body: JSON.stringify({ tick_interval: parseFloat(speedRange.value) })
    });
}

async function doReset() {
    pendingTasks = [];
    updateQueueBanner();
    selectedRobotIds.clear();
    document.getElementById('executeBtn').disabled = true;
    await callApi('/reset');
}

// ──────────────────────────── Render ────────────────────────────
function render() {
    if (!state) return;

    // Status bar
    engineStatus.innerText   = state.running ? 'ONLINE' : 'OFFLINE';
    engineStatus.className   = `status ${state.running ? 'active' : 'inactive'}`;
    tickCount.innerText      = state.tick;
    stepDelay.innerText      = state.tick_interval + 's';
    collisionCount.innerText = state.total_collisions || 0;

    document.getElementById('startBtn').disabled = state.running;
    document.getElementById('stopBtn').disabled  = !state.running;

    renderGrid();
    renderPaths();
    renderRobots();
    renderDiagnostics();
    renderInventory();
    renderAlerts();
    renderUnitGrid();
}

function renderUnitGrid() {
    const grid = document.getElementById('unitGrid');
    if (!state || !state.robots) return;

    grid.innerHTML = state.robots.map(r => {
        const isSelected = selectedRobotIds.has(r.id);
        const hasTask    = pendingTasks.some(t => t.robotId === r.id);
        const dot        = getStatusColor(r.status);

        return `
        <div class="unit-card ${isSelected ? 'selected' : ''} ${hasTask ? 'has-task' : ''}"
             id="unit-card-${r.id}"
             onclick="toggleRobot(${r.id})">
            <span class="id">U-${r.id}</span>
            <span class="status-dot" style="background: ${dot}"></span>
            ${hasTask ? '<span class="task-badge-mini">✓</span>' : ''}
        </div>`;
    }).join('');
}

function getStatusColor(status) {
    if (status === 'idle')              return '#94a3b8';
    if (status === 'moving_to_pickup')  return '#6366f1';
    if (status === 'delivering')        return '#f59e0b';
    if (status === 'picking')           return '#22c55e';
    if (status === 'completed')         return '#22c55e';
    return '#94a3b8';
}

function renderAlerts() {
    const alertList = document.getElementById('alertList');
    if (!state.alerts) return;

    alertList.innerHTML = state.alerts.map(alert => {
        let color = '#94a3b8';
        if (alert.type === 'WARNING')   color = '#f59e0b';
        if (alert.type === 'COLLISION') color = '#ef4444';

        return `
        <div class="task-item" style="border-left-color: ${color}">
            <span style="font-size: 0.7rem; color: #94a3b8">${new Date(alert.timestamp).toLocaleTimeString()}</span><br>
            <strong>${alert.message}</strong>
        </div>`;
    }).join('');
}

function renderInventory() {
    const inventoryList = document.getElementById('inventoryList');
    if (!state.inventory) return;

    inventoryList.innerHTML = state.inventory.map(item => `
    <div class="task-item" style="border-left-color: ${item.holderId ? '#f59e0b' : '#22c55e'}">
        <span class="task-badge">${item.id}</span>
        <strong>${item.name}</strong><br>
        <span style="font-size: 0.75rem; color: #94a3b8">
            ${item.holderId ? `Held by ${item.holderId}` : `Location: (${item.position.x}, ${item.position.y})`}
        </span>
    </div>`).join('');
}

function renderGrid() {
    const { grid, collisions } = state;
    const collisionCells = new Set((collisions?.same_cell || []).map(p => `${p.x},${p.y}`));

    gridContainer.style.gridTemplateColumns = `repeat(${grid.width}, ${cellSize}px)`;
    gridContainer.style.gridTemplateRows    = `repeat(${grid.height}, ${cellSize}px)`;
    gridContainer.style.gap     = `${GRID_GAP}px`;
    gridContainer.style.padding = `${GRID_PADDING}px`;

    gridContainer.innerHTML = grid.cells.flatMap((row, y) =>
        row.map((cell, x) => {
            const isCollision = collisionCells.has(`${x},${y}`);
            return `<div class="cell ${cell} ${isCollision ? 'collision' : ''}" style="width:${cellSize}px;height:${cellSize}px"></div>`;
        })
    ).join('');
}

function renderPaths() {
    pathLayer.innerHTML = state.robots.flatMap((robot) =>
        robot.path.map((point) => {
            const isSelected = selectedRobotIds.has(robot.id);
            const x    = GRID_PADDING + point.x * (cellSize + GRID_GAP) + cellSize * 0.4;
            const y    = GRID_PADDING + point.y * (cellSize + GRID_GAP) + cellSize * 0.4;
            const size = Math.max(4, cellSize * 0.15);
            return `
            <div class="path-point ${isSelected ? 'selected' : ''}"
                 style="background-color: ${robot.color}; width:${size}px; height:${size}px; transform:translate(${x}px,${y}px)">
            </div>`;
        })
    ).join('');
}

function renderRobots() {
    const robotSize   = Math.max(16, cellSize - 2);
    const animationMs = Math.max(80, Math.floor(state.tick_interval * 1000 * 0.85));

    robotLayer.innerHTML = state.robots.map((robot) => {
        const isSelected  = selectedRobotIds.has(robot.id);
        const x = GRID_PADDING + robot.position.x * (cellSize + GRID_GAP) + (cellSize - robotSize) / 2;
        const y = GRID_PADDING + robot.position.y * (cellSize + GRID_GAP) + (cellSize - robotSize) / 2;

        const isRerouting = robot.path.length === 0 && robot.tasks.length > 0;
        const glow        = isRerouting ? 'box-shadow: 0 0 20px #8b5cf6;' : '';
        const selBorder   = isSelected  ? '2px solid white' : 'none';

        return `
        <div class="robot ${robot.status}"
             style="width:${robotSize}px; height:${robotSize}px; transform:translate(${x}px,${y}px); transition-duration:${animationMs}ms; z-index:${isSelected ? 20 : 10}; border:${selBorder}; ${glow}">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <rect x="5" y="8" width="14" height="11" rx="2" fill="${robot.color}" fill-opacity="${robot.has_payload ? '1' : '0.7'}" />
                <path d="M9 20V22M15 20V22" stroke="${robot.color}" stroke-width="2" stroke-linecap="round" />
                <circle cx="9" cy="12" r="1.5" fill="white" />
                <circle cx="15" cy="12" r="1.5" fill="white" />
                <path d="M12 8V5M12 5L10 3M12 5L14 3" stroke="${robot.color}" stroke-width="2" stroke-linecap="round" />
                ${robot.has_payload ? '<rect x="7" y="6" width="10" height="4" rx="1" fill="#f59e0b" transform="translate(0,-2)" />' : ''}
            </svg>
        </div>`;
    }).join('');
}

function renderDiagnostics() {
    // Show info for the last selected robot (or first if multiple)
    const idToShow = selectedRobotIds.size > 0 ? [...selectedRobotIds][selectedRobotIds.size - 1] : null;
    const selectedRobot = idToShow && state ? state.robots.find(r => r.id === idToShow) : null;

    if (!selectedRobot) {
        unitDiagnostics.innerHTML = '<p>Select a robot to see diagnostics</p>';
        return;
    }

    const pending = pendingTasks.find(t => t.robotId === selectedRobot.id);

    unitDiagnostics.innerHTML = `
    <div style="display:flex; align-items:center; gap:1rem; margin-bottom:1rem;">
        <div style="width:40px; height:40px;">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <rect x="5" y="8" width="14" height="11" rx="2" fill="${selectedRobot.color}" fill-opacity="${selectedRobot.has_payload ? '1' : '0.7'}" />
                <path d="M9 20V22M15 20V22" stroke="${selectedRobot.color}" stroke-width="2" stroke-linecap="round" />
                <circle cx="9" cy="12" r="1.5" fill="white" />
                <circle cx="15" cy="12" r="1.5" fill="white" />
                <path d="M12 8V5M12 5L10 3M12 5L14 3" stroke="${selectedRobot.color}" stroke-width="2" stroke-linecap="round" />
            </svg>
        </div>
        <div>
            <p style="font-weight:600; font-size:1.1rem; margin:0">Unit #${selectedRobot.id}</p>
            <p style="color:#94a3b8; font-size:0.8rem; margin:0">Pos: ${selectedRobot.position.x}, ${selectedRobot.position.y}</p>
        </div>
    </div>
    <p><strong>Status:</strong> ${selectedRobot.status.replace(/_/g, ' ').toUpperCase()}</p>
    ${selectedRobot.has_payload ? '<div class="payload-indicator"><span>📦 CARGO DETECTED</span></div>' : ''}
    ${pending ? `<div class="payload-indicator" style="background: rgba(99,102,241,0.15); border-color: #6366f1; color:#818cf8"><span>📋 QUEUED: (${pending.pickup[0]},${pending.pickup[1]}) → (${pending.drop[0]},${pending.drop[1]})</span></div>` : ''}
    <div class="task-list">
        <p class="label">Task Queue (${selectedRobot.tasks.length}):</p>
        ${selectedRobot.tasks.map((t, i) => `
        <div class="task-item">
            <span class="task-badge">#${t.taskId}</span>
            ${i === 0 ? "ACTIVE: " : "QUEUED: "}
            (${t.pickup.x},${t.pickup.y}) → (${t.drop.x},${t.drop.y})
        </div>`).join('')}
        ${selectedRobot.tasks.length === 0 ? '<p style="color:#94a3b8">No active tasks</p>' : ''}
    </div>`;
}

// ──────────────────────────── Toast notifications ────────────────────────────
function showToast(msg) {
    let toast = document.getElementById('toast');
    if (!toast) {
        toast = document.createElement('div');
        toast.id = 'toast';
        toast.style.cssText = `
            position:fixed; bottom:24px; right:24px; z-index:9999;
            background:#1e293b; color:#f1f5f9; border:1px solid #334155;
            padding:12px 20px; border-radius:10px; font-size:0.9rem;
            box-shadow:0 8px 32px rgba(0,0,0,0.4);
            transition: opacity 0.3s ease;
        `;
        document.body.appendChild(toast);
    }
    toast.innerText = msg;
    toast.style.opacity = '1';
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => { toast.style.opacity = '0'; }, 2500);
}

// ──────────────────────────── Start ────────────────────────────
init();
