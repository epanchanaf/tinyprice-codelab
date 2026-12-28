import { searchProducts } from "../_shared/search-products.ts";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "content-type",
  "Content-Type": "application/json; charset=utf-8",
};

function response(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: corsHeaders });
}

Deno.serve(async (request) => {
  const url = new URL(request.url);

  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  if (url.pathname === "/health") {
    return response({ service: "tinyprice-edge", status: "ok" });
  }

  if (url.pathname === "/search-products") {
    return searchProducts(request);
  }

  return response({ error: "Ruta no encontrada." }, 404);
});
