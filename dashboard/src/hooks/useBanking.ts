import { useQuery, useMutation, useQueryClient, keepPreviousData } from '@tanstack/react-query';
import { useAuth } from 'react-oidc-context';
import { bankingApi } from '../lib/api';
import type { CreateAccountRequest, DepositRequest, WithdrawRequest, TransferRequest } from '../lib/types';

// Query Keys
export const bankingKeys = {
    all: ['banking'] as const,
    account: (id: string) => [...bankingKeys.all, 'account', id] as const,
    transactions: (id: string, page: number) => [...bankingKeys.all, 'transactions', id, page] as const,
};

export function useAccount(accountId: string) {
    return useQuery({
        queryKey: bankingKeys.account(accountId),
        queryFn: () => bankingApi.getAccount(accountId),
        enabled: !!accountId,
    });
}

export function useTransactions(accountId: string, page = 0) {
    return useQuery({
        queryKey: bankingKeys.transactions(accountId, page),
        queryFn: () => bankingApi.getTransactions(accountId, page),
        enabled: !!accountId,
        placeholderData: keepPreviousData,
    });
}

export function useBankingMutations() {
    const queryClient = useQueryClient();
    const ownerId = useAuth().user?.profile?.sub ?? '';

    const createAccount = useMutation({
        mutationFn: (data: CreateAccountRequest) => bankingApi.createAccount(data),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ['accounts', ownerId] });
            queryClient.invalidateQueries({ queryKey: ['userAccount', ownerId] });
        },
    });

    const deposit = useMutation({
        mutationFn: ({ accountId, data }: { accountId: string; data: DepositRequest }) =>
            bankingApi.deposit(accountId, data),
        onSuccess: (_, variables) => {
            queryClient.invalidateQueries({ queryKey: bankingKeys.account(variables.accountId) });
            queryClient.invalidateQueries({ queryKey: bankingKeys.transactions(variables.accountId, 0) });
            queryClient.invalidateQueries({ queryKey: ['userAccount'] });
            queryClient.invalidateQueries({ queryKey: ['accounts', ownerId] });
        },
    });

    const withdraw = useMutation({
        mutationFn: ({ accountId, data }: { accountId: string; data: WithdrawRequest }) =>
            bankingApi.withdraw(accountId, data),
        onSuccess: (_, variables) => {
            queryClient.invalidateQueries({ queryKey: bankingKeys.account(variables.accountId) });
            queryClient.invalidateQueries({ queryKey: bankingKeys.transactions(variables.accountId, 0) });
            queryClient.invalidateQueries({ queryKey: ['userAccount'] });
            queryClient.invalidateQueries({ queryKey: ['accounts', ownerId] });
        },
    });

    const transfer = useMutation({
        mutationFn: ({ fromAccountId, data }: { fromAccountId: string; data: TransferRequest }) =>
            bankingApi.transfer(fromAccountId, data),
        onSuccess: (_, variables) => {
            queryClient.invalidateQueries({ queryKey: bankingKeys.account(variables.fromAccountId) });
            queryClient.invalidateQueries({ queryKey: bankingKeys.transactions(variables.fromAccountId, 0) });
            queryClient.invalidateQueries({ queryKey: ['userAccount'] });
            queryClient.invalidateQueries({ queryKey: ['accounts', ownerId] });
        },
    });

    return {
        createAccount,
        deposit,
        withdraw,
        transfer
    };
}
