import express from "express";
import multer from "multer";
import { GoogleGenAI } from "@google/genai";

const app = express();
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 10 * 1024 * 1024 }
});
const port = process.env.PORT || 3000;
const apiKey = process.env.GEMINI_API_KEY;

if (!apiKey) console.warn("WARNING: GEMINI_API_KEY belum diatur.");
const ai = apiKey ? new GoogleGenAI({ apiKey }) : null;

app.get("/health", (_req, res) =>
  res.json({ ok: true, service: "Triple Hook AI Gemini backend" })
);

app.post("/generate", upload.single("image"), async (req, res) => {
  try {
    if (!ai) return res.status(503).json({ error: "GEMINI_API_KEY belum dikonfigurasi di server." });
    if (!req.file) return res.status(400).json({ error: "Gambar produk wajib diunggah." });

    const description = String(req.body.description || "").trim();
    if (!description) return res.status(400).json({ error: "Deskripsi produk wajib diisi." });

    const allowed = ["image/jpeg", "image/png", "image/webp"];
    if (!allowed.includes(req.file.mimetype)) {
      return res.status(400).json({ error: "Format gambar harus JPG, PNG, atau WEBP." });
    }

    const instructions = `Kamu adalah creative director iklan produk dan prompt engineer untuk AI image generator.
Analisis foto dan deskripsi produk. Produk bisa berasal dari kategori apa pun: fashion, kecantikan, makanan, elektronik, otomotif, rumah tangga, perlengkapan bayi, alat, dan lainnya.

Buat TEPAT TIGA prompt gambar iklan yang berbeda dalam Bahasa Indonesia:

HOOK 1 — NYINYIR:
Sindiran ringan atau humor yang sopan, tajam, dan menghentikan scroll. Relevan dengan produk dan calon pembeli.

HOOK 2 — MASALAH:
Visual yang menunjukkan masalah atau kebutuhan calon pembeli yang benar-benar relevan dengan produk.

HOOK 3 — SOLUSI:
Visual yang menonjolkan solusi dan keunggulan yang memang didukung oleh foto dan deskripsi.

Setiap prompt harus siap ditempel ke AI image generator. Jelaskan adegan, komposisi, latar, pencahayaan, penempatan produk, mood, dan headline singkat yang cocok.
Pertahankan identitas visual produk dari foto: bentuk, warna, desain, logo, kemasan, jumlah bagian, dan detail yang terlihat. Jangan mengubah produk.
Jangan mengarang spesifikasi, bahan, manfaat, harga, diskon, sertifikasi, atau klaim medis. Jika detail tidak diketahui, jangan mengada-ada.
Buat masing-masing konsep benar-benar berbeda. Gunakan headline Bahasa Indonesia yang singkat dan mudah dibaca.
Format keluaran: tiga bagian berjudul HOOK 1 — NYINYIR, HOOK 2 — MASALAH, HOOK 3 — SOLUSI. Pisahkan dengan garis. Jangan beri pengantar atau penutup.`;

    const imageBase64 = req.file.buffer.toString("base64");
    const response = await ai.models.generateContent({
      model: process.env.GEMINI_MODEL || "gemini-2.5-flash",
      contents: [{
        role: "user",
        parts: [
          { text: `${instructions}\n\nDESKRIPSI PRODUK:\n${description}` },
          { inlineData: { mimeType: req.file.mimetype, data: imageBase64 } }
        ]
      }]
    });

    res.json({ prompts: response.text || "Gemini tidak menghasilkan teks. Silakan coba lagi." });
  } catch (err) {
    console.error("Gemini generate error:", err?.message || err);
    res.status(500).json({ error: "Gagal memproses permintaan Gemini. Periksa API key, kuota, model, dan koneksi backend." });
  }
});

app.listen(port, () => console.log(`Triple Hook Gemini backend listening on ${port}`));
