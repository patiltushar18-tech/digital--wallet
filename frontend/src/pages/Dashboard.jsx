import { useEffect, useState } from "react";
import api from "../api";

export default function Dashboard({ onLogout }) {
  const [wallet, setWallet] = useState(null);
  const [error, setError] = useState("");

  const load = () =>
    api.get("/wallet")
      .then((r) => setWallet(r.data))
      .catch(() => setError("Session expired. Please login again."));

  useEffect(() => { load(); }, []);

  const topUp = async () => {
    await api.post("/topup?amount=500");
    load();
  };

  if (error) return <p>{error} <button onClick={onLogout}>Back to login</button></p>;
  if (!wallet) return <p>Loading...</p>;

  return (
    <div style={{ maxWidth: 360, margin: "60px auto", display: "grid", gap: 10 }}>
      <h2>My Wallet</h2>
      <h1>₹{wallet.balance}</h1>
      <p>Account ID: <b>{wallet.id}</b> (share this to receive money)</p>
      <button onClick={topUp}>Add ₹500 (demo)</button>
      <button onClick={onLogout}>Logout</button>
    </div>
  );
}