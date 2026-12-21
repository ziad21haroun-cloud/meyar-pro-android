const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

type LicenseRow = {
  device_id: string;
  status: string;
  trial_used: number;
  trial_limit: number;
  valid_until: string | null;
  offline_valid_until: string;
};

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: corsHeaders });
}

function toBase64(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary);
}

function canonicalLicense(license: LicenseRow): string {
  return [
    license.device_id,
    license.status,
    String(license.trial_used),
    String(license.trial_limit),
    license.valid_until ?? "",
    license.offline_valid_until,
  ].join("|");
}

Deno.serve(async (request: Request): Promise<Response> => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return jsonResponse({ error: "Method not allowed" }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL")?.replace(/\/+$/, "");
  const anonKey = Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? Deno.env.get("SUPABASE_ANON_KEY");
  const privateJwkValue = Deno.env.get("LICENSE_PRIVATE_JWK");
  if (!supabaseUrl || !anonKey || !privateJwkValue) {
    console.error("Activation function is missing required server secrets.");
    return jsonResponse({ error: "Activation service is not configured." }, 500);
  }

  const authorization = request.headers.get("authorization");
  const accessToken = authorization?.match(/^Bearer\s+(.+)$/i)?.[1];
  if (!accessToken) return jsonResponse({ error: "Sign in before requesting activation." }, 401);

  try {
    const userResponse = await fetch(`${supabaseUrl}/auth/v1/user`, {
      headers: { apikey: anonKey, Authorization: `Bearer ${accessToken}` },
    });
    if (!userResponse.ok) return jsonResponse({ error: "The session is invalid or expired." }, 401);
    const user = await userResponse.json();
    if (typeof user.id !== "string" || !user.id) {
      return jsonResponse({ error: "The session does not identify a user." }, 401);
    }

    let requestBody: unknown;
    try {
      requestBody = await request.json();
    } catch {
      return jsonResponse({ error: "Expected a JSON request body." }, 400);
    }
    if (
      requestBody === null ||
      typeof requestBody !== "object" ||
      Array.isArray(requestBody)
    ) {
      return jsonResponse({ error: "Expected a JSON object." }, 400);
    }
    const body = requestBody as { device_id?: unknown; operation_id?: unknown };

    const deviceId = body.device_id;
    if (
      typeof deviceId !== "string" ||
      !/^[A-Za-z0-9._:-]{1,128}$/.test(deviceId)
    ) {
      return jsonResponse({ error: "A valid device_id is required." }, 400);
    }

    const operationId = body.operation_id ?? null;
    if (
      operationId !== null &&
      (typeof operationId !== "string" ||
        !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(operationId))
    ) {
      return jsonResponse({ error: "operation_id must be a UUID." }, 400);
    }

    const licenseResponse = await fetch(`${supabaseUrl}/rest/v1/rpc/activation_license`, {
      method: "POST",
      headers: {
        apikey: anonKey,
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        p_device_id: deviceId,
        p_operation_id: operationId,
      }),
    });
    if (!licenseResponse.ok) {
      const errorText = await licenseResponse.text();
      console.error("License database RPC failed:", licenseResponse.status, errorText);
      return jsonResponse(
        { error: "The activation record could not be loaded for this account and device." },
        licenseResponse.status === 401 ? 401 : 403,
      );
    }

    const result = await licenseResponse.json();
    const row = (Array.isArray(result) ? result[0] : result) as LicenseRow | undefined;
    if (
      !row ||
      row.device_id !== deviceId ||
      !["trial", "active", "expired", "revoked"].includes(row.status) ||
      !Number.isInteger(row.trial_used) ||
      row.trial_used < 0 ||
      !Number.isInteger(row.trial_limit) ||
      row.trial_limit <= 0 ||
      (row.valid_until !== null && typeof row.valid_until !== "string") ||
      typeof row.offline_valid_until !== "string"
    ) {
      console.error("Activation database RPC returned an invalid license record.");
      return jsonResponse({ error: "The activation service returned an invalid license." }, 500);
    }

    const license: LicenseRow = {
      ...row,
      valid_until: row.valid_until ? new Date(row.valid_until).toISOString() : null,
      offline_valid_until: new Date(row.offline_valid_until).toISOString(),
    };
    const privateJwk = JSON.parse(privateJwkValue);
    const signingKey = await crypto.subtle.importKey(
      "jwk",
      privateJwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["sign"],
    );
    const signature = await crypto.subtle.sign(
      "RSASSA-PKCS1-v1_5",
      signingKey,
      new TextEncoder().encode(canonicalLicense(license)),
    );

    return jsonResponse({ ...license, signature: toBase64(new Uint8Array(signature)) });
  } catch (error) {
    console.error("Activation request failed:", error);
    return jsonResponse({ error: "Activation could not be completed." }, 500);
  }
});
