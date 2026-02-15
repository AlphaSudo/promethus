import { ArrowUpRight, ArrowDownLeft } from 'lucide-react';
import { motion } from 'framer-motion';
import type { TransactionEntry } from '../lib/types';

interface TransactionTableProps {
    transactions?: TransactionEntry[];
    isLoading?: boolean;
}

export const TransactionTable = ({ transactions, isLoading }: TransactionTableProps) => {
    if (isLoading) {
        return (
            <div className="space-y-4 animate-pulse">
                {[1, 2, 3].map((i) => (
                    <div key={i} className="h-16 rounded-xl w-full" style={{ backgroundColor: 'var(--bg-elevated)' }} />
                ))}
            </div>
        );
    }

    if (!transactions?.length) {
        return (
            <div className="text-center py-8 font-cyber text-sm" style={{ color: 'var(--text-muted)' }}>
                NO_TRANSACTIONS_FOUND
            </div>
        );
    }

    return (
        <div
            className="space-y-2 rounded-3xl p-4 backdrop-blur-sm"
            style={{
                backgroundColor: 'var(--bg-card)',
                border: '1px solid var(--border-primary)',
            }}
        >
            {transactions.map((tx, i) => {
                const isPositive = parseFloat(tx.amount) > 0;
                const date = new Date(tx.occurredAt).toLocaleDateString(undefined, {
                    month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit'
                });

                return (
                    <motion.div
                        key={tx.eventId}
                        initial={{ x: -20, opacity: 0 }}
                        animate={{ x: 0, opacity: 1 }}
                        transition={{ delay: i * 0.05 }}
                        className="group flex items-center justify-between p-4 rounded-xl transition-all duration-300 cursor-pointer"
                        style={{
                            border: '1px solid transparent',
                        }}
                        onMouseEnter={(e) => {
                            e.currentTarget.style.backgroundColor = 'var(--bg-elevated)';
                            e.currentTarget.style.borderColor = 'var(--border-primary)';
                        }}
                        onMouseLeave={(e) => {
                            e.currentTarget.style.backgroundColor = 'transparent';
                            e.currentTarget.style.borderColor = 'transparent';
                        }}
                    >
                        <div className="flex items-center gap-4">
                            <div
                                className="w-10 h-10 rounded-full flex items-center justify-center border transition-colors flex-shrink-0"
                                style={isPositive ? {
                                    backgroundColor: 'var(--money-positive-bg)',
                                    borderColor: 'var(--money-positive-border)',
                                    color: 'var(--money-positive)',
                                } : {
                                    backgroundColor: 'var(--bg-elevated)',
                                    borderColor: 'var(--border-primary)',
                                    color: 'var(--text-muted)',
                                }}
                            >
                                {isPositive ? <ArrowDownLeft className="w-5 h-5" /> : <ArrowUpRight className="w-5 h-5" />}
                            </div>
                            <div className="min-w-0">
                                <h4 className="font-medium truncate" style={{ color: 'var(--text-primary)' }}>
                                    {tx.description || tx.type}
                                </h4>
                                <p className="text-xs font-mono mt-0.5" style={{ color: 'var(--text-muted)' }}>{date}</p>
                            </div>
                        </div>

                        <div className="text-right flex-shrink-0" style={{ direction: 'ltr', unicodeBidi: 'isolate' }}>
                            <p
                                className="font-cyber text-lg tracking-wide"
                                style={{
                                    color: isPositive ? 'var(--money-positive)' : 'var(--text-primary)',
                                    textShadow: isPositive ? '0 0 8px var(--money-positive-bg)' : 'none',
                                }}
                            >
                                {isPositive ? "+" : ""}{new Intl.NumberFormat('en-US', { style: 'currency', currency: tx.currency }).format(parseFloat(tx.amount))}
                            </p>
                            <p
                                className="text-xs px-2 py-0.5 rounded inline-block mt-1 uppercase tracking-wider"
                                style={{
                                    backgroundColor: 'var(--bg-elevated)',
                                    border: '1px solid var(--border-primary)',
                                    color: 'var(--text-muted)',
                                }}
                            >
                                {tx.type.replace('_', ' ')}
                            </p>
                        </div>
                    </motion.div>
                );
            })}
        </div>
    );
};
