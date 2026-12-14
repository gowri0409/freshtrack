import { useEffect, useRef } from 'react';
import { useAuth } from '../context/AuthContext';

declare global {
  interface Window {
    google?: {
      accounts: {
        id: {
          initialize: (opts: { client_id: string; callback: (r: { credential: string }) => void }) => void;
          renderButton: (el: HTMLElement, opts: Record<string, unknown>) => void;
        };
      };
    };
  }
}

const SCRIPT_SRC = 'https://accounts.google.com/gsi/client';

function loadGoogleScript(): Promise<void> {
  if (window.google?.accounts) return Promise.resolve();
  return new Promise((resolve, reject) => {
    let s = document.querySelector<HTMLScriptElement>(`script[src="${SCRIPT_SRC}"]`);
    if (!s) {
      s = document.createElement('script');
      s.src = SCRIPT_SRC;
      s.async = true;
      document.head.appendChild(s);
    }
    s.addEventListener('load', () => resolve());
    s.addEventListener('error', () => reject(new Error('Could not load Google sign-in')));
  });
}

/**
 * Google's official "Sign in with Google" button. Shown only when the backend has a
 * GOOGLE_CLIENT_ID configured (see /api/auth/config).
 */
export default function GoogleSignInButton({ onError, text = 'signin_with' }: { onError: (msg: string) => void; text?: string }) {
  const { config, loginWithGoogle } = useAuth();
  const ref = useRef<HTMLDivElement>(null);
  const clientId = config.googleClientId;
  // Keep the latest callbacks in refs so the Google button is rendered only once.
  const loginRef = useRef(loginWithGoogle);
  const errorRef = useRef(onError);
  loginRef.current = loginWithGoogle;
  errorRef.current = onError;

  useEffect(() => {
    if (!clientId) return;
    let cancelled = false;
    loadGoogleScript()
      .then(() => {
        if (cancelled || !ref.current || !window.google) return;
        window.google.accounts.id.initialize({
          client_id: clientId,
          callback: ({ credential }) => {
            loginRef.current(credential).catch((err) => {
              errorRef.current(err?.response?.data?.message ?? 'Google sign-in failed');
            });
          },
        });
        window.google.accounts.id.renderButton(ref.current, {
          theme: 'outline', size: 'large', shape: 'pill', text, width: 320, logo_alignment: 'center',
        });
      })
      .catch((e: Error) => errorRef.current(e.message));
    return () => {
      cancelled = true;
    };
  }, [clientId, text]);

  if (!clientId) return null;

  return (
    <>
      <div className="my-5 flex items-center gap-3 text-xs font-medium uppercase tracking-wider text-stone-400">
        <span className="h-px flex-1 bg-stone-200" /> or <span className="h-px flex-1 bg-stone-200" />
      </div>
      <div ref={ref} className="flex min-h-[44px] justify-center" />
    </>
  );
}
