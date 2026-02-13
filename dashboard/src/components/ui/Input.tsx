import React from 'react';
import clsx from 'clsx';
import { twMerge } from 'tailwind-merge';

interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
    label: string;
    error?: string;
}

export const Input = React.forwardRef<HTMLInputElement, InputProps>(
    ({ label, error, className, ...props }, ref) => {
        return (
            <div className="relative group">
                <input
                    ref={ref}
                    className={twMerge(
                        clsx(
                            "peer w-full bg-cyber-black/50 border-2 rounded-xl px-4 pt-6 pb-2 outline-none transition-all duration-300",
                            "placeholder-transparent text-white font-medium tracking-wide",
                            error
                                ? "border-red-500/50 focus:border-red-500 focus:shadow-[0_0_10px_rgba(239,68,68,0.2)]"
                                : "border-white/10 focus:border-neon-blue focus:shadow-[0_0_10px_rgba(0,243,255,0.2)] hover:border-white/20"
                        ),
                        className
                    )}
                    placeholder={label}
                    {...props}
                />
                <label
                    className={clsx(
                        "absolute left-4 top-4 text-gray-500 text-sm transition-all duration-300 pointer-events-none",
                        "peer-placeholder-shown:top-4 peer-placeholder-shown:text-base peer-placeholder-shown:text-gray-500",
                        "peer-focus:top-1.5 peer-focus:text-xs peer-focus:font-bold",
                        "peer-[:not(:placeholder-shown)]:top-1.5 peer-[:not(:placeholder-shown)]:text-xs peer-[:not(:placeholder-shown)]:font-bold",
                        error ? "peer-focus:text-red-400 text-red-400" : "peer-focus:text-neon-blue text-gray-400"
                    )}
                >
                    {label}
                </label>
                {error && (
                    <p className="mt-1 text-xs text-red-400 pl-1 font-medium animate-pulse">
                        {error}
                    </p>
                )}
            </div>
        );
    }
);

Input.displayName = 'Input';
