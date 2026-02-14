import axios from 'axios';
import type {
    AccountDetails,
    CreateAccountRequest,
    DepositRequest,
    TransactionHistory,
    TransferRequest,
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
     * Try to get an account for the given owner. If none exists, create one.
     * This is called automatically after OIDC login so the user never has to enter an account ID.
     */
    getOrCreateAccountForOwner: async (ownerId: string, _displayName: string): Promise<AccountDetails> => {
        try {
            // Try to find existing account by owner
            const response = await api.get<AccountDetails>(`/accounts/owner/${ownerId}`);
            return response.data;
        } catch (err: any) {
            if (err.response?.status === 404) {
                // No account yet — auto-create one
                const newAccount = await api.post<AccountDetails>('/accounts', {
                    ownerId,
                    currency: 'USD',
                    accountType: 'CHECKING',
                });
                return newAccount.data;
            }
            throw err;
        }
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
    }
};
