import { useAuth } from 'react-oidc-context';
import { Navigate } from 'react-router-dom';

/**
 * Protects routes that require authentication.
 * If not authenticated, redirects to the landing page instead of auto-triggering OIDC redirect.
 */
export const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
    const auth = useAuth();

    // Quick check - if not loading and not authenticated, redirect immediately
    if (!auth.isLoading && !auth.isAuthenticated) {
        return <Navigate to="/" replace />;
    }

    // If still loading or not authenticated, show loading or redirect
    if (auth.isLoading || !auth.isAuthenticated) {
        return (
            <div className="min-h-screen flex items-center justify-center" style={{ backgroundColor: 'var(--bg-primary)' }}>
                <div className="relative w-16 h-16">
                    <div className="absolute inset-0 border-4 border-neon-blue/20 rounded-full animate-[spin_3s_linear_infinite]" />
                    <div className="absolute inset-0 border-t-4 border-neon-blue rounded-full animate-[spin_1.5s_linear_infinite]" />
                </div>
            </div>
        );
    }

    if (auth.error) {
        return (
            <div className="min-h-screen flex flex-col items-center justify-center gap-4" style={{ color: 'var(--text-primary)' }}>
                <h2 className="text-red-500 font-cyber text-xl">Authentication Error</h2>
                <p className="text-gray-400 text-sm">{auth.error.message}</p>
                <a href="/" className="text-neon-blue hover:underline text-sm">Back to Home</a>
            </div>
        );
    }

    return <>{children}</>;
};
