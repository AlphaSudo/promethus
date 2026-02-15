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

/** Account with display preferences (for multi-account list). */
export interface AccountSummary {
    accountId: string;
    ownerId: string;
    currency: Currency;
    accountType: string;
    status: AccountStatus;
    balance: string;
    version: number;
    nickname: string | null;
    colorHex: string | null;
    isPrimary: boolean;
}

export interface UpdateAccountPreferencesRequest {
    nickname?: string | null;
    colorHex?: string | null;
    isPrimary?: boolean;
    dailyLimit?: string | null;
    monthlyLimit?: string | null;
}

/** Saved transfer recipient. */
export interface Beneficiary {
    id: string;
    ownerId: string;
    name: string;
    accountNumber: string | null;
    targetAccountId: string;
    beneficiaryGroup: string;
    verified: boolean;
    color: string | null;
    imageUrl: string | null;
    createdAt: string;
    updatedAt: string;
}

export interface CreateBeneficiaryRequest {
    name: string;
    targetAccountId: string;
    accountNumber?: string | null;
    beneficiaryGroup?: string | null;
}

export interface UpdateBeneficiaryRequest {
    name?: string | null;
    accountNumber?: string | null;
    beneficiaryGroup?: string | null;
    color?: string | null;
    imageUrl?: string | null;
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
