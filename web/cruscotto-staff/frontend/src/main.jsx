import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App.jsx';
import Home from './home/Home.jsx';
import PortaleEspositore from './portale/PortaleEspositore.jsx';
import PaginaConFondo from './BarraArea.jsx';
import './App.css';

// / = home ARCADE Milano, /#/staff = cruscotto staff (invariato), /#/portale = portale espositore.
const hash = window.location.hash;
const Cruscotto = () => (<PaginaConFondo area="Staff in fiera" video="fiera"><App /></PaginaConFondo>);
const Portale = () => (<PaginaConFondo area="Area espositori" video="fiera"><PortaleEspositore /></PaginaConFondo>);
const PaginaHome = () => (<PaginaConFondo video="ingressi"><Home /></PaginaConFondo>);
const Pagina = hash.startsWith('#/portale') ? Portale : hash.startsWith('#/staff') ? Cruscotto : PaginaHome;
window.addEventListener('hashchange', () => window.location.reload());

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <Pagina />
  </StrictMode>,
);
