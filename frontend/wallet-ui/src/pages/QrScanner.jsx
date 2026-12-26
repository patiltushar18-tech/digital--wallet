import { useEffect } from "react";
import { Html5QrcodeScanner } from "html5-qrcode";

export default function QrScanner({ onScan }) {
  useEffect(() => {
    let scanner;
    // the short delay stops React StrictMode from drawing the scanner twice
    const timer = setTimeout(() => {
      scanner = new Html5QrcodeScanner("qr-reader", { fps: 10, qrbox: 220 }, false);
      scanner.render(onScan, () => {});
    }, 100);

    return () => {
      clearTimeout(timer);
      scanner?.clear().catch(() => {});
    };
  }, []);

  return <div id="qr-reader" style={{ background: "#fff", color: "#000", borderRadius: 12 }} />;
}