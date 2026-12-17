import './obra-loading.css';
import { BrandMark } from './BrandMark';

export function ObraLoading({ message = 'Carregando Obra360…', fullPage = false }) {
  return (
    <section className={`obra-loading${fullPage ? ' obra-loading--page' : ''}`} role="status">
      <div className="obra-loading__brand" aria-hidden="true">
        <BrandMark /> Obra360
      </div>
      <div className="obra-loading__track" aria-hidden="true" />
      <p>{message}</p>
    </section>
  );
}
