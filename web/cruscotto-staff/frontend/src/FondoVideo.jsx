import { useEffect, useRef, useState } from 'react';
import './barra.css';

// Sfondo a pieno schermo: public/video/<nome>.mp4 con fotogramma <nome>.jpg.
// Il video è muto: se una regola del PC ne blocca l'avvio, parte al primo clic o con il pulsante.
// Se il file manca resta il fotogramma o uno sfondo scuro.
export default function FondoVideo({ nome }) {
  const rif = useRef(null);
  const [fermo, setFermo] = useState(false);
  const [errore, setErrore] = useState(false);
  const base = import.meta.env.BASE_URL;
  const poster = `${base}video/${nome}.jpg`;

  function avvia() {
    const v = rif.current;
    if (!v) return;
    v.muted = true;
    const p = v.play();
    if (p?.then) p.then(() => setFermo(false)).catch(() => setFermo(true));
  }

  useEffect(() => {
    document.documentElement.classList.add('con-fondo');
    avvia();
    const sblocca = () => avvia();
    window.addEventListener('pointerdown', sblocca, { once: true });
    return () => {
      window.removeEventListener('pointerdown', sblocca);
      document.documentElement.classList.remove('con-fondo');
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <>
      <div className="fondo-video" aria-hidden="true" style={{ backgroundImage: `url(${poster})` }}>
        {!errore && (
          <video ref={rif} src={`${base}video/${nome}.mp4`} poster={poster} autoPlay muted loop playsInline preload="auto" tabIndex={-1}
            onPlaying={() => setFermo(false)}
            onError={(e) => { console.warn('Video di sfondo non riproducibile, codice', e.currentTarget.error?.code); setErrore(true); }} />
        )}
      </div>
      {fermo && !errore && <button type="button" className="fondo-play" onClick={avvia}>▶ Avvia video</button>}
    </>
  );
}
