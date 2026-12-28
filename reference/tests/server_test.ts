import { handleCloud } from "../supabase/functions/_shared/cloud.ts";
import { searchProducts } from "../supabase/functions/_shared/search-products.ts";

function check(ok: boolean, message: string) {
  if (!ok) throw new Error(message);
}

function request(query: string, token = "") {
  return new Request("https://example.org/search-products", {
    method: "POST",
    headers: { "X-Lab-Token": token },
    body: JSON.stringify({ query }),
  });
}

Deno.test("Local y nube rechazan solicitudes inválidas antes de usar créditos", async () => {
  const token = "a".repeat(32);
  Deno.env.delete("TINYFISH_API_KEY");
  Deno.env.delete("LAB_ACCESS_TOKEN");
  check((await handleCloud(request("Switch"))).status === 503, "Sin código configurado");
  Deno.env.set("LAB_ACCESS_TOKEN", token);
  check((await handleCloud(request("Switch"))).status === 401, "Sin autorización");
  check((await handleCloud(request("x", token))).status === 400, "Consulta breve");
  check((await searchProducts(request("Switch"))).status === 503, "Sin clave de TinyFish");
});

Deno.test("Search y Agent descartan accesorios y ordenan precios en ambas rutas", async () => {
  const token = "b".repeat(32);
  Deno.env.set("TINYFISH_API_KEY", "simulated");
  Deno.env.set("LAB_ACCESS_TOKEN", token);
  Deno.env.set("TINYFISH_AGENT_MAX_CANDIDATES", "3");
  const originalFetch = globalThis.fetch;
  let calls = 0;
  globalThis.fetch = async (input, init) => {
    const url = new URL(String(input));
    if (url.hostname === "api.search.tinyfish.ai") {
      return Response.json({ results: [340, 18, 329, 99].map((price) => ({
        title: "Producto", url: "https://example.org/" + price,
      })) });
    }
    check(url.hostname === "agent.tinyfish.ai", "Destino inesperado");
    calls++;
    const amount = Number(new URL(JSON.parse(String(init?.body)).url).pathname.slice(1));
    return Response.json({ status: "COMPLETED", result: {
      matchesQuery: amount !== 18,
      productName: "Nintendo Switch OLED",
      price: { amount, currency: "USD" },
      availability: "IN_STOCK",
    } });
  };
  try {
    for (const handler of [searchProducts, handleCloud]) {
      const response = await handler(request("Nintendo Switch OLED", token));
      const { offers, verification } = await response.json();
      check(response.ok && verification.rejected === 1, "Filtro de accesorios");
      check(offers.length === 2 && offers[0].price.amount === 329, "Orden y límite");
      check(offers[0].isBestValue && !offers[1].isBestValue, "Mejor precio");
    }
    check(calls === 6, "Tres verificaciones por búsqueda");
  } finally {
    globalThis.fetch = originalFetch;
  }
});
