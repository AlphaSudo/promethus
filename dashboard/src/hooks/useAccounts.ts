import { useAuth } from 'react-oidc-context';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, useEffect, useCallback } from 'react';
import { bankingApi } from '../lib/api';
import type { AccountSummary } from '../lib/types';

const SELECTED_ACCOUNT_KEY = 'prometheus_selected_account_';

function getStoredSelectedId(ownerId: string): string | null {
    try {
        return localStorage.getItem(SELECTED_ACCOUNT_KEY + ownerId);
    } catch {
        return null;
    }
}

function setStoredSelectedId(ownerId: string, accountId: string | null) {
    try {
        if (accountId) localStorage.setItem(SELECTED_ACCOUNT_KEY + ownerId, accountId);
        else localStorage.removeItem(SELECTED_ACCOUNT_KEY + ownerId);
    } catch {
        /* ignore */
    }
}

/**
 * Fetches all accounts for the current user (multi-account list).
 */
export function useAccounts() {
    const auth = useAuth();
    const ownerId = auth.user?.profile?.sub || '';

    const query = useQuery({
        queryKey: ['accounts', ownerId],
        queryFn: () => bankingApi.listAccountsByOwner(ownerId),
        enabled: !!ownerId && auth.isAuthenticated,
        staleTime: 1000 * 60 * 5,
    });

    return {
        accounts: query.data ?? [],
        isLoading: query.isLoading,
        error: query.error,
        refetch: query.refetch,
        ownerId,
    };
}

/**
 * Selected account id state (synced to localStorage).
 */
export function useSelectedAccountId(ownerId: string, accounts: AccountSummary[]) {
    const [selectedId, setSelectedIdState] = useState<string | null>(() => getStoredSelectedId(ownerId));

    useEffect(() => {
        const stored = getStoredSelectedId(ownerId);
        if (stored && accounts.some((a) => a.accountId === stored)) {
            setSelectedIdState(stored);
        } else if (accounts.length > 0) {
            const primary = accounts.find((a) => a.isPrimary) ?? accounts[0];
            setSelectedIdState(primary.accountId);
            setStoredSelectedId(ownerId, primary.accountId);
        } else {
            setSelectedIdState(null);
        }
    }, [ownerId, accounts]);

    const setSelectedId = useCallback(
        (accountId: string) => {
            setSelectedIdState(accountId);
            setStoredSelectedId(ownerId, accountId);
        },
        [ownerId]
    );

    return [selectedId, setSelectedId] as const;
}

/**
 * Active account for the dashboard: selected account or primary/first.
 * Use this in Home, Transfer, Transactions when you need the "current" account.
 */
export function useActiveAccount() {
    const { accounts, isLoading, ownerId, refetch } = useAccounts();
    const [selectedId, setSelectedId] = useSelectedAccountId(ownerId, accounts);

    const activeAccount = selectedId
        ? accounts.find((a) => a.accountId === selectedId) ?? accounts[0] ?? null
        : accounts[0] ?? null;

    return {
        accounts,
        activeAccount,
        accountId: activeAccount?.accountId ?? '',
        selectedAccountId: selectedId,
        setSelectedAccountId: setSelectedId,
        isLoading,
        ownerId,
        refetch,
    };
}

/**
 * Mutation to update account preferences (nickname, color, isPrimary).
 */
export function useUpdateAccountPreferences() {
    const queryClient = useQueryClient();
    const auth = useAuth();
    const ownerId = auth.user?.profile?.sub ?? '';

    return useMutation({
        mutationFn: ({ accountId, ...data }: { accountId: string; nickname?: string | null; colorHex?: string | null; isPrimary?: boolean }) =>
            bankingApi.updateAccountPreferences(accountId, data),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ['accounts', ownerId] });
            queryClient.invalidateQueries({ queryKey: ['userAccount', ownerId] });
        },
    });
}
