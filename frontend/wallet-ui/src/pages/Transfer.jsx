import { useRef, useState } from "react";
import api from "../api";

export default function Transfer({ onBack, notify }) {
  const [to, setTo] = useState("");
  const [amount, setAmount] = useState("");
  const [note, setNote] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  // One key per "intent". It stays the same across retries.
  const keyRef = useRef(crypto.randomUUID());
  const newIntent = () => { keyRef.current = crypto.randomUUID(); };

  const send = async () => {
    setBusy(true);
    setMessage("");
    try {
      await api.post(
        "/transfers",
        { toAccountId: Number(to), amount: Number(amount), description: note.trim() || "Transfer" },
        { headers: { "Idempotency-Key": keyRef.current } }
      );
      newIntent();
      notify(`₹${amount} sent to account ${to} ✅`);
      onBack();
    } catch (e) {
      // keep the SAME key: a retry can never pay twice
      setMessage(e.response?.data?.message || "Network problem. It is safe to press Send again.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="card" style={{ marginTop: 40 }}>
      <h2 className="title">➤ Send Money</h2>
      <p className="sub">Safe to retry: duplicate payments are blocked</p>

      <input className="input" placeholder="Recipient account ID" value={to}
             onChange={(e) => { setTo(e.target.value); newIntent(); }} />
      <input className="input" placeholder="Amount (₹)" value={amount}
             onChange={(e) => { setAmount(e.target.value); newIntent(); }} />

      <div className="quick">
        {[100, 500, 1000].map((v) => (
          <button key={v} className="tab" onClick={() => { setAmount(String(v)); newIntent(); }}>
            ₹{v}
          </button>
        ))}
      </div>

      <input className="input" placeholder="Note (optional)" value={note} maxLength={60}
             onChange={(e) => { setNote(e.target.value); newIntent(); }} />

      <div className="row">
        <button className="btn" disabled={busy || !to || !amount} onClick={send}>
          {busy ? "Sending..." : "Send"}
        </button>
        <button className="btn ghost" onClick={onBack}>Cancel</button>
      </div>
      <p className="error">{message}</p>
    </div>
  );
}