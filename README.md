# SERVER AI 11 — Public Edition

Static web app using Supabase Authentication, a protected Supabase Edge Function for Gemini requests, and per-user cloud chat history.

## Deployment

1. Upload `index.html` to the root of the public GitHub repository.
2. In Supabase Authentication settings, enable Email provider and configure the site URL / redirect URLs for the GitHub Pages URL.
3. Keep `GEMINI_API_KEY` only in Supabase Edge Function secrets. Never put it in this repository or browser code.
4. Enable GitHub Pages from Settings → Pages → Deploy from a branch → `main` / root.

## Notes

- Browser code contains only the Supabase publishable key, which is designed for client use; database access must remain protected by RLS.
- Gemini requests require a signed-in user and are proxied by `server-ai-gemini`.
- Add per-user rate limits / quotas before sharing widely; all users consume the project owner's Gemini quota.
- The existing interface is preserved; an authentication gate is added before the app loads.
