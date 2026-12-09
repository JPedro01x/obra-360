import { useEffect, useRef, useState } from 'react';
import { onWorkspaceChange, onWorkspaceResync } from '../services/realtime';

/** Returns a revision that active data views can include in their fetch effect dependencies. */
export function useWorkspaceRefresh(): number {
  const [revision, setRevision] = useState(0);
  const pendingRefresh = useRef<number | null>(null);
  useEffect(() => {
    const flush = () => {
      if (pendingRefresh.current !== null) {
        window.clearTimeout(pendingRefresh.current);
        pendingRefresh.current = null;
      }
      setRevision((value) => value + 1);
    };
    const changed = onWorkspaceChange(() => {
      if (pendingRefresh.current !== null) window.clearTimeout(pendingRefresh.current);
      pendingRefresh.current = window.setTimeout(flush, 150);
    });
    // A reconnect means events may have been missed; refresh immediately.
    const resynced = onWorkspaceResync(flush);
    return () => {
      changed();
      resynced();
      if (pendingRefresh.current !== null) window.clearTimeout(pendingRefresh.current);
      pendingRefresh.current = null;
    };
  }, []);
  return revision;
}
