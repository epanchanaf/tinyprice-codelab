import { handleCloud } from "../supabase/functions/_shared/cloud.ts";

export function handleRun(request: Request): Response | Promise<Response> {
  const path = new URL(request.url).pathname;
  if (path === "/health" && request.method === "GET") {
    return Response.json({ status: "ok" });
  }
  if (path !== "/search-products") {
    return Response.json({ error: "Ruta desconocida." }, { status: 404 });
  }
  return handleCloud(request);
}

if (import.meta.main) {
  Deno.serve({
    hostname: "0.0.0.0",
    port: Number(Deno.env.get("PORT") ?? "8080"),
  }, handleRun);
}
