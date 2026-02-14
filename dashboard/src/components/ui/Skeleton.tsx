import clsx from 'clsx';

interface SkeletonProps {
    className?: string;
}

export const Skeleton = ({ className }: SkeletonProps) => (
    <div
        className={clsx(
            "animate-pulse bg-gradient-to-r from-white/5 via-white/10 to-white/5 rounded-xl",
            "bg-[length:200%_100%] animate-[shimmer_1.5s_ease-in-out_infinite]",
            className
        )}
    />
);

/** Full balance card skeleton */
export const BalanceCardSkeleton = () => (
    <div className="p-8 rounded-3xl bg-cyber-gray/50 backdrop-blur-xl border border-white/10">
        <Skeleton className="h-4 w-28 mb-4" />
        <Skeleton className="h-16 w-64" />
    </div>
);

/** Transaction row skeleton  */
export const TransactionRowSkeleton = () => (
    <div className="flex items-center gap-4 p-4 border-b border-white/5">
        <Skeleton className="w-10 h-10 rounded-full flex-shrink-0" />
        <div className="flex-1 space-y-2">
            <Skeleton className="h-4 w-32" />
            <Skeleton className="h-3 w-48" />
        </div>
        <Skeleton className="h-5 w-20" />
    </div>
);

/** Multiple transaction rows skeleton */
export const TransactionListSkeleton = ({ rows = 5 }: { rows?: number }) => (
    <div className="rounded-2xl bg-cyber-gray/30 border border-white/5 overflow-hidden">
        {Array.from({ length: rows }).map((_, i) => (
            <TransactionRowSkeleton key={i} />
        ))}
    </div>
);

/** Card stat skeleton (admin page) */
export const StatCardSkeleton = () => (
    <div className="p-6 rounded-2xl bg-cyber-gray/30 border border-white/5 space-y-3">
        <Skeleton className="h-4 w-24" />
        <Skeleton className="h-10 w-36" />
    </div>
);

/** Full page skeleton (settings, transfers) */
export const PageSkeleton = () => (
    <div className="space-y-8 pb-20">
        <div className="flex justify-between items-center">
            <div className="space-y-2">
                <Skeleton className="h-8 w-48" />
                <Skeleton className="h-4 w-64" />
            </div>
        </div>
        <BalanceCardSkeleton />
        <TransactionListSkeleton />
    </div>
);
