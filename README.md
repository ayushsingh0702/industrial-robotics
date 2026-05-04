# Multi-Robot Traffic Control System

Full-stack warehouse traffic simulation with:

- **Backend:** FastAPI + WebSocket
- **Frontend:** React (Vite)
- **Core logic:** A*, cooperative multi-agent planning, collision prevention, deadlock detection, task allocation, congestion heatmap

## Project Structure

- `backend/app/main.py` - FastAPI app and WebSocket stream
- `backend/app/grid.py` - Grid model and cell management
- `backend/app/robot.py` - Robot/task models
- `backend/app/planner.py` - A* and cooperative path planning
- `backend/app/collision.py` - Collision and deadlock handling
- `backend/app/scheduler.py` - Task assignment
- `backend/app/simulation.py` - Tick engine and state orchestration
- `frontend/src/App.jsx` - Main UI and live updates

## Backend Setup

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

API endpoints:

- `GET /grid`
- `GET /robots`
- `GET /state`
- `POST /task`
- `POST /start`
- `POST /stop`
- `POST /reset`
- `POST /scenario/sample`
- `WS /ws`

## Frontend Setup

```bash
cd frontend
npm install
npm run dev
```

Open: `http://localhost:5173`

## Sample Scenario (3-5 robots)

1. Start backend + frontend.
2. Click **Load Sample** to enqueue 5 crossing tasks.
3. Click **Start** to run simulation.
4. Observe:
   - no same-cell overlap
   - no edge swaps
   - waiting and reprioritization under congestion
   - heatmap intensity in frequently used cells

## Notes on Coordination Logic

- **MAPF:** Prioritized cooperative A* with time reservations.
- **Collision avoidance:** Prevents same-cell and edge-swap collisions each tick.
- **Deadlock handling:** Detects wait-for cycles and adjusts priorities.
- **Dynamic reroute:** Robots waiting repeatedly get temporary priority boost.
- **Traffic rules:** Priority order + designated wait-zone cells.
# industrial-robotics
# industrial-robotics
