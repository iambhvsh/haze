import { Hono } from "hono";
import type { Env } from "./env";

const app = new Hono<{ Bindings: Env }>();

app.get("/health", (c) => {
  return c.json({ ok: true, service: "haze-cloud" });
});

app.notFound((c) => {
  return c.json({ ok: false, error: "Not found" }, 404);
});

app.onError((err, c) => {
  console.error(JSON.stringify({ level: "error", message: err.message, path: c.req.path }));
  return c.json({ ok: false, error: "Internal server error" }, 500);
});

export default app;
