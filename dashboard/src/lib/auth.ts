import type { AuthProviderProps } from 'react-oidc-context';

/**
 * OIDC Configuration for Casdoor.
 * 
 * PERFORMANCE NOTE: The oidc-client-ts library fetches the .well-known/openid-configuration
 * on startup. We cache the metadata response to avoid this on subsequent loads.
 */

const authority = import.meta.env.VITE_AUTH_AUTHORITY || 'http://localhost:8000';

export const oidcConfig: AuthProviderProps = {
    authority,
    client_id: import.meta.env.VITE_AUTH_CLIENT_ID || 'app-built-in',
    redirect_uri: window.location.origin,
    post_logout_redirect_uri: window.location.origin + '/welcome',
    response_type: 'code',
    scope: 'openid profile email offline_access',

    // ── Silent Token Refresh ─────────────────────────────────────────
    automaticSilentRenew: true,

    // Start renewal 60s before token expiration
    accessTokenExpiringNotificationTimeInSeconds: 60,

    // ── Performance: Cache OIDC metadata ─────────────────────────────
    // If metadata was previously fetched and cached, use it to skip
    // the .well-known discovery request on app startup.
    // This eliminates 1-3 seconds of latency on every page load.
    ...((() => {
        try {
            const cached = sessionStorage.getItem('oidc_metadata');
            if (cached) {
                const metadata = JSON.parse(cached);
                return {
                    metadata,
                    signingKeys: [], // Will be fetched on demand
                };
            }
        } catch {
            // Ignore parse errors
        }
        return {};
    })()),

    onSigninCallback: () => {
        // Remove code from URL after redirect
        window.history.replaceState({}, document.title, window.location.pathname);
    },
};

/**
 * Cache the OIDC metadata after first discovery.
 * Call this once after the first successful auth flow.
 */
export function cacheOidcMetadata() {
    const metadataUrl = `${authority}/.well-known/openid-configuration`;
    fetch(metadataUrl)
        .then(res => res.json())
        .then(metadata => {
            sessionStorage.setItem('oidc_metadata', JSON.stringify(metadata));
        })
        .catch(() => {
            // Silently fail — next time we'll just do discovery again
        });
}
