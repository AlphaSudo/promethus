import type { AuthProviderProps } from 'react-oidc-context';

export const oidcConfig: AuthProviderProps = {
    authority: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180/realms/prometheus',
    client_id: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'prometheus-frontend',
    redirect_uri: window.location.origin,
    response_type: 'code',
    scope: 'openid profile email offline_access',
    onSigninCallback: () => {
        // Remove code from URL after redirect
        window.history.replaceState({}, document.title, window.location.pathname);
    },
};
