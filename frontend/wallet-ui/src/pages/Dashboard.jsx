import { useEffect, useRef, useState } from "react";
import api from "../api";
import MyQr from "./MyQr";

const money = (v) =>
  Number(v).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

// Animates a number from its previous value to the new one
function useCountUp(target, ms = 800) {
  const [value, setValue] = useState(0);
  const prev = useRef(0);
  useEffect(() => {
    const from = prev.current;
    const to = Number(target);
    const t0 = performance.now();
    let raf;
    const tick = (t) => {
      const p = Math.min((t - t0) / ms, 1);
      const eased = 1 - Math.pow(1 - p, 3);
      setValue(from + (to - from) * eased);
      if (p < 1) raf = requestAnimationFrame(tick);
      else prev.current = to;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target, ms]);
  return value;
}

// Reads the email from the login token
function emailFromToken() {
  try {
    const part = localStorage.getItem("token").split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    return JSON.parse(atob(part)).email;
  } catch {
    return "";
  }
}

function describe(r) {
  if (r.type === "TOPUP") return { icon: "💰", title: "Wallet top-up" };
  return r.direction === "CREDIT"
    ? { icon: "⬇️", title: `Received from #${r.counterpartyAccountId}` }
    : { icon: "⬆️", title: `Sent to #${r.counterpartyAccountId}` };
}

export default function Dashboard({ onLogout, onSend, notify }) {
  const [wallet, setWallet] = useState(null);
  const [rows, setRows] = useState([]);
  const [filter, setFilter] = useState("all");
  const [error, setError] = useState("");

  const animated = useCountUp(wallet ? wallet.balance : 0);
  const email = emailFromToken();
  const name = email.split("@")[0] || "there";

  const load = () =>
    Promise.all([api.get("/wallet"), api.get("/transactions")])
      .then(([w, t]) => {
        setWallet(w.data);
        setRows(t.data.content);
      })
      .catch(() => setError("Could not load your wallet."));

  useEffect(() => { load(); }, []);

  const topUp = async () => {
    try {
      await api.post("/topup?amount=500");
      notify("₹500 added to your wallet 💰");
      load();
    } catch {
      notify("Top-up failed", "err");
    }
  };

  const refund = async (transactionId) => {
    if (!window.confirm("Refund this payment to the sender?")) return;
    try {
      await api.post(`/transactions/${transactionId}/refund`);
      notify("Payment refunded ↩️");
      load();
    } catch (e) {
      notify(e.response?.data?.message || "Refund failed", "err");
    }
  };

  const copyId = () => {
    navigator.clipboard.writeText(String(wallet.id));
    notify("Account ID copied 📋");
  };

  if (error)
    return (
      <div className="card">
        <p className="error">{error}</p>
        <button className="btn" onClick={onLogout}>Back to login</button>
      </div>
    );
  if (!wallet) return <div className="spinner" />;

  const moneyIn = rows.filter((r) => r.direction === "CREDIT").reduce((s, r) => s + Number(r.amount), 0);
  const moneyOut = rows.filter((r) => r.direction === "DEBIT").reduce((s, r) => s + Number(r.amount), 0);
  const visible = rows.filter(
    (r) => filter === "all" || (filter === "in" ? r.direction === "CREDIT" : r.direction === "DEBIT")
  );

  return (
    <div className="card">
      <div className="top">
        <div>
          <span className="label">Welcome back</span>
          <div className="hello">Hi, {name} 👋</div>
        </div>
        <div className="avatar">{name[0] || "?"}</div>
      </div>

      <span className="label">Total balance</span>
      <div className="balance">₹{money(animated)}</div>
      <button className="chip click" onClick={copyId} title="Click to copy">
        Account ID: <b>{wallet.id}</b> &nbsp;📋
      </button>
      <MyQr accountId={wallet.id} />
      <div className="stats">
        <div className="stat in"><small>Money in (recent)</small><b>+₹{money(moneyIn)}</b></div>
        <div className="stat out"><small>Money out (recent)</small><b>-₹{money(moneyOut)}</b></div>
      </div>

      <div className="row">
        <button className="btn" onClick={onSend}>➤ Send money</button>
        <button className="btn green" onClick={topUp}>＋ Add ₹500</button>
        <button className="btn ghost" onClick={onLogout}>Logout</button>
      </div>

      <h3 style={{ marginTop: 10 }}>Recent activity</h3>
      <div className="tabs">
        {[["all", "All"], ["in", "Received"], ["out", "Sent"]].map(([k, label]) => (
          <button key={k} className={`tab ${filter === k ? "active" : ""}`} onClick={() => setFilter(k)}>
            {label}
          </button>
        ))}
      </div>

      <div className="history">
        {visible.length === 0 && <p style={{ opacity: 0.6 }}>Nothing here yet.</p>}
        {visible.map((r, i) => {
          const incoming = r.direction === "CREDIT";
          const d = describe(r);
          const note = r.description && !["Transfer", "Top-up"].includes(r.description) ? r.description : null;
          return (
            <div className="tx" key={r.id} style={{ animationDelay: `${i * 0.05}s` }}>
              <div className="tx-left">
                <div className={`tx-icon ${incoming ? "in" : "out"}`}>{d.icon}</div>
                <div>
                  <div className="tx-title">{d.title}</div>
                  <small>
                    {new Date(r.createdAt).toLocaleString()}
                    {note ? ` · “${note}”` : ""}
                  </small>
                </div>
              </div>
              <div style={{ textAlign: "right" }}>
                <div className={`amt ${incoming ? "in" : "out"}`}>
                  {incoming ? "+" : "-"}₹{money(r.amount)}
                </div>
                <small>Balance ₹{money(r.balanceAfter)}</small>
                {r.type === "TRANSFER" && incoming && !r.refunded && (
                  <button className="tab" style={{ marginTop: 6 }} onClick={() => refund(r.transactionId)}>
                    ↩ Refund
                  </button>
                )}
                {r.type === "TRANSFER" && r.refunded && (
                  <small style={{ color: "#f0abfc" }}>Refunded</small>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}