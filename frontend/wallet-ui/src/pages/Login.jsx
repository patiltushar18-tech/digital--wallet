import { useState } from "react";
import api from "../api";

export default function Login({ onLogin }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");

  const submit = async (mode) => {
    setMessage("");
    try {
      const res = await api.post(`/auth/${mode}`, { email, password });
      localStorage.setItem("token", res.data.token);
      onLogin();
    } catch (e) {
      setMessage(e.response?.data?.message || "Failed. Is the backend running?");
    }
  };

  return (
    <div className="card" style={{ marginTop: 60 }}>
      <h2 className="title">💳 Digital Wallet</h2>
      <p className="sub">Secure payments with a double-entry ledger</p>
      <input className="input" placeholder="Email" value={email}
             onChange={(e) => setEmail(e.target.value)} />
      <input className="input" type="password" placeholder="Password (8+ characters)"
             value={password} onChange={(e) => setPassword(e.target.value)} />
      <div className="row">
        <button className="btn" onClick={() => submit("login")}>Login</button>
        <button className="btn ghost" onClick={() => submit("register")}>Register</button>
      </div>
      <p className="error">{message}</p>
    </div>
  );
}