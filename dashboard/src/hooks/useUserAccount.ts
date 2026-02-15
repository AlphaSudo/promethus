import { useAuth } from 'react-oidc-context';
import { useQuery } from '@tanstack/react-query';
import { bankingApi } from '../lib/api';

/**
 * Hook that automatically resolves the user's banking account from their JWT token.
 * Uses the `sub` claim as the ownerId to find or create an account.
 * No manual account ID entry needed.
 */
export function useUserAccount() {
    const auth = useAuth();

    const ownerId = auth.user?.profile?.sub || '';
    const displayName = auth.user?.profile?.name || auth.user?.profile?.preferred_username || 'User';

    const query = useQuery({
        queryKey: ['userAccount', ownerId],
        queryFn: () => bankingApi.getOrCreateAccountForOwner(ownerId, displayName),
        enabled: !!ownerId && auth.isAuthenticated,
        retry: 1,
        staleTime: 1000 * 60 * 10, // 10 minutes
        gcTime: 1000 * 60 * 30, // 30 minutes
    });

    return {
        account: query.data,
        accountId: query.data?.accountId || '',
        isLoading: query.isLoading,
        error: query.error,
        refetch: query.refetch,
    };
}

/**
 * Extract the user's role from the JWT token.
 * Casdoor stores roles in various claim locations.
 */
export function useUserRole(): 'admin' | 'staff' | 'user' {
    const auth = useAuth();

    if (!auth.isAuthenticated || !auth.user) return 'user';

    const profile = auth.user.profile as Record<string, any>;

    // Check roles array
    const roles: any[] = profile.roles || [];
    for (const role of roles) {
        const name = typeof role === 'string' ? role : role?.name;
        if (name?.toLowerCase() === 'admin') return 'admin';
    }

    // Check groups
    const groups: string[] = profile.groups || [];
    if (groups.some((g) => g.toLowerCase() === 'admin')) return 'admin';

    // Check tag
    const tag = profile.tag;
    if (typeof tag === 'string' && tag.toLowerCase() === 'admin') return 'admin';

    // Check if user is the built-in admin
    if (profile.preferred_username === 'admin' || profile.name === 'Admin') return 'admin';

    return 'user';
}
