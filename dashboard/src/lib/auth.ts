import type { AuthProviderProps } from 'react-oidc-context';

export const oidcConfig: AuthProviderProps = {
    authority: import.meta.env.VITE_AUTH_AUTHORITY || 'http://localhost:8000',
    client_id: import.meta.env.VITE_AUTH_CLIENT_ID || 'app-built-in',
    redirect_uri: window.location.origin,
    response_type: 'code',
    scope: 'openid profile email offline_access',
    onSigninCallback: () => {
        // Remove code from URL after redirect
        window.history.replaceState({}, document.title, window.location.pathname);
    },
};
