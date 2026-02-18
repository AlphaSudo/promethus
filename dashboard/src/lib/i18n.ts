import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import LanguageDetector from 'i18next-browser-languagedetector';

const resources = {
    en: {
        translation: {
            // Landing
            'landing.hero': 'The Future of Banking',
            'landing.subtitle': 'Experience next-generation financial services powered by cutting-edge technology. Secure, fast, and intelligent.',
            'landing.login': 'Sign In',
            'landing.features.security': 'Military-Grade Security',
            'landing.features.securityDesc': 'End-to-end encryption with OAuth2 & JWT authentication',
            'landing.features.speed': 'Lightning Fast',
            'landing.features.speedDesc': 'Powered by Java 21 Virtual Threads for instant transactions',
            'landing.features.global': 'Multi-Currency',
            'landing.features.globalDesc': 'Support for USD, EUR, and GBP with real-time conversion',

            // Dashboard
            'nav.dashboard': 'Dashboard',
            'nav.accounts': 'Accounts',
            'nav.transactions': 'Transactions',
            'nav.transfer': 'Transfer',
            'nav.beneficiaries': 'Beneficiaries',
            'nav.settings': 'Settings',
            'nav.admin': 'Admin Panel',
            'nav.signout': 'Sign Out',

            // Home
            'home.greeting': 'Good Evening',
            'home.balance': 'Total Balance',
            'home.recentActivity': 'Recent Activity',
            'home.actions': 'Quick Actions',
            'home.transfer': 'Transfer',
            'home.deposit': 'Deposit',
            'home.withdraw': 'Withdraw',
            'home.systemOnline': 'SYSTEM ONLINE',
            'home.noAccount': 'Setting up your account...',

            // Transactions
            'transactions.title': 'Transaction History',
            'transactions.page': 'Page',
            'transactions.empty': 'No transactions yet',
            'transactions.deposit': 'Deposit',
            'transactions.withdrawal': 'Withdrawal',
            'transactions.transferIn': 'Transfer In',
            'transactions.transferOut': 'Transfer Out',

            // Transfer
            'transfer.title': 'Initiate Transfer',
            'transfer.recipient': 'Recipient Account ID',
            'transfer.amount': 'Amount',
            'transfer.message': 'Message (Optional)',
            'transfer.confirm': 'Confirm Transfer',
            'transfer.processing': 'Processing...',
            'transfer.complete': 'Transfer Complete',
            'transfer.redirecting': 'Redirecting to dashboard...',
            'transfer.available': 'Available Balance',

            // Settings
            'settings.title': 'Settings',
            'settings.profile': 'Profile',
            'settings.email': 'Email',
            'settings.accountId': 'Account ID',
            'settings.status': 'Status',
            'settings.currency': 'Currency',
            'settings.security': 'Security',
            'settings.authenticatedVia': 'Authenticated via Casdoor',
            'settings.language': 'Language',
            'settings.theme': 'Theme',

            // Modals
            'modal.deposit': 'Add Funds',
            'modal.withdraw': 'Withdraw Cash',
            'modal.amount': 'Amount',
            'modal.description': 'Description (Optional)',
            'modal.cancel': 'Cancel',
            'modal.confirm': 'Confirm',
            'modal.processing': 'Processing...',

            // Admin
            'admin.title': 'Admin Dashboard',
            'admin.totalAccounts': 'Total Accounts',
            'admin.activeAccounts': 'Active Accounts',
            'admin.totalBalance': 'Total Balance',
            'admin.recentAccounts': 'Recent Accounts',
            'admin.manageUsers': 'Manage Users',
            'admin.systemHealth': 'System Health',
            'admin.healthy': 'Healthy',

            // 404
            'notfound.title': 'Page Not Found',
            'notfound.description': 'The page you are looking for does not exist or has been moved. Please check the URL or return to the dashboard.',

            // Toasts
            'toast.depositSuccess': 'Deposit Successful',
            'toast.depositSuccessDesc': '{{amount}} has been added to your account',
            'toast.withdrawSuccess': 'Withdrawal Successful',
            'toast.withdrawSuccessDesc': '{{amount}} has been withdrawn from your account',
            'toast.transferSuccess': 'Transfer Successful',
            'toast.transferSuccessDesc': '{{amount}} has been sent to {{recipient}}',
            'toast.error': 'Operation Failed',

            // Validation
            'validation.amountRequired': 'Please enter an amount',
            'validation.amountPositive': 'Amount must be greater than zero',
            'validation.recipientRequired': 'Recipient account ID is required',
            'validation.recipientFormat': 'Invalid account ID format (UUID required)',

            // Auth
            'auth.signIn': 'Sign In',
            'auth.signUp': 'Sign Up',
            'auth.username': 'Username',
            'auth.emailOrUsername': 'Email or Username',
            'auth.email': 'Email Address',
            'auth.password': 'Password',
            'auth.confirmPassword': 'Confirm Password',
            'auth.fullName': 'Full Name',
            'auth.createAccount': 'Create Account',
            'auth.orContinueWith': 'or continue with',
            'auth.ssoLogin': 'Casdoor SSO',
            'auth.brandSubtitle': 'Cyber Banking Platform',
            'auth.securedBy': 'Secured by Casdoor · OAuth2 · PKCE',
            'auth.loginFailed': 'Login failed. Please try again.',
            'auth.signupFailed': 'Sign up failed. Please try again.',
            'auth.passwordMismatch': 'Passwords do not match',
            'auth.passwordTooShort': 'Password must be at least 6 characters',

            // Common
            'common.loading': 'Loading...',
            'common.error': 'Error',
            'common.retry': 'Retry',
            'common.back': 'Back',
            'common.save': 'Save',
            'common.dark': 'Dark',
            'common.light': 'Light',
            'common.english': 'English',
            'common.arabic': 'العربية',
        },
    },
    ar: {
        translation: {
            // Landing
            'landing.hero': 'مستقبل الخدمات المصرفية',
            'landing.subtitle': 'اختبر خدمات مالية من الجيل التالي مدعومة بأحدث التقنيات. آمنة وسريعة وذكية.',
            'landing.login': 'تسجيل الدخول',
            'landing.features.security': 'أمان بمستوى عسكري',
            'landing.features.securityDesc': 'تشفير شامل مع مصادقة OAuth2 و JWT',
            'landing.features.speed': 'سرعة البرق',
            'landing.features.speedDesc': 'مدعوم بخيوط جافا 21 الافتراضية لمعاملات فورية',
            'landing.features.global': 'متعدد العملات',
            'landing.features.globalDesc': 'دعم للدولار واليورو والجنيه الإسترليني مع تحويل فوري',

            // Dashboard
            'nav.dashboard': 'لوحة التحكم',
            'nav.accounts': 'الحسابات',
            'nav.transactions': 'المعاملات',
            'nav.transfer': 'تحويل',
            'nav.beneficiaries': 'المستفيدون',
            'nav.settings': 'الإعدادات',
            'nav.admin': 'لوحة الإدارة',
            'nav.signout': 'تسجيل الخروج',

            // Home
            'home.greeting': 'مساء الخير',
            'home.balance': 'الرصيد الإجمالي',
            'home.recentActivity': 'النشاط الأخير',
            'home.actions': 'إجراءات سريعة',
            'home.transfer': 'تحويل',
            'home.deposit': 'إيداع',
            'home.withdraw': 'سحب',
            'home.systemOnline': 'النظام متصل',
            'home.noAccount': 'جاري إعداد حسابك...',

            // Transactions
            'transactions.title': 'سجل المعاملات',
            'transactions.page': 'صفحة',
            'transactions.empty': 'لا توجد معاملات بعد',
            'transactions.deposit': 'إيداع',
            'transactions.withdrawal': 'سحب',
            'transactions.transferIn': 'تحويل وارد',
            'transactions.transferOut': 'تحويل صادر',

            // Transfer
            'transfer.title': 'بدء تحويل',
            'transfer.recipient': 'رقم حساب المستلم',
            'transfer.amount': 'المبلغ',
            'transfer.message': 'رسالة (اختياري)',
            'transfer.confirm': 'تأكيد التحويل',
            'transfer.processing': 'جاري المعالجة...',
            'transfer.complete': 'تم التحويل بنجاح',
            'transfer.redirecting': 'جاري التحويل إلى لوحة التحكم...',
            'transfer.available': 'الرصيد المتاح',

            // Settings
            'settings.title': 'الإعدادات',
            'settings.profile': 'الملف الشخصي',
            'settings.email': 'البريد الإلكتروني',
            'settings.accountId': 'رقم الحساب',
            'settings.status': 'الحالة',
            'settings.currency': 'العملة',
            'settings.security': 'الأمان',
            'settings.authenticatedVia': 'تم المصادقة عبر Casdoor',
            'settings.language': 'اللغة',
            'settings.theme': 'المظهر',

            // Modals
            'modal.deposit': 'إضافة أموال',
            'modal.withdraw': 'سحب نقدي',
            'modal.amount': 'المبلغ',
            'modal.description': 'الوصف (اختياري)',
            'modal.cancel': 'إلغاء',
            'modal.confirm': 'تأكيد',
            'modal.processing': 'جاري المعالجة...',

            // Admin
            'admin.title': 'لوحة الإدارة',
            'admin.totalAccounts': 'إجمالي الحسابات',
            'admin.activeAccounts': 'الحسابات النشطة',
            'admin.totalBalance': 'الرصيد الإجمالي',
            'admin.recentAccounts': 'الحسابات الأخيرة',
            'admin.manageUsers': 'إدارة المستخدمين',
            'admin.systemHealth': 'صحة النظام',
            'admin.healthy': 'سليم',

            // 404
            'notfound.title': 'الصفحة غير موجودة',
            'notfound.description': 'الصفحة التي تبحث عنها غير موجودة أو تم نقلها. يرجى التحقق من الرابط أو العودة إلى لوحة التحكم.',

            // Toasts
            'toast.depositSuccess': 'تم الإيداع بنجاح',
            'toast.depositSuccessDesc': 'تمت إضافة {{amount}} إلى حسابك',
            'toast.withdrawSuccess': 'تم السحب بنجاح',
            'toast.withdrawSuccessDesc': 'تم سحب {{amount}} من حسابك',
            'toast.transferSuccess': 'تم التحويل بنجاح',
            'toast.transferSuccessDesc': 'تم إرسال {{amount}} إلى {{recipient}}',
            'toast.error': 'فشلت العملية',

            // Validation
            'validation.amountRequired': 'الرجاء إدخال المبلغ',
            'validation.amountPositive': 'يجب أن يكون المبلغ أكبر من الصفر',
            'validation.recipientRequired': 'رقم حساب المستلم مطلوب',
            'validation.recipientFormat': 'صيغة رقم الحساب غير صحيحة (UUID مطلوب)',

            // Auth
            'auth.signIn': 'تسجيل الدخول',
            'auth.signUp': 'إنشاء حساب',
            'auth.username': 'اسم المستخدم',
            'auth.emailOrUsername': 'البريد الإلكتروني أو اسم المستخدم',
            'auth.email': 'البريد الإلكتروني',
            'auth.password': 'كلمة المرور',
            'auth.confirmPassword': 'تأكيد كلمة المرور',
            'auth.fullName': 'الاسم الكامل',
            'auth.createAccount': 'إنشاء حساب',
            'auth.orContinueWith': 'أو تابع باستخدام',
            'auth.ssoLogin': 'Casdoor SSO',
            'auth.brandSubtitle': 'منصة الخدمات المصرفية السيبرانية',
            'auth.securedBy': 'مؤمّن بواسطة Casdoor · OAuth2 · PKCE',
            'auth.loginFailed': 'فشل تسجيل الدخول. حاول مرة أخرى.',
            'auth.signupFailed': 'فشل إنشاء الحساب. حاول مرة أخرى.',
            'auth.passwordMismatch': 'كلمات المرور غير متطابقة',
            'auth.passwordTooShort': 'يجب أن تكون كلمة المرور 6 أحرف على الأقل',

            // Common
            'common.loading': 'جاري التحميل...',
            'common.error': 'خطأ',
            'common.retry': 'إعادة المحاولة',
            'common.back': 'رجوع',
            'common.save': 'حفظ',
            'common.dark': 'داكن',
            'common.light': 'فاتح',
            'common.english': 'English',
            'common.arabic': 'العربية',
        },
    },
};

i18n
    .use(LanguageDetector)
    .use(initReactI18next)
    .init({
        resources,
        fallbackLng: 'en',
        interpolation: {
            escapeValue: false,
        },
        detection: {
            order: ['localStorage', 'navigator'],
            caches: ['localStorage'],
        },
    });

export default i18n;
