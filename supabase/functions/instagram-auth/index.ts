// Instagram Login for Gridline.
//
// 1. App opens Instagram's authorize page with state=<uuid>.<platform> and this callback
//    (InstaApi.loginUrl). Builds before 1.2.13 open /instagram-auth/login?state=<uuid> instead.
// 2. Instagram → /instagram-auth/callback?code&state → long-lived token stored under the uuid,
//    then the Android and iOS apps get sent back to the app (see RETURN_URLS)
// 3. App polls  /instagram-auth/token?state=<uuid>&gridline_id=<uuid or empty>
//    → gets the token and the account's Gridline ID once, row is deleted
// 4. App signs in to Supabase anonymously and calls POST /instagram-auth/link with that session and
//    its Instagram token → its sign-in gets the account's Gridline ID, which the access rules check
//
// Slides shares the grid but ships without Supabase's public key: it gets the key from
// POST /instagram-auth/key with its Instagram token, then goes on with step 4.
//
// The app secret only lives here; the app itself never needs it.

import { createClient } from "npm:@supabase/supabase-js@2.49.4";

const APP_ID = Deno.env.get("INSTAGRAM_APP_ID")!;
const APP_SECRET = Deno.env.get("INSTAGRAM_APP_SECRET")!;
const FUNCTION_URL = `${Deno.env.get("SUPABASE_URL")}/functions/v1/instagram-auth`;
const CALLBACK_URL = `${FUNCTION_URL}/callback`;
// Where the login ends for the platform in the state: back in the app, which closes the Custom Tab
// (Android) or the login sheet (iOS). Without a platform (desktop, older builds) the page stays.
const RETURN_URLS = new Map([
  [
    "android",
    "intent://login#Intent;scheme=gridline;package=com.yannickpulver.gridline;" +
    `S.browser_fallback_url=${encodeURIComponent(`${FUNCTION_URL}/done`)};end`,
  ],
  ["ios", "gridline://login"],
]);
const LOGGED_IN = "Logged in with Instagram. You can go back to Gridline now.";
const LOGIN_TTL_MINUTES = 10;

const db = createClient(
  Deno.env.get("SUPABASE_URL")!,
  Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
);

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

Deno.serve(async (req) => {
  const url = new URL(req.url);
  if (url.pathname.endsWith("/link")) return link(req);
  if (url.pathname.endsWith("/key")) return key(req);
  if (url.pathname.endsWith("/done")) return text(LOGGED_IN);

  const [state, platform] = (url.searchParams.get("state") ?? "").split(".");
  if (!UUID.test(state)) return text("Invalid state", 400);

  if (url.pathname.endsWith("/login")) return login(state);
  if (url.pathname.endsWith("/callback")) return callback(state, url.searchParams, RETURN_URLS.get(platform));
  if (url.pathname.endsWith("/token")) return token(state, url.searchParams.get("gridline_id"));
  return text("Not found", 404);
});

function login(state: string) {
  const authorize = new URL("https://www.instagram.com/oauth/authorize");
  authorize.searchParams.set("client_id", APP_ID);
  authorize.searchParams.set("redirect_uri", CALLBACK_URL);
  authorize.searchParams.set("response_type", "code");
  authorize.searchParams.set("scope", "instagram_business_basic");
  authorize.searchParams.set("enable_fb_login", "false");
  authorize.searchParams.set("state", state);
  return Response.redirect(authorize.toString(), 302);
}

async function callback(state: string, params: URLSearchParams, returnUrl: string | undefined) {
  const code = params.get("code");
  if (!code) return text(`Instagram login cancelled: ${params.get("error_description") ?? "no code"}`, 400);

  const shortLived = await fetch("https://api.instagram.com/oauth/access_token", {
    method: "POST",
    body: new URLSearchParams({
      client_id: APP_ID,
      client_secret: APP_SECRET,
      grant_type: "authorization_code",
      redirect_uri: CALLBACK_URL,
      code: code.replace(/#_$/, ""),
    }),
  }).then((r) => r.json());
  // The docs wrap the response in `data`; accept the flat shape as well
  const shortToken = (shortLived.data?.[0] ?? shortLived).access_token;
  if (!shortToken) {
    console.error("Code exchange failed", shortLived);
    return text("Instagram login failed. Please try again in Gridline.", 502);
  }

  const exchange = new URL("https://graph.instagram.com/access_token");
  exchange.searchParams.set("grant_type", "ig_exchange_token");
  exchange.searchParams.set("client_secret", APP_SECRET);
  exchange.searchParams.set("access_token", shortToken);
  const longLived = await fetch(exchange).then((r) => r.json());
  if (!longLived.access_token) {
    console.error("Long-lived exchange failed", longLived);
    return text("Instagram login failed. Please try again in Gridline.", 502);
  }

  const me = await fetch(
    `https://graph.instagram.com/me?fields=user_id&access_token=${longLived.access_token}`,
  ).then((r) => r.json());
  if (!me.user_id) {
    console.error("Fetching the Instagram user failed", me);
    return text("Instagram login failed. Please try again in Gridline.", 502);
  }

  const { error } = await db.from("instagram_logins").upsert({
    state,
    access_token: longLived.access_token,
    expires_in: longLived.expires_in,
    instagram_user_id: String(me.user_id),
  });
  if (error) {
    console.error("Storing token failed", error);
    return text("Instagram login failed. Please try again in Gridline.", 500);
  }

  return returnUrl ? Response.redirect(returnUrl, 302) : text(LOGGED_IN);
}

async function token(state: string, deviceGridlineId: string | null) {
  const cutoff = new Date(Date.now() - LOGIN_TTL_MINUTES * 60_000).toISOString();
  await db.from("instagram_logins").delete().lt("created_at", cutoff);

  const { data } = await db.from("instagram_logins")
    .select("access_token, expires_in, instagram_user_id")
    .eq("state", state)
    .maybeSingle();
  if (!data) return text("Pending", 404);

  const login = { access_token: data.access_token, expires_in: data.expires_in };
  // Builds from before Gridline IDs were linked to accounts don't send gridline_id. Linking for them
  // would give the account a fresh ID before the device holding its planned grid logs in.
  if (deviceGridlineId === null) {
    await db.from("instagram_logins").delete().eq("state", state);
    return Response.json(login);
  }

  const gridlineId = await gridlineIdFor(data.instagram_user_id, deviceGridlineId);
  if (!gridlineId) return text("Instagram login failed. Please try again in Gridline.", 500);

  await db.from("instagram_logins").delete().eq("state", state);
  return Response.json({ ...login, gridline_id: gridlineId });
}

// The first device to log in brings its Gridline ID (and with it the grid planned before the
// Instagram Login), every later login of the account gets that same ID.
async function gridlineIdFor(instagramUserId: string, deviceGridlineId: string | null) {
  const existing = await storedGridlineId(instagramUserId);
  if (existing) return existing;

  const candidates = [deviceGridlineId, crypto.randomUUID()].filter((id) => id && UUID.test(id));
  for (const gridlineId of candidates) {
    // Fails when another account already uses the device's ID, then a fresh one is taken
    const { error } = await db.from("instagram_accounts")
      .insert({ instagram_user_id: instagramUserId, gridline_id: gridlineId });
    if (!error) return gridlineId;
  }
  // Another device of the account logged in at the same time
  return await storedGridlineId(instagramUserId);
}

async function storedGridlineId(instagramUserId: string): Promise<string | null> {
  const { data } = await db.from("instagram_accounts")
    .select("gridline_id")
    .eq("instagram_user_id", instagramUserId)
    .maybeSingle();
  return data?.gridline_id ?? null;
}

// Proves the device belongs to the Instagram account: its token must work and the account must have
// a Gridline ID. The device's anonymous sign-in then may read and change that grid.
async function link(req: Request) {
  if (req.method !== "POST") return text("Method not allowed", 405);
  const jwt = req.headers.get("Authorization")?.replace(/^Bearer /, "") ?? "";
  const { data: auth } = await db.auth.getUser(jwt);
  if (!auth.user) return text("Not signed in", 401);

  const gridlineId = await provenGridlineId(req);
  if (gridlineId instanceof Response) return gridlineId;

  const { error } = await db.from("gridline_devices")
    .upsert({ auth_user_id: auth.user.id, gridline_id: gridlineId });
  if (error) {
    console.error("Linking device failed", error);
    return text("Linking failed", 500);
  }
  return Response.json({ gridline_id: gridlineId });
}

// Supabase's public key, for accounts that use Gridline.
async function key(req: Request) {
  if (req.method !== "POST") return text("Method not allowed", 405);
  const gridlineId = await provenGridlineId(req);
  if (gridlineId instanceof Response) return gridlineId;
  return Response.json({ key: Deno.env.get("SUPABASE_ANON_KEY") });
}

// The Gridline ID of the account whose Instagram token is in the request, or the response that says why not.
async function provenGridlineId(req: Request): Promise<string | Response> {
  const { access_token: accessToken } = await req.json().catch(() => ({}));
  if (typeof accessToken !== "string") return text("Missing access_token", 400);
  const me = await fetch(
    `https://graph.instagram.com/me?fields=user_id&access_token=${encodeURIComponent(accessToken)}`,
  ).then((r) => r.json());
  if (!me.user_id) return text("Instagram token not valid", 401);

  return await storedGridlineId(String(me.user_id)) ?? text("Account has no Gridline ID yet", 404);
}

function text(body: string, status = 200) {
  return new Response(body, { status, headers: { "Content-Type": "text/plain; charset=utf-8" } });
}
