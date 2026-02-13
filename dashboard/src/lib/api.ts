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
});

let errorHandler: ((msg: string) => void) | null = null;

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

// Add response interceptor for error handling
api.interceptors.response.use(
    (response) => response,
    (error) => {
        const message = error.response?.data?.message || error.message || 'Unknown Error';
        if (errorHandler) errorHandler(message);

        if (error.response?.status === 401) {
            console.error('Unauthorized access');
            // Redirect handled by AuthProvider typically, or we can force signout here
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

    getBalance: async (accountId: string) => {
        // Uses the getAccount call since it returns balance, or the specific balance endpoint if preferred
        // The specific endpoint is /accounts/{id}/balance but getAccount details is richer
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
        const response = await api.post<void>(`/accounts/${accountId}/deposit`, data);
        return response.data;
    },

    withdraw: async (accountId: string, data: WithdrawRequest) => {
        const response = await api.post<void>(`/accounts/${accountId}/withdraw`, data);
        return response.data;
    },

    transfer: async (fromAccountId: string, data: TransferRequest) => {
        const response = await api.post<void>(`/accounts/${fromAccountId}/transfer`, data);
        return response.data;
    }
};
