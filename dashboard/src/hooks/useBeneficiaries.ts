import { useAuth } from 'react-oidc-context';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { beneficiariesApi } from '../lib/api';
import type { CreateBeneficiaryRequest, UpdateBeneficiaryRequest } from '../lib/types';

export function useBeneficiaries() {
    const auth = useAuth();
    const ownerId = auth.user?.profile?.sub ?? '';

    const query = useQuery({
        queryKey: ['beneficiaries', ownerId],
        queryFn: () => beneficiariesApi.list(ownerId),
        enabled: !!ownerId && auth.isAuthenticated,
        staleTime: 1000 * 60 * 5,
    });

    const queryClient = useQueryClient();

    const createMutation = useMutation({
        mutationFn: (data: CreateBeneficiaryRequest) => beneficiariesApi.create(ownerId, data),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: ['beneficiaries', ownerId] }),
    });

    const updateMutation = useMutation({
        mutationFn: ({ id, data }: { id: string; data: UpdateBeneficiaryRequest }) =>
            beneficiariesApi.update(ownerId, id, data),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: ['beneficiaries', ownerId] }),
    });

    const deleteMutation = useMutation({
        mutationFn: (id: string) => beneficiariesApi.delete(ownerId, id),
        onSuccess: () => queryClient.invalidateQueries({ queryKey: ['beneficiaries', ownerId] }),
    });

    return {
        beneficiaries: query.data ?? [],
        isLoading: query.isLoading,
        error: query.error,
        refetch: query.refetch,
        ownerId,
        create: createMutation.mutateAsync,
        update: updateMutation.mutateAsync,
        delete: deleteMutation.mutateAsync,
        isCreating: createMutation.isPending,
        isDeleting: deleteMutation.isPending,
    };
}
