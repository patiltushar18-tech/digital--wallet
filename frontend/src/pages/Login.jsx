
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
    <div style={{ maxWidth: 320, margin: "60px auto", display: "grid", gap: 10 }}>
      <h2>Digital Wallet</h2>
      <input
        placeholder="Email"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
      />
      <input
        type="password"
        placeholder="Password (8+ characters)"
        value={password}
        onChange={(e) => setPassword(e.target.value)}
      />
      <button onClick={() => submit("register")}>Register</button>
      <button onClick={() => submit("login")}>Login</button>
      <p style={{ color: "red" }}>{message}</p>
    </div>
  );
}