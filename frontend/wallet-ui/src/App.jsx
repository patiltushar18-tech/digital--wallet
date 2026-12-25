import { useState } from "react";
import Login from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import Transfer from "./pages/Transfer";

export default function App() {
  const [loggedIn, setLoggedIn] = useState(!!localStorage.getItem("token"));
  const [page, setPage] = useState("dashboard");
  const [toast, setToast] = useState(null);

  const notify = (text, kind = "ok") => {
    setToast({ text, kind, id: Date.now() });
    setTimeout(() => setToast(null), 3000);
  };

  const logout = () => {
    localStorage.removeItem("token");
    setLoggedIn(false);
    setPage("dashboard");
  };

  return (
    <>
      {toast && <div key={toast.id} className={`toast ${toast.kind}`}>{toast.text}</div>}

      {!loggedIn ? (
        <Login onLogin={() => setLoggedIn(true)} />
      ) : page === "transfer" ? (
        <Transfer onBack={() => setPage("dashboard")} notify={notify} />
      ) : (
        <Dashboard onLogout={logout} onSend={() => setPage("transfer")} notify={notify} />
      )}
    </>
  );
}