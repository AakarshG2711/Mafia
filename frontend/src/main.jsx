import React, { useEffect, useMemo, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { Crown, DoorOpen, LogOut, Moon, Play, RefreshCcw, Shield, Skull, Sun, UserMinus, Vote } from "lucide-react";
import { apiRequest, socketUrl } from "./api";
import "./styles.css";

const defaultSettings = { mafiaCount: 1, doctorCount: 1, jesterCount: 1, dayVoteSeconds: 120 };

function App() {
  const [token, setToken] = useState(() => localStorage.getItem("token"));
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem("user") || "null"));
  const [authMode, setAuthMode] = useState("login");
  const [authForm, setAuthForm] = useState({ name: "", email: "", password: "" });
  const [joinCode, setJoinCode] = useState("");
  const [settings, setSettings] = useState(defaultSettings);
  const [room, setRoom] = useState(null);
  const [selectedTarget, setSelectedTarget] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [now, setNow] = useState(Date.now());
  const socketRef = useRef(null);

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    if (!token || !room?.code) return;
    const socket = new WebSocket(socketUrl());
    socketRef.current = socket;
    socket.onopen = () => socket.send(JSON.stringify({ type: "SUBSCRIBE", roomCode: room.code }));
    socket.onmessage = (event) => {
      const data = JSON.parse(event.data);
      if (data.payload) {
        loadRoom(room.code, false);
      }
      if (data.type === "TIMER_ENDED") {
        loadRoom(room.code, false);
      }
    };
    return () => socket.close();
  }, [token, room?.code]);

  const alivePlayers = useMemo(() => room?.players?.filter((player) => player.alive) || [], [room]);
  const targets = alivePlayers.filter((player) => player.id !== room?.currentPlayerId || room?.phase === "NIGHT");
  const secondsLeft = room?.phaseEndsAt ? Math.max(0, Math.ceil((new Date(room.phaseEndsAt).getTime() - now) / 1000)) : null;

  async function run(action) {
    setLoading(true);
    setError("");
    setMessage("");
    try {
      await action();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function submitAuth(event) {
    event.preventDefault();
    run(async () => {
      const path = authMode === "login" ? "/auth/login" : "/auth/register";
      const payload = authMode === "login"
        ? { email: authForm.email, password: authForm.password }
        : authForm;
      const data = await apiRequest(path, { method: "POST", body: JSON.stringify(payload) });
      localStorage.setItem("token", data.token);
      localStorage.setItem("user", JSON.stringify(data.user));
      setToken(data.token);
      setUser(data.user);
      setMessage(authMode === "login" ? "Logged in" : "Account created");
    });
  }

  async function createRoom() {
    run(async () => {
      const data = await apiRequest("/rooms", { method: "POST", body: JSON.stringify(settings) });
      setRoom(data);
      setMessage(`Room ${data.code} created`);
    });
  }

  async function joinRoom(event) {
    event.preventDefault();
    run(async () => {
      const data = await apiRequest("/rooms/join", { method: "POST", body: JSON.stringify({ code: joinCode }) });
      setRoom(data);
      setJoinCode("");
      setMessage(`Joined room ${data.code}`);
    });
  }

  async function loadRoom(code = room?.code, showMessage = true) {
    if (!code) return;
    const data = await apiRequest(`/rooms/${code}`);
    setRoom(data);
    if (showMessage) setMessage("Room refreshed");
  }

  async function saveSettings() {
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/settings`, { method: "PUT", body: JSON.stringify(settings) });
      setRoom(data);
      setMessage("Settings saved");
    });
  }

  async function startGame() {
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/start`, { method: "POST" });
      setRoom(data);
      setMessage("Game started");
    });
  }

  async function advance() {
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/advance`, { method: "POST" });
      setRoom(data);
      setSelectedTarget("");
      setMessage("Phase advanced");
    });
  }

  async function kick(playerId) {
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/players/${playerId}`, { method: "DELETE" });
      setRoom(data);
      setMessage("Player kicked");
    });
  }

  async function submitNightAction() {
    if (!selectedTarget) return;
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/night-action`, {
        method: "POST",
        body: JSON.stringify({ targetPlayerId: Number(selectedTarget) })
      });
      setRoom(data);
      setMessage("Night action submitted");
    });
  }

  async function submitVote() {
    if (!selectedTarget) return;
    run(async () => {
      const data = await apiRequest(`/rooms/${room.code}/vote`, {
        method: "POST",
        body: JSON.stringify({ targetPlayerId: Number(selectedTarget) })
      });
      setRoom(data);
      setMessage("Vote submitted");
    });
  }

  function logout() {
    localStorage.clear();
    setToken(null);
    setUser(null);
    setRoom(null);
  }

  if (!token) {
    return (
      <main className="auth-page">
        <section className="auth-card">
          <p className="eyebrow">Online social deduction</p>
          <h1>Mafia</h1>
          <p className="lead">Create a room, assign secret roles, and run live night/day rounds with protected APIs.</p>
          <div className="tabs">
            <button className={authMode === "login" ? "active" : ""} onClick={() => setAuthMode("login")}>Login</button>
            <button className={authMode === "register" ? "active" : ""} onClick={() => setAuthMode("register")}>Register</button>
          </div>
          <form className="stack" onSubmit={submitAuth}>
            {authMode === "register" && <Field label="Name" value={authForm.name} onChange={(value) => setAuthForm({ ...authForm, name: value })} />}
            <Field label="Email" type="email" value={authForm.email} onChange={(value) => setAuthForm({ ...authForm, email: value })} />
            <Field label="Password" type="password" value={authForm.password} onChange={(value) => setAuthForm({ ...authForm, password: value })} />
            <button className="primary" disabled={loading}>{loading ? "Please wait" : authMode === "login" ? "Login" : "Create account"}</button>
          </form>
          <Notice message={message} error={error} />
        </section>
      </main>
    );
  }

  return (
    <main className="app">
      <header className="topbar">
        <div>
          <p className="eyebrow">Mafia room system</p>
          <h1>{room ? `Room ${room.code}` : "Lobby"}</h1>
        </div>
        <div className="user-pill">
          <Shield size={18} />
          <span>{user?.name}</span>
          <button className="icon-button" onClick={logout} title="Logout"><LogOut size={18} /></button>
        </div>
      </header>

      <Notice message={message} error={error} />

      {!room ? (
        <section className="grid two">
          <Panel title="Create room">
            <SettingsForm settings={settings} setSettings={setSettings} />
            <button className="primary" onClick={createRoom} disabled={loading}><Crown size={18} /> Create room</button>
          </Panel>
          <Panel title="Join room">
            <form className="stack" onSubmit={joinRoom}>
              <Field label="Room code" value={joinCode} onChange={(value) => setJoinCode(value.toUpperCase())} />
              <button className="primary" disabled={loading}><DoorOpen size={18} /> Join room</button>
            </form>
          </Panel>
        </section>
      ) : (
        <section className="grid game-grid">
          <Panel title="Game state">
            <div className="state-line"><span>Phase</span><strong>{room.phase}</strong></div>
            <div className="state-line"><span>Round</span><strong>{room.roundNumber}</strong></div>
            <div className="state-line"><span>Your role</span><strong>{room.currentRole || "Hidden"}</strong></div>
            {secondsLeft !== null && <div className="timer">{secondsLeft}s</div>}
            <div className="actions">
              <button className="icon-button" onClick={() => loadRoom()} title="Refresh"><RefreshCcw size={18} /></button>
              {room.host && room.status === "LOBBY" && <button className="primary" onClick={startGame}><Play size={18} /> Start</button>}
              {room.host && room.status === "IN_PROGRESS" && <button className="primary" onClick={advance}>{room.phase === "NIGHT" ? <Sun size={18} /> : <Moon size={18} />} Advance</button>}
            </div>
          </Panel>

          {room.status === "LOBBY" && room.host && (
            <Panel title="Host settings">
              <SettingsForm settings={settings} setSettings={setSettings} />
              <button className="primary" onClick={saveSettings}>Save settings</button>
            </Panel>
          )}

          {room.status === "FINISHED" && (
            <Panel title="Result">
              <div className="winner"><Skull size={24} /> {room.winner} wins</div>
              <p>{room.winReason}</p>
            </Panel>
          )}

          {room.status === "IN_PROGRESS" && room.phase === "NIGHT" && ["MAFIA", "DOCTOR"].includes(room.currentRole) && room.currentPlayerAlive && (
            <Panel title={room.currentRole === "MAFIA" ? "Choose kill target" : "Choose protection target"}>
              <TargetSelect players={alivePlayers} value={selectedTarget} setValue={setSelectedTarget} />
              <button className="primary" onClick={submitNightAction}>{room.currentRole === "MAFIA" ? <Skull size={18} /> : <Shield size={18} />} Submit</button>
            </Panel>
          )}

          {room.status === "IN_PROGRESS" && room.phase === "DAY" && room.currentPlayerAlive && (
            <Panel title="Vote">
              <TargetSelect players={targets} value={selectedTarget} setValue={setSelectedTarget} />
              <button className="primary" onClick={submitVote}><Vote size={18} /> Confirm vote</button>
            </Panel>
          )}

          <Panel title="Players">
            <div className="players">
              {room.players.map((player) => (
                <div className={`player ${player.alive ? "" : "dead"}`} key={player.id}>
                  <div>
                    <strong>{player.name}</strong>
                    <span>{player.host ? "Host" : "Player"} {player.role ? `- ${player.role}` : ""}</span>
                  </div>
                  {room.host && room.status === "LOBBY" && !player.host && (
                    <button className="icon-button danger" onClick={() => kick(player.id)} title="Kick"><UserMinus size={18} /></button>
                  )}
                </div>
              ))}
            </div>
          </Panel>
        </section>
      )}
    </main>
  );
}

function SettingsForm({ settings, setSettings }) {
  return (
    <div className="settings">
      <NumberField label="Mafia" value={settings.mafiaCount} onChange={(value) => setSettings({ ...settings, mafiaCount: value })} />
      <NumberField label="Doctors" value={settings.doctorCount} onChange={(value) => setSettings({ ...settings, doctorCount: value })} />
      <NumberField label="Jesters" value={settings.jesterCount} onChange={(value) => setSettings({ ...settings, jesterCount: value })} />
      <NumberField label="Vote seconds" value={settings.dayVoteSeconds} onChange={(value) => setSettings({ ...settings, dayVoteSeconds: value })} />
    </div>
  );
}

function TargetSelect({ players, value, setValue }) {
  return (
    <label>
      Target
      <select value={value} onChange={(event) => setValue(event.target.value)}>
        <option value="">Select player</option>
        {players.map((player) => <option value={player.id} key={player.id}>{player.name}</option>)}
      </select>
    </label>
  );
}

function NumberField({ label, value, onChange }) {
  return <Field label={label} type="number" value={value} onChange={(next) => onChange(Number(next))} />;
}

function Field({ label, type = "text", value, onChange }) {
  return (
    <label>
      {label}
      <input type={type} value={value} onChange={(event) => onChange(event.target.value)} required />
    </label>
  );
}

function Panel({ title, children }) {
  return (
    <section className="panel">
      <h2>{title}</h2>
      <div className="stack">{children}</div>
    </section>
  );
}

function Notice({ message, error }) {
  if (!message && !error) return null;
  return <div className={`notice ${error ? "error" : "success"}`}>{error || message}</div>;
}

createRoot(document.getElementById("root")).render(<App />);

