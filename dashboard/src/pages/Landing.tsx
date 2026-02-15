import { useAuth } from 'react-oidc-context';
import { useTranslation } from 'react-i18next';
import { useTheme } from '../lib/theme';
import { motion } from 'framer-motion';
import { Shield, Zap, Globe, Sun, Moon, Languages, LogIn, ChevronRight } from 'lucide-react';
import clsx from 'clsx';
import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';

export const Landing = () => {
    const auth = useAuth();
    const { t, i18n } = useTranslation();
    const { theme, toggleTheme } = useTheme();
    const isRTL = i18n.language === 'ar';
    const navigate = useNavigate();

    // Redirect to dashboard if already authenticated
    useEffect(() => {
        if (auth.isAuthenticated && !auth.isLoading) {
            navigate('/dashboard');
        }
    }, [auth.isAuthenticated, auth.isLoading, navigate]);

    const toggleLanguage = () => {
        const newLang = i18n.language === 'ar' ? 'en' : 'ar';
        i18n.changeLanguage(newLang);
    };

    const handleLogin = () => {
        navigate('/login');
    };

    const features = [
        {
            icon: Shield,
            title: t('landing.features.security'),
            desc: t('landing.features.securityDesc'),
            color: 'from-blue-500 to-cyan-400',
            glow: 'group-hover:shadow-[0_0_30px_rgba(59,130,246,0.3)]',
        },
        {
            icon: Zap,
            title: t('landing.features.speed'),
            desc: t('landing.features.speedDesc'),
            color: 'from-amber-400 to-orange-500',
            glow: 'group-hover:shadow-[0_0_30px_rgba(251,191,36,0.3)]',
        },
        {
            icon: Globe,
            title: t('landing.features.global'),
            desc: t('landing.features.globalDesc'),
            color: 'from-emerald-400 to-teal-500',
            glow: 'group-hover:shadow-[0_0_30px_rgba(52,211,153,0.3)]',
        },
    ];

    return (
        <div className={clsx('landing-page', isRTL && 'rtl')} dir={isRTL ? 'rtl' : 'ltr'}>
            {/* Floating Controls */}
            <div className="landing-controls">
                <button
                    onClick={toggleLanguage}
                    className="landing-control-btn"
                    aria-label="Toggle Language"
                    id="language-toggle"
                >
                    <Languages className="w-4 h-4" />
                    <span>{i18n.language === 'ar' ? t('common.english') : t('common.arabic')}</span>
                </button>
                <button
                    onClick={toggleTheme}
                    className="landing-control-btn"
                    aria-label="Toggle Theme"
                    id="theme-toggle"
                >
                    {theme === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                    <span>{theme === 'dark' ? t('common.light') : t('common.dark')}</span>
                </button>
            </div>

            {/* Background Effects */}
            <div className="landing-bg-effects">
                <div className="landing-orb landing-orb-1" />
                <div className="landing-orb landing-orb-2" />
                <div className="landing-orb landing-orb-3" />
            </div>

            {/* Content */}
            <div className="landing-content">
                {/* Logo */}
                <motion.div
                    initial={{ scale: 0, rotate: -180 }}
                    animate={{ scale: 1, rotate: 0 }}
                    transition={{ type: 'spring', stiffness: 200, damping: 15, delay: 0.1 }}
                    className="landing-logo"
                >
                    <div className="landing-logo-inner">
                        <Zap className="w-10 h-10 text-white fill-current" />
                    </div>
                    <div className="landing-logo-ring" />
                </motion.div>

                {/* Title */}
                <motion.div
                    initial={{ opacity: 0, y: 30 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ delay: 0.3, duration: 0.6 }}
                    className="text-center"
                >
                    <h1 className="landing-brand">PROMETHEUS</h1>
                    <div className="landing-divider" />
                    <h2 className="landing-hero">{t('landing.hero')}</h2>
                    <p className="landing-subtitle">{t('landing.subtitle')}</p>
                </motion.div>

                {/* Login Button */}
                <motion.div
                    initial={{ opacity: 0, y: 20 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ delay: 0.5, duration: 0.5 }}
                >
                    <button
                        onClick={handleLogin}
                        className="landing-login-btn"
                        id="login-button"
                    >
                        <LogIn className="w-5 h-5" />
                        <span>{t('landing.login')}</span>
                        <ChevronRight className="w-4 h-4 landing-login-arrow" />
                    </button>
                </motion.div>

                {/* Features */}
                <motion.div
                    initial={{ opacity: 0, y: 40 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ delay: 0.7, duration: 0.6 }}
                    className="landing-features"
                >
                    {features.map((feature, i) => (
                        <motion.div
                            key={i}
                            initial={{ opacity: 0, y: 20 }}
                            animate={{ opacity: 1, y: 0 }}
                            transition={{ delay: 0.8 + i * 0.15 }}
                            className={clsx('landing-feature-card group', feature.glow)}
                        >
                            <div className={clsx('landing-feature-icon', `bg-gradient-to-br ${feature.color}`)}>
                                <feature.icon className="w-5 h-5 text-white" />
                            </div>
                            <h3 className="landing-feature-title">{feature.title}</h3>
                            <p className="landing-feature-desc">{feature.desc}</p>
                        </motion.div>
                    ))}
                </motion.div>

                {/* Footer */}
                <motion.p
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: 1.3 }}
                    className="landing-footer"
                >
                    Powered by Spring Boot · Java 21 · PostgreSQL · Redis
                </motion.p>
            </div>
        </div>
    );
};
