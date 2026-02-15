/**
 * Direct Casdoor API integration.
 *
 * Authenticates users WITHOUT redirecting to Casdoor's default login page.
 * We use the OAuth2 "Resource Owner Password Credentials" flow (grant_type=password).
 *
 *  1. POST /api/login/oauth/access_token
 *     (params: grant_type=password, username, password, client_id, client_secret)
 *  2. Store tokens in the OIDC library's session storage
 *  3. Page reloads → react-oidc-context picks up the stored user
 *
 * This eliminates the 5-10 second redirect delay completely.
 */

const authority = import.meta.env.VITE_AUTH_AUTHORITY || 'http://localhost:8000';
const clientId = import.meta.env.VITE_AUTH_CLIENT_ID || 'application_dllj5l';
const clientSecret = import.meta.env.VITE_AUTH_CLIENT_SECRET || '';

// ── Casdoor organization/application names ───────────────────────────
// (Not strictly needed for password flow if username is unambiguous, 
// but useful to keep if we switch flows later)
const CASDOOR_ORG = import.meta.env.VITE_CASDOOR_ORG || 'org';
const CASDOOR_APP = import.meta.env.VITE_CASDOOR_APP || 'application_dllj5l';

// ── Types ────────────────────────────────────────────────────────────

export interface CasdoorTokenResponse {
    access_token: string;
    id_token: string;
    refresh_token?: string;
    token_type: string;
    expires_in: number;
    scope?: string;
}

interface CasdoorSignupResponse {
    status: string;
    msg: string;
    data?: string;
    data2?: unknown;
}

// ── Helpers ──────────────────────────────────────────────────────────

/** Decode a JWT payload (no verification — we trust Casdoor on localhost). */
function parseJwtPayload(token: string): Record<string, unknown> {
    try {
        const base64Url = token.split('.')[1];
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
        const json = decodeURIComponent(
            atob(base64)
                .split('')
                .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
                .join('')
        );
        return JSON.parse(json);
    } catch {
        return {};
    }
}

// ── Login ────────────────────────────────────────────────────────────

/**
 * Authenticate a user directly via Casdoor's Password Grant flow.
 * Returns OAuth tokens without any browser redirects.
 */
export async function casdoorLogin(
    username: string,
    password: string,
): Promise<CasdoorTokenResponse> {
    // Required parameters for Password Grant
    const params = new URLSearchParams({
        grant_type: 'password',
        client_id: clientId,
        client_secret: clientSecret,
        username: username,
        password: password,
        scope: 'openid profile email offline_access',
    });

    // Make the token request
    const tokenRes = await fetch(
        `${authority}/api/login/oauth/access_token`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
                // Some OAuth servers require Basic Auth for client credentials
                // Casdoor supports it in body, but let's be safe if it needs header
                // 'Authorization': 'Basic ' + btoa(`${clientId}:${clientSecret}`) 
            },
            body: params
        },
    );

    if (!tokenRes.ok) {
        let msg = `Login failed (${tokenRes.status})`;
        try {
            const err = await tokenRes.json();
            if (err.error_description) msg = err.error_description;
            else if (err.msg) msg = err.msg;
        } catch { } // ignore
        throw new Error(msg);
    }

    // Access Token Response
    let tokens: CasdoorTokenResponse;
    const contentType = tokenRes.headers.get('content-type') || '';

    if (contentType.includes('application/json')) {
        tokens = await tokenRes.json();
    } else {
        // Fallback for form-urlencoded response
        const text = await tokenRes.text();
        try {
            tokens = JSON.parse(text);
        } catch {
            const p = new URLSearchParams(text);
            tokens = {
                access_token: p.get('access_token') || '',
                id_token: p.get('id_token') || '',
                refresh_token: p.get('refresh_token') || undefined,
                token_type: p.get('token_type') || 'Bearer',
                expires_in: parseInt(p.get('expires_in') || '7200', 10),
                scope: p.get('scope') || 'openid profile email',
            };
        }
    }

    // Casdoor sometimes returns { error: "..." } with 200 OK in weird cases
    if ((tokens as any).error) {
        throw new Error((tokens as any).error_description || (tokens as any).error);
    }

    if (!tokens.access_token) {
        throw new Error('No access token returned');
    }

    return tokens;
}

// ── Signup ───────────────────────────────────────────────────────────

/**
 * Register a new user via Casdoor's REST API.
 * On success, automatically logs them in and returns tokens.
 */
export async function casdoorSignup(
    name: string,
    email: string,
    password: string,
): Promise<CasdoorTokenResponse> {
    const signupRes = await fetch(`${authority}/api/signup`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            application: CASDOOR_APP,
            organization: CASDOOR_ORG,
            username: name,
            name,
            email,
            password,
            type: 'code', // 'code' is just the default type param for signup API
            clientId,
            // redirectUri is optional for API signup but good form
            redirectUri: window.location.origin,
        }),
    });

    if (!signupRes.ok) {
        throw new Error(`Sign-up failed (${signupRes.status})`);
    }

    const signupData: CasdoorSignupResponse = await signupRes.json();

    if (signupData.status !== 'ok' || (signupData.msg && signupData.msg !== '')) {
        // "built-in/user already exists" etc.
        throw new Error(signupData.msg || 'Sign-up failed');
    }

    // After successful signup, log the user in automatically
    return casdoorLogin(name, password);
}

// ── Store tokens for react-oidc-context ──────────────────────────────

/**
 * Store the Casdoor tokens in the same sessionStorage key that
 * `oidc-client-ts` uses, so `react-oidc-context` picks them up
 * on the next render/page load as an authenticated user.
 */
export function storeTokensForOidc(tokens: CasdoorTokenResponse): void {
    const profile = parseJwtPayload(tokens.id_token);

    const user = {
        access_token: tokens.access_token,
        token_type: tokens.token_type || 'Bearer',
        id_token: tokens.id_token,
        refresh_token: tokens.refresh_token || undefined,
        expires_at: Math.floor(Date.now() / 1000) + (tokens.expires_in || 7200),
        scope: tokens.scope || 'openid profile email offline_access',
        profile,
    };

    // oidc-client-ts uses this key format by default with WebStorageStateStore
    const storageKey = `oidc.user:${authority}:${clientId}`;
    sessionStorage.setItem(storageKey, JSON.stringify(user));
}
