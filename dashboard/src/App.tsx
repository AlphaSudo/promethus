import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from 'react-oidc-context';
import { Toaster, toast } from 'sonner';
import { useEffect, useMemo, Suspense, lazy } from 'react';

import { DashboardLayout } from './components/layout/DashboardLayout';
import { ProtectedRoute } from './components/ProtectedRoute';

import { oidcConfig, cacheOidcMetadata } from './lib/auth';
import { ThemeProvider } from './lib/theme';
import { setAuthToken, registerErrorHandler, registerTokenRefresher } from './lib/api';
import './lib/i18n';

// ── Lazy-load pages for faster initial bundle ────────────────────────
const Landing = lazy(() => import('./pages/Landing').then(m => ({ default: m.Landing })));
const Login = lazy(() => import('./pages/Login').then(m => ({ default: m.Login })));
const Home = lazy(() => import('./pages/Home').then(m => ({ default: m.Home })));
const Transactions = lazy(() => import('./pages/Transactions').then(m => ({ default: m.Transactions })));
const Transfer = lazy(() => import('./pages/Transfer').then(m => ({ default: m.Transfer })));
const Accounts = lazy(() => import('./pages/Accounts').then(m => ({ default: m.Accounts })));
const Beneficiaries = lazy(() => import('./pages/Beneficiaries').then(m => ({ default: m.Beneficiaries })));
const Settings = lazy(() => import('./pages/Settings').then(m => ({ default: m.Settings })));
const Admin = lazy(() => import('./pages/Admin').then(m => ({ default: m.Admin })));
const NotFound = lazy(() => import('./pages/NotFound').then(m => ({ default: m.NotFound })));

// ── Loading Spinner ──────────────────────────────────────────────────
const PageSpinner = () => (
  <div className="min-h-screen flex items-center justify-center" style={{ backgroundColor: 'var(--bg-primary)' }}>
    <div className="relative w-16 h-16">
      <div className="absolute inset-0 border-4 rounded-full animate-[spin_3s_linear_infinite]" style={{ borderColor: 'var(--accent-blue)', opacity: 0.2 }} />
      <div className="absolute inset-0 border-t-4 rounded-full animate-[spin_1s_linear_infinite]" style={{ borderColor: 'var(--accent-blue)' }} />
    </div>
  </div>
);

// Create a client with optimized settings
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      staleTime: 1000 * 60 * 5, // 5 minutes
      retry: 1,
      // gcTime is already default 5 min
    },
  },
});

function AuthHandler({ children }: { children: React.ReactNode }) {
  const auth = useAuth();

  // Set token SYNCHRONOUSLY during render — before any children mount or queries fire.
  useMemo(() => {
    if (auth.isAuthenticated && auth.user?.access_token) {
      setAuthToken(auth.user.access_token);
      // Cache OIDC metadata for faster subsequent loads
      cacheOidcMetadata();
    } else {
      setAuthToken(null);
    }
  }, [auth.isAuthenticated, auth.user?.access_token]);

  useEffect(() => {
    // Register token refresher for 401 auto-retry
    registerTokenRefresher(async () => {
      try {
        const user = await auth.signinSilent();
        if (user?.access_token) {
          setAuthToken(user.access_token);
          return user.access_token;
        }
      } catch (err) {
        console.error('Silent token refresh failed, redirecting to login:', err);
        auth.signinRedirect();
      }
      return null;
    });
  }, [auth]);

  useEffect(() => {
    // Handle access token expiring event
    const handleExpiring = () => {
      console.log('Access token expiring soon, will auto-renew...');
    };

    auth.events?.addAccessTokenExpiring(handleExpiring);
    return () => auth.events?.removeAccessTokenExpiring(handleExpiring);
  }, [auth.events]);

  useEffect(() => {
    // Register global error handler
    registerErrorHandler((msg) => {
      toast.error('System Error', {
        description: msg,
        duration: 5000,
        style: { background: '#121225', color: '#ff4d4d', borderColor: '#ff4d4d' }
      });
    });
  }, []);

  return <>{children}</>;
}

function RootRoute() {
  const auth = useAuth();

  // While auth is loading, show spinner
  if (auth.isLoading) {
    return <PageSpinner />;
  }

  // If authenticated, go to dashboard
  if (auth.isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  // If not authenticated, go to welcome
  return <Navigate to="/welcome" replace />;
}

function App() {
  return (
    <ThemeProvider>
      <AuthProvider {...oidcConfig}>
        <QueryClientProvider client={queryClient}>
          <BrowserRouter>
            <AuthHandler>
              <Toaster position="top-right" theme="dark" richColors />
              <Suspense fallback={<PageSpinner />}>
                <Routes>
                  {/* Root route - decides where to go based on auth state */}
                  <Route path="/" element={<RootRoute />} />

                  {/* Public routes */}
                  <Route path="/welcome" element={<Landing />} />
                  <Route path="/login" element={<Login />} />

                  {/* Protected routes — Dashboard */}
                  <Route element={<DashboardLayout />}>
                    <Route path="/dashboard" element={
                      <ProtectedRoute>
                        <Home />
                      </ProtectedRoute>
                    } />
                    <Route path="/transactions" element={
                      <ProtectedRoute>
                        <Transactions />
                      </ProtectedRoute>
                    } />
                    <Route path="/accounts" element={
                      <ProtectedRoute>
                        <Accounts />
                      </ProtectedRoute>
                    } />
                    <Route path="/beneficiaries" element={
                      <ProtectedRoute>
                        <Beneficiaries />
                      </ProtectedRoute>
                    } />
                    <Route path="/transfer" element={
                      <ProtectedRoute>
                        <Transfer />
                      </ProtectedRoute>
                    } />
                    <Route path="/settings" element={
                      <ProtectedRoute>
                        <Settings />
                      </ProtectedRoute>
                    } />
                    <Route path="/admin" element={
                      <ProtectedRoute>
                        <Admin />
                      </ProtectedRoute>
                    } />
                  </Route>

                  {/* Catch-all */}
                  <Route path="*" element={<NotFound />} />
                </Routes>
              </Suspense>
            </AuthHandler>
          </BrowserRouter>
        </QueryClientProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;
