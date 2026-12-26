import { useRef, useState } from "react";
import { QRCodeCanvas } from "qrcode.react";

export default function MyQr({ accountId }) {
  const [open, setOpen] = useState(false);
  const box = useRef(null);

  const download = () => {
    const link = document.createElement("a");
    link.href = box.current.querySelector("canvas").toDataURL("image/png");
    link.download = `wallet-qr-${accountId}.png`;
    link.click();
  };

  return (
    <>
      <button className="btn ghost" onClick={() => setOpen(!open)}>
        {open ? "Hide my QR" : "Show my QR"}
      </button>
      {open && (
        <div style={{ display: "grid", justifyItems: "center", gap: 10 }}>
          <div ref={box} style={{ background: "#fff", padding: 8, borderRadius: 12 }}>
            <QRCodeCanvas value={`wallet:pay?to=${accountId}`} size={200} marginSize={3} />
          </div>
          <button className="tab" onClick={download}>⬇ Download</button>
        </div>
      )}
    </>
  );
}