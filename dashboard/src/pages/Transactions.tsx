import { useState } from 'react';
import { useTransactions } from '../hooks/useBanking';
import { useUserAccount } from '../hooks/useUserAccount';
import { useActiveAccount } from '../hooks/useAccounts';
import { TransactionTable } from '../components/TransactionTable';
import { ArrowLeft, ArrowRight } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export const Transactions = () => {
    const { t } = useTranslation();
    const { accountId: userAccountId } = useUserAccount();
    const { accountId: activeAccountId } = useActiveAccount();
    const accountId = activeAccountId || userAccountId;
    const [page, setPage] = useState(0);

    const { data, isLoading } = useTransactions(accountId, page);

    if (!accountId) {
        return (
            <div className="text-center py-20 text-gray-400 font-cyber">
                {t('common.loading')}
            </div>
        );
    }

    const hasNext = data ? (page + 1) < data.totalPages : false;
    const hasPrev = page > 0;

    return (
        <div className="space-y-6">
            <div className="flex justify-between items-center mb-8">
                <h1 className="text-3xl font-bold text-white font-cyber tracking-wide">
                    {t('transactions.title')}
                </h1>
                <div className="font-mono text-gray-500 text-sm">
                    {t('transactions.page')} {page + 1} / {data?.totalPages || 1}
                </div>
            </div>

            <div className="bg-cyber-gray/20 border border-white/5 rounded-3xl p-6 backdrop-blur-sm min-h-[500px]">
                <TransactionTable transactions={data?.transactions} isLoading={isLoading} />
            </div>

            {/* Pagination */}
            <div className="flex justify-center gap-4 pt-4">
                <button
                    onClick={() => setPage(p => Math.max(0, p - 1))}
                    disabled={!hasPrev || isLoading}
                    className="p-3 rounded-xl bg-white/5 disabled:opacity-30 hover:bg-white/10 transition-colors border border-white/5 disabled:cursor-not-allowed"
                >
                    <ArrowLeft className="w-5 h-5 text-neon-blue" />
                </button>
                <button
                    onClick={() => setPage(p => p + 1)}
                    disabled={!hasNext || isLoading}
                    className="p-3 rounded-xl bg-white/5 disabled:opacity-30 hover:bg-white/10 transition-colors border border-white/5 disabled:cursor-not-allowed"
                >
                    <ArrowRight className="w-5 h-5 text-neon-blue" />
                </button>
            </div>
        </div>
    );
};
