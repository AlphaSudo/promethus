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
                            "peer w-full border-2 rounded-xl px-4 pt-6 pb-2 outline-none transition-all duration-300",
                            "placeholder-transparent font-medium tracking-wide",
                            error
                                ? "border-red-500/50 focus:border-red-500 focus:shadow-[0_0_10px_rgba(239,68,68,0.2)]"
                                : "focus:shadow-[0_0_10px_rgba(0,243,255,0.15)]"
                        ),
                        className
                    )}
                    style={{
                        backgroundColor: 'var(--input-bg)',
                        borderColor: error ? undefined : 'var(--border-primary)',
                        color: 'var(--text-primary)',
                    }}
                    onFocus={(e) => {
                        if (!error) e.currentTarget.style.borderColor = 'var(--accent-blue)';
                        props.onFocus?.(e);
                    }}
                    onBlur={(e) => {
                        if (!error) e.currentTarget.style.borderColor = 'var(--border-primary)';
                        props.onBlur?.(e);
                    }}
                    placeholder={label}
                    {...props}
                />
                <label
                    className={clsx(
                        "absolute top-4 text-sm transition-all duration-300 pointer-events-none",
                        "peer-placeholder-shown:top-4 peer-placeholder-shown:text-base",
                        "peer-focus:top-1.5 peer-focus:text-xs peer-focus:font-bold",
                        "peer-[:not(:placeholder-shown)]:top-1.5 peer-[:not(:placeholder-shown)]:text-xs peer-[:not(:placeholder-shown)]:font-bold",
                    )}
                    style={{
                        color: error ? '#ef4444' : 'var(--text-muted)',
                        insetInlineStart: '1rem',
                    }}
                >
                    {label}
                </label>
                {error && (
                    <p className="mt-1 text-xs pl-1 font-medium" style={{ color: '#ef4444' }}>
                        {error}
                    </p>
                )}
            </div>
        );
    }
);

Input.displayName = 'Input';
