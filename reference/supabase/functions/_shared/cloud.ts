import { searchProducts } from "./search-products.ts";

// One temporary token per private classroom project. Never use the TinyFish key here.
export function handleCloud(request: Request): Promise<Response> | Response {
  const token = Deno.env.get("LAB_ACCESS_TOKEN");
  if (!token || !/^[a-f0-9]{32}$/.test(token) || token === Deno.env.get("TINYFISH_API_KEY")) {
    return Response.json({ error: "Falta configurar el acceso al laboratorio." }, { status: 503 });
  }
  if (request.headers.get("X-Lab-Token") !== token) {
    return Response.json({ error: "Código incorrecto. Cierra la app y vuelve a entrar." }, { status: 401 });
  }
  return searchProducts(request);
}
