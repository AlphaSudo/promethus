import { useAuth } from 'react-oidc-context';
import { useEffect } from 'react';

export const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
    const auth = useAuth();

    useEffect(() => {
        if (!auth.isLoading && !auth.isAuthenticated && !auth.activeNavigator) {
            auth.signinRedirect();
        }
    }, [auth.isLoading, auth.isAuthenticated, auth.activeNavigator, auth]);

    if (auth.isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center bg-cyber-black">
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
            <div className="min-h-screen flex items-center justify-center text-red-500 font-cyber">
                Authentication Error: {auth.error.message}
            </div>
        );
    }

    if (!auth.isAuthenticated) {
        return null; // Will redirect
    }

    return <>{children}</>;
};
