import { X } from 'lucide-react';

export default function Modal({ icon: Icon, title, subtitle, submitLabel = 'Save', onClose, onSubmit, children }) {
  return (
    <div
      className="modal-backdrop"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <form className="modal" onSubmit={onSubmit}>
        <div className="modal-top">
          <div>
            <div className="modal-icon">{Icon && <Icon size={19} />}</div>
            <h2>{title}</h2>
            {subtitle && <p>{subtitle}</p>}
          </div>
          <button type="button" className="icon-btn" aria-label="Close" onClick={onClose}>
            <X size={18} />
          </button>
        </div>
        {children}
        <div className="modal-actions">
          <button type="button" className="outline-btn" onClick={onClose}>
            Cancel
          </button>
          <button className="primary-btn" type="submit">
            {submitLabel}
          </button>
        </div>
      </form>
    </div>
  );
}
