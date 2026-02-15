import axios from 'axios';
import type {
    AccountDetails,
    AccountSummary,
    Beneficiary,
    CreateAccountRequest,
    CreateBeneficiaryRequest,
    DepositRequest,
    TransactionHistory,
    TransferRequest,
    UpdateAccountPreferencesRequest,
    UpdateBeneficiaryRequest,
    WithdrawRequest
} from './types';

// Create a configured axios instance
export const api = axios.create({
    baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1',
    headers: {
        'Content-Type': 'application/json',
    },
    // Request size limit on the client side (2MB, matching backend)
    maxContentLength: 2 * 1024 * 1024,
    maxBodyLength: 2 * 1024 * 1024,
    // Add timeout to prevent long waits
    timeout: 15000, // 15 seconds
});

let errorHandler: ((msg: string) => void) | null = null;
let tokenRefresher: (() => Promise<string | null>) | null = null;

export const setAuthToken = (token: string | null) => {
    if (token) {
        api.defaults.headers.common['Authorization'] = `Bearer ${token}`;
    } else {
        delete api.defaults.headers.common['Authorization'];
    }
};

export const registerErrorHandler = (handler: (msg: string) => void) => {
    errorHandler = handler;
};

/**
 * Register a token refresh function (called by AuthHandler).
 * Used to silently refresh expired tokens on 401 responses.
 */
export const registerTokenRefresher = (refresher: () => Promise<string | null>) => {
    tokenRefresher = refresher;
};

// Track retry to avoid infinite loops
let isRefreshing = false;

// Add response interceptor for error handling + token refresh
api.interceptors.response.use(
    (response) => response,
    async (error) => {
        const originalRequest = error.config;

        // ── Token Refresh on 401 ────────────────────────────────────
        // If the token expired, silently refresh and retry the request once.
        if (error.response?.status === 401 && !originalRequest._retry && tokenRefresher) {
            originalRequest._retry = true;

            if (!isRefreshing) {
                isRefreshing = true;
                try {
                    const newToken = await tokenRefresher();
                    if (newToken) {
                        setAuthToken(newToken);
                        originalRequest.headers['Authorization'] = `Bearer ${newToken}`;
                        return api(originalRequest);
                    }
                } catch (refreshErr) {
                    console.error('Token refresh failed:', refreshErr);
                } finally {
                    isRefreshing = false;
                }
            }
        }

        // ── Rate Limit (429) ────────────────────────────────────────
        if (error.response?.status === 429) {
            const retryAfter = error.response?.data?.retryAfterSeconds || 60;
            const message = `Rate limit exceeded. Please wait ${retryAfter} seconds.`;
            if (errorHandler) errorHandler(message);
            return Promise.reject(error);
        }

        // ── General Error Handling ──────────────────────────────────
        const message = error.response?.data?.message
            || error.response?.data?.detail
            || error.message
            || 'Unknown Error';
        if (errorHandler) errorHandler(message);

        if (error.response?.status === 401) {
            console.error('Unauthorized access — token may have expired');
        }
        return Promise.reject(error);
    }
);

// Account Operations
export const bankingApi = {
    createAccount: async (data: CreateAccountRequest) => {
        const response = await api.post<AccountDetails>('/accounts', data);
        return response.data;
    },

    getAccount: async (accountId: string) => {
        const response = await api.get<AccountDetails>(`/accounts/${accountId}`);
        return response.data;
    },

    /**
     * Get account for the given owner from the backend.
     * The backend now auto-creates an account if one doesn't exist.
     */
    getOrCreateAccountForOwner: async (ownerId: string, _displayName: string): Promise<AccountDetails> => {
        const response = await api.get<AccountDetails>(`/accounts/owner/${ownerId}`);
        return response.data;
    },

    getBalance: async (accountId: string) => {
        const response = await api.get<AccountDetails>(`/accounts/${accountId}`);
        return response.data;
    },

    getTransactions: async (accountId: string, page = 0, size = 20) => {
        const response = await api.get<TransactionHistory>(`/accounts/${accountId}/transactions`, {
            params: { page, size }
        });
        return response.data;
    },

    deposit: async (accountId: string, data: DepositRequest) => {
        const response = await api.post<void>(`/accounts/${accountId}/deposit`, {
            accountId,
            amount: String(data.amount),
            currency: data.currency,
            transactionId: data.transactionId || crypto.randomUUID(),
            description: data.description || 'Deposit',
        });
        return response.data;
    },

    withdraw: async (accountId: string, data: WithdrawRequest) => {
        const response = await api.post<void>(`/accounts/${accountId}/withdraw`, {
            accountId,
            amount: String(data.amount),
            currency: data.currency,
            transactionId: data.transactionId || crypto.randomUUID(),
            description: data.description || 'Withdrawal',
        });
        return response.data;
    },

    transfer: async (fromAccountId: string, data: TransferRequest) => {
        const response = await api.post<void>('/accounts/transfer', {
            fromAccountId: data.fromAccountId || fromAccountId,
            toAccountId: data.toAccountId,
            amount: String(data.amount),
            currency: data.currency,
            transactionId: data.transactionId || crypto.randomUUID(),
            description: data.description || 'Transfer',
        });
        return response.data;
    },

    listAccountsByOwner: async (ownerId: string): Promise<AccountSummary[]> => {
        const response = await api.get<AccountSummary[]>(`/accounts/owner/${ownerId}/list`);
        return response.data;
    },

    updateAccountPreferences: async (accountId: string, data: UpdateAccountPreferencesRequest) => {
        await api.patch(`/accounts/${accountId}/preferences`, data);
    },
};

/** Beneficiaries API (saved recipients). */
export const beneficiariesApi = {
    list: async (ownerId: string): Promise<Beneficiary[]> => {
        const response = await api.get<Beneficiary[]>(`/owners/${ownerId}/beneficiaries`);
        return response.data;
    },

    get: async (ownerId: string, id: string): Promise<Beneficiary> => {
        const response = await api.get<Beneficiary>(`/owners/${ownerId}/beneficiaries/${id}`);
        return response.data;
    },

    create: async (ownerId: string, data: CreateBeneficiaryRequest): Promise<Beneficiary> => {
        const response = await api.post<Beneficiary>(`/owners/${ownerId}/beneficiaries`, {
            name: data.name,
            targetAccountId: data.targetAccountId,
            accountNumber: data.accountNumber ?? null,
            beneficiaryGroup: data.beneficiaryGroup ?? 'OTHER',
        });
        return response.data;
    },

    update: async (ownerId: string, id: string, data: UpdateBeneficiaryRequest): Promise<Beneficiary> => {
        const response = await api.put<Beneficiary>(`/owners/${ownerId}/beneficiaries/${id}`, data);
        return response.data;
    },

    delete: async (ownerId: string, id: string): Promise<void> => {
        await api.delete(`/owners/${ownerId}/beneficiaries/${id}`);
    },

    verify: async (ownerId: string, id: string): Promise<Beneficiary> => {
        const response = await api.post<Beneficiary>(`/owners/${ownerId}/beneficiaries/${id}/verify`);
        return response.data;
    },
};
