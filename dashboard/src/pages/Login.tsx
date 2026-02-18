import { useState, useEffect } from 'react';
import { useAuth } from 'react-oidc-context';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useTheme } from '../lib/theme';
import { motion, AnimatePresence } from 'framer-motion';
import {
    LogIn, UserPlus, Zap, Eye, EyeOff, Sun, Moon,
    Languages, ArrowLeft, Loader2, Mail, Lock, User
} from 'lucide-react';
import clsx from 'clsx';

import { casdoorLogin, casdoorSignup, storeTokensForOidc } from '../lib/casdoor';

type AuthTab = 'signin' | 'signup';

export const Login = () => {
    const auth = useAuth();
    const navigate = useNavigate();
    const { t, i18n } = useTranslation();
    const { theme, toggleTheme } = useTheme();
    const isRTL = i18n.language === 'ar';

    const [activeTab, setActiveTab] = useState<AuthTab>('signin');
    const [showPassword, setShowPassword] = useState(false);
    const [isLoading, setIsLoading] = useState(false);

    // Sign-In fields
    const [email, setEmail] = useState(''); // used as username input
    const [password, setPassword] = useState('');

    // Sign-Up fields
    const [signupName, setSignupName] = useState('');
    const [signupEmail, setSignupEmail] = useState('');
    const [signupPassword, setSignupPassword] = useState('');
    const [signupConfirm, setSignupConfirm] = useState('');

    const [error, setError] = useState('');

    // Redirect if already authenticated
    useEffect(() => {
        if (auth.isAuthenticated && !auth.isLoading) {
            navigate('/dashboard');
        }
    }, [auth.isAuthenticated, auth.isLoading, navigate]);

    const toggleLanguage = () => {
        i18n.changeLanguage(i18n.language === 'ar' ? 'en' : 'ar');
    };

    // ── Direct Login (no redirect!) ──────────────────────────────────
    const handleSignIn = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');

        if (!email.trim() || !password.trim()) {
            setError(t('auth.loginFailed'));
            return;
        }

        setIsLoading(true);

        try {
            // Call Casdoor's API directly → get tokens
            // email state actually holds the username; we log in with username
            const tokens = await casdoorLogin(email.trim(), password);

            // Store tokens so react-oidc-context picks them up
            storeTokensForOidc(tokens);

            // Hard-navigate to dashboard — AuthProvider will read sessionStorage
            window.location.href = '/dashboard';
        } catch (err: any) {
            console.error('Login error:', err);
            setError(err.message || t('auth.loginFailed'));
            setIsLoading(false);
        }
    };

    // ── Direct Signup (no redirect!) ─────────────────────────────────
    const handleSignUp = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');

        if (signupPassword.length < 6) {
            setError(t('auth.passwordTooShort'));
            return;
        }

        if (!signupName.trim() || !signupEmail.trim()) {
            setError(t('auth.signupFailed'));
            return;
        }

        setIsLoading(true);

        try {
            // Call Casdoor's signup API → auto-login → get tokens
            const tokens = await casdoorSignup(
                signupName.trim(),
                signupEmail.trim(),
                signupPassword,
            );

            // Store tokens so react-oidc-context picks them up
            storeTokensForOidc(tokens);

            // Hard-navigate to dashboard
            window.location.href = '/dashboard';
        } catch (err: any) {
            console.error('Signup error:', err);
            setError(err.message || t('auth.signupFailed'));
            setIsLoading(false);
        }
    };

    // ── Fallback: OIDC redirect (Casdoor SSO) ───────────────────────
    const handleSsoLogin = () => {
        setIsLoading(true);
        auth.signinRedirect();
    };

    const passwordsMatch =
        signupConfirm.length > 0 && signupConfirm === signupPassword;
    const passwordsMismatch =
        signupConfirm.length > 0 && signupConfirm !== signupPassword;

    return (
        <div className={clsx('login-page', isRTL && 'rtl')} dir={isRTL ? 'rtl' : 'ltr'}>
            {/* Floating Controls */}
            <div className="login-controls">
                <button onClick={() => navigate('/welcome')} className="login-control-btn" aria-label="Back">
                    <ArrowLeft className="w-4 h-4" />
                </button>
                <button onClick={toggleLanguage} className="login-control-btn" aria-label="Toggle Language" id="login-language-toggle">
                    <Languages className="w-4 h-4" />
                    <span>{i18n.language === 'ar' ? 'EN' : 'AR'}</span>
                </button>
                <button onClick={toggleTheme} className="login-control-btn" aria-label="Toggle Theme" id="login-theme-toggle">
                    {theme === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                </button>
            </div>

            {/* Background Effects */}
            <div className="login-bg-effects">
                <div className="login-orb login-orb-1" />
                <div className="login-orb login-orb-2" />
                <div className="login-grid" />
            </div>

            {/* Content */}
            <div className="login-content">
                {/* Logo */}
                <motion.div
                    initial={{ scale: 0.8, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    transition={{ duration: 0.4 }}
                    className="login-logo-section"
                >
                    <div className="login-logo">
                        <Zap className="w-7 h-7 text-white fill-current" />
                    </div>
                    <div>
                        <h1 className="login-brand">PROMETHEUS</h1>
                        <p className="login-brand-sub">{t('auth.brandSubtitle')}</p>
                    </div>
                </motion.div>

                {/* Auth Card */}
                <motion.div
                    initial={{ y: 30, opacity: 0 }}
                    animate={{ y: 0, opacity: 1 }}
                    transition={{ delay: 0.15, duration: 0.5 }}
                    className="login-card"
                >
                    {/* Tab Switcher */}
                    <div className="login-tabs">
                        <button
                            onClick={() => { setActiveTab('signin'); setError(''); }}
                            className={clsx('login-tab', activeTab === 'signin' && 'login-tab-active')}
                            id="signin-tab"
                        >
                            <LogIn className="w-4 h-4" />
                            <span>{t('auth.signIn')}</span>
                        </button>
                        <button
                            onClick={() => { setActiveTab('signup'); setError(''); }}
                            className={clsx('login-tab', activeTab === 'signup' && 'login-tab-active')}
                            id="signup-tab"
                        >
                            <UserPlus className="w-4 h-4" />
                            <span>{t('auth.signUp')}</span>
                        </button>
                        <div
                            className="login-tab-indicator"
                            style={{
                                [isRTL ? 'right' : 'left']: activeTab === 'signin' ? '4px' : '50%',
                            }}
                        />
                    </div>

                    {/* Error Display */}
                    <AnimatePresence>
                        {error && (
                            <motion.div
                                initial={{ height: 0, opacity: 0 }}
                                animate={{ height: 'auto', opacity: 1 }}
                                exit={{ height: 0, opacity: 0 }}
                                className="login-error"
                            >
                                <p>{error}</p>
                            </motion.div>
                        )}
                    </AnimatePresence>

                    {/* Forms */}
                    <AnimatePresence mode="wait">
                        {activeTab === 'signin' ? (
                            <motion.form
                                key="signin"
                                initial={{ x: -20, opacity: 0 }}
                                animate={{ x: 0, opacity: 1 }}
                                exit={{ x: 20, opacity: 0 }}
                                transition={{ duration: 0.25 }}
                                onSubmit={handleSignIn}
                                className="login-form"
                            >
                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <User className="w-4 h-4" />
                                    </div>
                                    <input
                                        type="text"
                                        placeholder={t('auth.username')}
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                        className="login-input"
                                        id="signin-email"
                                        autoComplete="username"
                                        autoFocus
                                    />
                                </div>

                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <Lock className="w-4 h-4" />
                                    </div>
                                    <input
                                        type={showPassword ? 'text' : 'password'}
                                        placeholder={t('auth.password')}
                                        value={password}
                                        onChange={(e) => setPassword(e.target.value)}
                                        className="login-input"
                                        id="signin-password"
                                        autoComplete="current-password"
                                    />
                                    <button
                                        type="button"
                                        onClick={() => setShowPassword(!showPassword)}
                                        className="login-eye-btn"
                                        tabIndex={-1}
                                    >
                                        {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                                    </button>
                                </div>

                                <button
                                    type="submit"
                                    disabled={isLoading}
                                    className="login-submit-btn"
                                    id="signin-submit"
                                >
                                    {isLoading ? (
                                        <Loader2 className="w-5 h-5 animate-spin" />
                                    ) : (
                                        <>
                                            <LogIn className="w-5 h-5" />
                                            <span>{t('auth.signIn')}</span>
                                        </>
                                    )}
                                </button>
                            </motion.form>
                        ) : (
                            <motion.form
                                key="signup"
                                initial={{ x: 20, opacity: 0 }}
                                animate={{ x: 0, opacity: 1 }}
                                exit={{ x: -20, opacity: 0 }}
                                transition={{ duration: 0.25 }}
                                onSubmit={handleSignUp}
                                className="login-form"
                            >
                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <User className="w-4 h-4" />
                                    </div>
                                    <input
                                        type="text"
                                        placeholder={t('auth.username')}
                                        value={signupName}
                                        onChange={(e) => setSignupName(e.target.value)}
                                        className="login-input"
                                        id="signup-name"
                                        autoComplete="username"
                                        autoFocus
                                    />
                                </div>

                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <Mail className="w-4 h-4" />
                                    </div>
                                    <input
                                        type="email"
                                        placeholder={t('auth.email')}
                                        value={signupEmail}
                                        onChange={(e) => setSignupEmail(e.target.value)}
                                        className="login-input"
                                        id="signup-email"
                                        autoComplete="email"
                                    />
                                </div>

                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <Lock className="w-4 h-4" />
                                    </div>
                                    <input
                                        type={showPassword ? 'text' : 'password'}
                                        placeholder={t('auth.password')}
                                        value={signupPassword}
                                        onChange={(e) => setSignupPassword(e.target.value)}
                                        className="login-input"
                                        id="signup-password"
                                        autoComplete="new-password"
                                    />
                                    <button
                                        type="button"
                                        onClick={() => setShowPassword(!showPassword)}
                                        className="login-eye-btn"
                                        tabIndex={-1}
                                    >
                                        {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                                    </button>
                                </div>

                                <div className="login-field">
                                    <div className="login-field-icon">
                                        <Lock className="w-4 h-4" />
                                    </div>
                                    <input
                                        type="password"
                                        placeholder={t('auth.confirmPassword')}
                                        value={signupConfirm}
                                        onChange={(e) => setSignupConfirm(e.target.value)}
                                        className="login-input"
                                        style={
                                            passwordsMatch
                                                ? { borderColor: '#22c55e' } // green
                                                : passwordsMismatch
                                                ? { borderColor: '#ef4444' } // red
                                                : undefined
                                        }
                                        id="signup-confirm"
                                        autoComplete="new-password"
                                    />
                                </div>

                                <button
                                    type="submit"
                                    disabled={isLoading}
                                    className="login-submit-btn login-submit-signup"
                                    id="signup-submit"
                                >
                                    {isLoading ? (
                                        <Loader2 className="w-5 h-5 animate-spin" />
                                    ) : (
                                        <>
                                            <UserPlus className="w-5 h-5" />
                                            <span>{t('auth.createAccount')}</span>
                                        </>
                                    )}
                                </button>
                            </motion.form>
                        )}
                    </AnimatePresence>

                    {/* Divider */}
                    <div className="login-divider">
                        <span>{t('auth.orContinueWith')}</span>
                    </div>

                    {/* Fallback SSO Login (redirect-based) */}
                    <button
                        onClick={handleSsoLogin}
                        disabled={isLoading}
                        className="login-sso-btn"
                        id="sso-login"
                    >
                        <Zap className="w-4 h-4" />
                        <span>{t('auth.ssoLogin')}</span>
                    </button>
                </motion.div>

                {/* Footer */}
                <motion.p
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: 0.6 }}
                    className="login-footer"
                >
                    {t('auth.securedBy')}
                </motion.p>
            </div>
        </div>
    );
};
