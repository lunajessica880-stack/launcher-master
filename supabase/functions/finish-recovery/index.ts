// Cambia la contraseña solo si la dueña o el dueño aprobó la solicitud. Cada aprobación sirve una vez.
import { createClient } from "npm:@supabase/supabase-js@2.57.4";

const reply = (status: number, code: string) =>
  new Response(JSON.stringify({ code }), { status, headers: { "Content-Type": "application/json" } });

Deno.serve(async (request) => {
  if (request.method !== "POST") return reply(405, "method");
  const token = (request.headers.get("Authorization") ?? "").replace(/^Bearer /, "");
  const admin = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  // Quién es lo dice el servidor a partir del token, nunca el cuerpo de la petición
  const { data: who } = await admin.auth.getUser(token);
  if (!who?.user) return reply(401, "no_session");

  const body = await request.json().catch(() => null);
  const password = body?.password;
  if (typeof password !== "string" || password.length < 10 || new TextEncoder().encode(password).length > 72) {
    return reply(400, "weak_password");
  }

  const { data: lost, error } = await admin.rpc("use_recovery", { p_user: who.user.id });
  if (error) return reply(500, "server");
  if (lost === null) return reply(403, "not_approved");

  const changed = await admin.auth.admin.updateUserById(who.user.id, { password });
  if (changed.error) return reply(500, "server");

  if (lost) {
    const { data } = await admin.auth.admin.mfa.listFactors({ userId: who.user.id });
    for (const factor of data?.factors ?? []) {
      const removed = await admin.auth.admin.mfa.deleteFactor({ userId: who.user.id, id: factor.id });
      if (removed.error) return reply(500, "two_step");
    }
  }
  // Cierra las sesiones en todos los celulares, por si alguien más había entrado
  await admin.auth.admin.signOut(token, "global");
  return reply(200, "ok");
});
