import './barra.css';
import FondoVideo from './FondoVideo.jsx';

// Pagina con il video a pieno schermo dietro il contenuto. Con "area" aggiunge la barra per tornare alla home.
export default function PaginaConFondo({ video, area, children }) {
  return (
    <>
      <FondoVideo nome={video} />
      {area && (
        <nav className="barra-area" aria-label="Navigazione">
          <div className="barra-area-corpo">
            <a href="#/">← ARCADE Milano</a>
            <span>{area}</span>
          </div>
        </nav>
      )}
      <div className="strato">{children}</div>
    </>
  );
}
