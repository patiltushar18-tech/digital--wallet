import { useEffect, useRef, useState } from "react";
import api from "../api";
import QrScanner from "./QrScanner";

export default function Transfer({ onBack, notify }) {
  const [to, setTo] = useState("");
  const [amount, setAmount] = useState("");
  const [note, setNote] = useState("");
  const [nickname, setNickname] = useState("");
  const [saved, setSaved] = useState([]);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [scanning, setScanning] = useState(false);

  const keyRef = useRef(crypto.randomUUID());
  const newIntent = () => { keyRef.current = crypto.randomUUID(); };

  const load = () =>
    api.get("/beneficiaries")
      .then((r) => setSaved(r.data))
      .catch(() => setMessage("Could not load saved recipients"));

  useEffect(() => { load(); }, []);

  const pick = (id) => {
    if (String(id) !== to) { setTo(String(id)); newIntent(); }
  };

  const handleScan = (text) => {
  const match = /^wallet:pay\?to=(\d+)$/.exec(text);
  setScanning(false);
  if (!match) return setMessage("This is not a wallet QR code");
  setMessage("");
  setTo(match[1]);
  newIntent();
  };

  const save = async () => {
    setMessage("");
    try {
      await api.post("/beneficiaries", { accountId: Number(to), nickname });
      setNickname("");
      notify("Recipient saved ⭐");
      load();
    } catch (e) {
      setMessage(e.response?.data?.message || "Could not save");
    }
  };

  const remove = async (b) => {
    if (!window.confirm(`Remove ${b.nickname}?`)) return;
    try {
      await api.delete(`/beneficiaries/${b.id}`);
      load();
    } catch {
      setMessage("Could not remove");
    }
  };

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
      notify(`₹${amount} sent ✅`);
      onBack();
    } catch (e) {
      setMessage(e.response?.data?.message || "Network problem. It is safe to press Send again.");
    } finally {
      setBusy(false);
    }
  };
  const [left, setLeft] = useState(null);
    useEffect(() => { api.get("/limit").then((r) => setLeft(r.data.remaining)).catch(() => {}); }, []);
  const isSaved = saved.some((b) => String(b.accountId) === to);

  return (
    <div className="card" style={{ marginTop: 40 }}>
      <h2 className="title">➤ Send Money</h2>
      {left !== null && <span className="chip">Left today: ₹{left}</span>}
      <button className="btn ghost" onClick={() => setScanning(!scanning)}>
        {scanning ? "Close scanner" : "📷 Scan QR"}
        </button>
        {scanning && <QrScanner onScan={handleScan} />}

      {saved.length > 0 && (
        <>
          <span className="label">Saved recipients</span>
          <div className="row">
            {saved.map((b) => (
              <span key={b.id}>
                <button className={`tab ${String(b.accountId) === to ? "active" : ""}`}
                        onClick={() => pick(b.accountId)}>
                  {b.nickname} #{b.accountId}
                </button>
                <button className="tab" onClick={() => remove(b)} title="Remove">✕</button>
              </span>
            ))}
          </div>
        </>
      )}

      <input className="input" placeholder="Recipient account ID" value={to}
             onChange={(e) => { setTo(e.target.value); newIntent(); }} />

      {to && !isSaved && (
        <div className="row">
          <input className="input" style={{ flex: 2 }} placeholder="Nickname to save" value={nickname}
                 maxLength={30} onChange={(e) => setNickname(e.target.value)} />
          <button className="btn ghost" disabled={!nickname.trim()} onClick={save}>⭐ Save</button>
        </div>
      )}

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