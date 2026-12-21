import { useCallback, useEffect, useState } from 'react';
import { apiFetch } from './api';

/**
 * Loads an API resource with a sample-data fallback.
 * - On success: live data, demo=false.
 * - On network failure: the mock value, demo=true (the global banner appears too).
 * - On API errors (4xx/5xx): the error is surfaced to the caller.
 *
 * `map` shapes both the API payload and the mock into the same view model.
 */
export function useResource(path, mockValue, { map = (x) => x } = {}) {
  const [data, setData] = useState(() => map(mockValue));
  const [demo, setDemo] = useState(false);
  const [loading, setLoading] = useState(Boolean(path));
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    if (!path) {
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const payload = await apiFetch(path);
      setData(map(payload));
      setDemo(false);
      setError(null);
    } catch (e) {
      if (e.network) {
        setDemo(true);
        setData(map(mockValue));
      } else {
        setError(e);
      }
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [path]);

  useEffect(() => {
    load();
  }, [load]);

  return { data, setData, demo, loading, error, refresh: load };
}
