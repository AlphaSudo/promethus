import { useAuth } from 'react-oidc-context';
import { Navigate } from 'react-router-dom';

/**
 * Protects routes that require authentication.
 * If not authenticated, redirects to the landing page instead of auto-triggering OIDC redirect.
 */
export const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
    const auth = useAuth();

    if (auth.isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center" style={{ backgroundColor: 'var(--bg-primary)' }}>
                <div className="relative w-24 h-24">
                    <div className="absolute inset-0 border-4 border-neon-blue/20 rounded-full animate-[spin_3s_linear_infinite]" />
                    <div className="absolute inset-0 border-t-4 border-neon-blue rounded-full animate-[spin_1.5s_linear_infinite]" />
                    <div className="absolute inset-4 border-4 border-neon-purple/20 rounded-full animate-[spin_2s_linear_infinite_reverse]" />
                    <div className="absolute inset-4 border-t-4 border-neon-purple rounded-full animate-[spin_1s_linear_infinite_reverse]" />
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

    if (!auth.isAuthenticated) {
        return <Navigate to="/welcome" replace />;
    }

    return <>{children}</>;
};
