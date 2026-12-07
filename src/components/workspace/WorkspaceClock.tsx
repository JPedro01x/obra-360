import { useEffect, useState } from 'react';

const formatter = new Intl.DateTimeFormat('pt-BR', { timeStyle: 'medium' });

export function WorkspaceClock() {
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const update = () => setNow(new Date());
    const timer = window.setInterval(update, 1000);
    document.addEventListener('visibilitychange', update);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener('visibilitychange', update);
    };
  }, []);

  return (
    <time className="ws-clock" aria-label="Hora local" dateTime={now.toISOString()}>
      {formatter.format(now)}
    </time>
  );
}
