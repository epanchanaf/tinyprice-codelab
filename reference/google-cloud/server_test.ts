import { handleRun } from "./server.ts";

Deno.test("Cloud Run comprueba ruta, acceso y consulta sin llamadas externas", async () => {
  const code = "a".repeat(32);
  const base = "https://tinyprice-lab-123456789012.us-central1.run.app";
  Deno.env.set("LAB_ACCESS_TOKEN", code);
  Deno.env.delete("TINYFISH_API_KEY");

  async function expect(request: Request, status: number) {
    const response = await handleRun(request);
    if (response.status !== status) {
      throw new Error("HTTP " + response.status + " en " + request.url);
    }
  }

  await expect(new Request(base + "/health"), 200);
  await expect(new Request(base + "/otra-ruta"), 404);
  const url = base + "/search-products";
  const headers = { "X-Lab-Token": code };
  await expect(new Request(url, { method: "POST" }), 401);
  await expect(new Request(url, { headers }), 405);
  await expect(new Request(url, { method: "POST", headers, body: '{"query":"x"}' }), 400);
  await expect(new Request(url, { method: "POST", headers, body: '{"query":"Switch"}' }), 503);
});
