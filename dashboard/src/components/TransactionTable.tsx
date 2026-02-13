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
                    <div key={i} className="h-16 bg-white/5 rounded-xl w-full" />
                ))}
            </div>
        );
    }

    if (!transactions?.length) {
        return (
            <div className="text-center py-8 text-gray-500 font-cyber text-sm">
                NO_TRANSACTIONS_FOUND
            </div>
        );
    }

    return (
        <div className="space-y-2 bg-cyber-gray/20 border border-white/5 rounded-3xl p-4 backdrop-blur-sm">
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
                        className="group flex items-center justify-between p-4 rounded-xl hover:bg-white/5 border border-transparent hover:border-white/10 transition-all duration-300 cursor-pointer"
                    >
                        <div className="flex items-center gap-4">
                            <div className={`
                w-10 h-10 rounded-full flex items-center justify-center border transition-colors
                ${isPositive
                                    ? "bg-neon-green/10 border-neon-green/20 text-neon-green shadow-neon-green"
                                    : "bg-white/5 border-white/10 text-gray-400 group-hover:border-neon-pink/30 group-hover:text-neon-pink"}
              `}>
                                {isPositive ? <ArrowDownLeft className="w-5 h-5" /> : <ArrowUpRight className="w-5 h-5" />}
                            </div>
                            <div>
                                <h4 className="text-white font-medium group-hover:text-neon-blue transition-colors">
                                    {tx.description || tx.type}
                                </h4>
                                <p className="text-xs text-gray-500 font-mono mt-0.5">{date}</p>
                            </div>
                        </div>

                        <div className="text-right">
                            <p className={`font-cyber text-lg tracking-wide ${isPositive ? "text-neon-green text-glow" : "text-white"}`}>
                                {isPositive ? "+" : ""}{new Intl.NumberFormat('en-US', { style: 'currency', currency: tx.currency }).format(parseFloat(tx.amount))}
                            </p>
                            <p className="text-xs text-gray-600 bg-black/30 px-2 py-0.5 rounded inline-block mt-1 border border-white/5 uppercase tracking-wider">
                                {tx.type.replace('_', ' ')}
                            </p>
                        </div>
                    </motion.div>
                );
            })}
        </div>
    );
};
