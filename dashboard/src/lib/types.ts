export const Currency = {
    USD: 'USD',
    EUR: 'EUR',
    GBP: 'GBP'
} as const;

export type Currency = typeof Currency[keyof typeof Currency];

export const AccountStatus = {
    ACTIVE: 'ACTIVE',
    FROZEN: 'FROZEN',
    CLOSED: 'CLOSED'
} as const;

export type AccountStatus = typeof AccountStatus[keyof typeof AccountStatus];

export const TransactionType = {
    DEPOSIT: 'DEPOSIT',
    WITHDRAWAL: 'WITHDRAWAL',
    TRANSFER_IN: 'TRANSFER_IN',
    TRANSFER_OUT: 'TRANSFER_OUT',
    ACCOUNT_CREATED: 'ACCOUNT_CREATED',
    ACCOUNT_CLOSED: 'ACCOUNT_CLOSED'
} as const;

export type TransactionType = typeof TransactionType[keyof typeof TransactionType];

export interface AccountDetails {
    accountId: string;
    ownerId: string;
    currency: Currency;
    accountType: string;
    status: AccountStatus;
    balance: string;
    version: number;
}

export interface TransactionEntry {
    eventId: string;
    type: string;
    amount: string;
    currency: string;
    transactionId: string;
    description: string;
    occurredAt: string;
}

export interface TransactionHistory {
    accountId: string;
    transactions: TransactionEntry[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
}

export interface CreateAccountRequest {
    ownerId: string;
    currency: Currency;
    accountType: string;
}

// Backend expects: accountId (String), amount (String), currency, transactionId (String), description
export interface DepositRequest {
    accountId: string;
    amount: string;
    currency: Currency;
    transactionId: string;
    description: string;
}

export interface WithdrawRequest {
    accountId: string;
    amount: string;
    currency: Currency;
    transactionId: string;
    description: string;
}

export interface TransferRequest {
    fromAccountId: string;
    toAccountId: string;
    amount: string;
    currency: Currency;
    transactionId: string;
    description: string;
}
