FROM denoland/deno:2.9.10@sha256:1a0ab94dea00a082299e85063c19ffb821ab797f3c5f7539212a866bb1ebe34c
WORKDIR /app
COPY supabase/functions/_shared/ ./supabase/functions/_shared/
COPY google-cloud/server.ts ./google-cloud/server.ts
USER deno
ENTRYPOINT ["deno", "run", "--no-prompt", "--allow-env=PORT,LAB_ACCESS_TOKEN,TINYFISH_API_KEY,TINYFISH_AGENT_MAX_CANDIDATES", "--allow-net=0.0.0.0,api.search.tinyfish.ai:443,agent.tinyfish.ai:443", "google-cloud/server.ts"]
