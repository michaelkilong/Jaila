// Vercel function: receives a report from the app and emails it to you.
// Environment variables (set in Vercel, never in the app): RESEND_API_KEY, REPORT_TO
const hits = new Map(); // best-effort rate limit per warm instance

const clip = (v, n) => String(v ?? "").slice(0, n);

export default async function handler(req, res) {
  if (req.method !== "POST") return res.status(405).json({ ok: false });

  const ip = clip(req.headers["x-forwarded-for"], 100).split(",")[0];
  const now = Date.now();
  const recent = (hits.get(ip) || []).filter((t) => now - t < 3600_000);
  if (recent.length >= 5) return res.status(429).json({ ok: false });
  hits.set(ip, [...recent, now]);

  const body = typeof req.body === "object" && req.body ? req.body : {};
  const kind = body.kind === "Bug" ? "Bug" : "Feedback";
  const text = [clip(body.message, 3000), "--- device ---", clip(body.info, 1000), "--- crash ---", clip(body.crash, 6000)].join("\n\n");

  const r = await fetch("https://api.resend.com/emails", {
    method: "POST",
    headers: { Authorization: `Bearer ${process.env.RESEND_API_KEY}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      from: "Jaila reports <onboarding@resend.dev>",
      to: process.env.REPORT_TO,
      subject: `Jaila ${kind}`,
      text,
    }),
  });
  return res.status(r.ok ? 200 : 502).json({ ok: r.ok });
}
