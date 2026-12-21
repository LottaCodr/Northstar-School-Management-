import { useMemo, useState } from 'react';
import { Plus, WalletCards, ReceiptText } from 'lucide-react';
import Modal from '../components/Modal';
import EmptyState from '../components/EmptyState';
import StatusBadge from '../components/StatusBadge';
import { useResource } from '../lib/useResource';
import { mockDashboard, mockInvoices, mockPayments, mockStudents } from '../lib/mock';
import { apiFetch } from '../lib/api';
import { formatDate, formatMoney, titleCase } from '../lib/format';

export default function Finance({ notify, user }) {
  const { data: dashboard } = useResource('/api/v1/dashboard', mockDashboard);
  const { data: invoices, setData: setInvoices, demo, refresh: refreshInvoices } = useResource('/api/v1/invoices?page=0&size=100', mockInvoices, {
    map: (d) => d.content ?? d,
  });
  const { data: payments, setData: setPayments, refresh: refreshPayments } = useResource('/api/v1/payments?page=0&size=100', mockPayments, {
    map: (d) => d.content ?? d,
  });
  const [payingId, setPayingId] = useState(null);
  const { data: students } = useResource('/api/v1/students?page=0&size=100', mockStudents, {
    map: (d) => (d.content ?? d),
  });
  const [modal, setModal] = useState(null); // 'invoice' | 'payment'
  const [tab, setTab] = useState('Invoices');
  const canEdit = user && ['FINANCE', 'ADMIN'].includes(user.role);

  const studentName = useMemo(() => {
    const map = new Map(students.map((s) => [s.id, `${s.firstName} ${s.lastName}`]));
    return (id) => map.get(id) ?? 'Unknown student';
  }, [students]);

  const nextInvoiceNumber = `INV-${1000 + invoices.length + 1}`;
  const nextReceiptNumber = `NS-RCPT-${String(payments.length + 1).padStart(4, '0')}`;

  const payOnline = async (invoice) => {
    setPayingId(invoice.id);
    try {
      const session = await apiFetch('/api/v1/payments/checkout', { method: 'POST', body: { invoiceId: invoice.id } });
      // Mock gateway: hosted checkout + provider webhook are simulated server-side.
      const payment = await apiFetch('/api/v1/payments/mock/complete', { method: 'POST', body: { reference: session.reference } });
      notify(`Online payment confirmed — receipt ${payment.receiptNumber}`);
      refreshInvoices();
      refreshPayments();
    } catch (err) {
      notify(err.network ? 'Demo mode — connect the API to run online checkout' : err.message);
    } finally {
      setPayingId(null);
    }
  };

  const onCreateInvoice = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const body = {
      invoiceNumber: data.get('invoiceNumber').trim(),
      studentId: data.get('studentId'),
      description: data.get('description').trim(),
      amount: Number(data.get('amount')),
      currency: 'NGN',
      dueDate: data.get('dueDate'),
    };
    try {
      const saved = await apiFetch('/api/v1/invoices', { method: 'POST', body });
      setInvoices((rows) => [saved, ...rows]);
      notify(`Invoice ${saved.invoiceNumber} issued`);
    } catch (err) {
      if (err.network) {
        setInvoices((rows) => [{ id: `local-${Date.now()}`, amountPaid: 0, status: 'ISSUED', issuedAt: new Date().toISOString(), ...body }, ...rows]);
        notify('Invoice added (demo mode)');
      } else notify(err.status === 403 ? 'Only finance staff and admins can issue invoices' : err.message);
    }
    setModal(null);
  };

  const onRecordPayment = async (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const invoiceId = data.get('invoiceId');
    const body = {
      studentId: data.get('studentId'),
      invoiceId: invoiceId || null,
      receiptNumber: data.get('receiptNumber').trim(),
      description: data.get('description').trim(),
      amount: Number(data.get('amount')),
    };
    try {
      const saved = await apiFetch('/api/v1/payments', { method: 'POST', body });
      setPayments((rows) => [saved, ...rows]);
      notify(`Payment ${saved.receiptNumber} recorded`);
    } catch (err) {
      if (err.network) {
        setPayments((rows) => [
          { id: `local-${Date.now()}`, studentName: studentName(body.studentId), currency: 'NGN', status: 'PAID', paidAt: new Date().toISOString(), ...body },
          ...rows,
        ]);
        notify('Payment recorded (demo mode)');
      } else notify(err.status === 403 ? 'Only finance staff and admins can record payments' : err.message);
    }
    setModal(null);
  };

  return (
    <>
      <div className="welcome-row">
        <div>
          <div className="eyebrow">SCHOOL OPERATIONS</div>
          <h1>Finance overview</h1>
          <p className="welcome-sub">Invoices, collections, and balances — every record audit-logged.</p>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <button className="outline-btn" onClick={() => setModal('invoice')} disabled={!canEdit} title={canEdit ? '' : 'Finance/admin only'}>
            <Plus size={14} /> New invoice
          </button>
          <button className="primary-btn" onClick={() => setModal('payment')} disabled={!canEdit} title={canEdit ? '' : 'Finance/admin only'}>
            <Plus size={16} /> Record payment
          </button>
        </div>
      </div>

      <div className="module-kpis">
        <div className="mini-stat">
          <span>Invoiced</span>
          <b>{formatMoney(dashboard.totalInvoiced, dashboard.currency)}</b>
          <small>All issued charges</small>
        </div>
        <div className="mini-stat">
          <span>Collected</span>
          <b>{formatMoney(dashboard.totalCollected, dashboard.currency)}</b>
          <small>All paid payments</small>
        </div>
        <div className="mini-stat">
          <span>Outstanding</span>
          <b>{formatMoney(dashboard.outstanding, dashboard.currency)}</b>
          <small>{demo ? 'Sample data' : 'Awaiting collection'}</small>
        </div>
      </div>

      <section className="panel module-panel">
        <div className="directory-heading">
          <div>
            <h2>{tab === 'Invoices' ? 'Invoices' : 'Payments'}</h2>
            <p>{tab === 'Invoices' ? 'Charges issued to students' : 'Money received, with receipts'}</p>
          </div>
          <div className="directory-tools">
            <div className="segmented">
              {['Invoices', 'Payments'].map((t) => (
                <button key={t} className={tab === t ? 'selected' : ''} onClick={() => setTab(t)}>
                  {t}
                </button>
              ))}
            </div>
          </div>
        </div>
        <div className="table-scroll">
          {tab === 'Invoices' && (
            <table>
              <thead>
                <tr>
                  <th>INVOICE</th>
                  <th>STUDENT</th>
                  <th>AMOUNT</th>
                  <th>PAID</th>
                  <th>DUE</th>
                  <th>STATUS</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {invoices.map((inv) => (
                  <tr key={inv.id}>
                    <td>
                      <div className="grade-cell">
                        <b>{inv.invoiceNumber}</b>
                        <span>{inv.description}</span>
                      </div>
                    </td>
                    <td className="id-cell">{studentName(inv.studentId)}</td>
                    <td className="id-cell">{formatMoney(inv.amount, inv.currency)}</td>
                    <td className="id-cell">{formatMoney(inv.amountPaid, inv.currency)}</td>
                    <td className="id-cell">{formatDate(inv.dueDate)}</td>
                    <td>
                      <StatusBadge status={titleCase(inv.status)} />
                    </td>
                    <td>
                      {canEdit && ['ISSUED', 'PARTIALLY_PAID'].includes(inv.status) && (
                        <button className="text-button" disabled={payingId === inv.id} onClick={() => payOnline(inv)}>
                          <WalletCards size={13} /> {payingId === inv.id ? 'Processing…' : 'Pay online'}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {tab === 'Payments' && (
            <table>
              <thead>
                <tr>
                  <th>RECEIPT</th>
                  <th>STUDENT</th>
                  <th>DESCRIPTION</th>
                  <th>AMOUNT</th>
                  <th>DATE</th>
                  <th>STATUS</th>
                </tr>
              </thead>
              <tbody>
                {payments.map((p) => (
                  <tr key={p.id}>
                    <td className="id-cell">{p.receiptNumber}</td>
                    <td>
                      <b style={{ fontSize: 10, color: '#37433d' }}>{p.studentName ?? studentName(p.studentId)}</b>
                    </td>
                    <td className="id-cell">{p.description}</td>
                    <td className="id-cell">{formatMoney(p.amount, p.currency)}</td>
                    <td className="id-cell">{formatDate(p.paidAt)}</td>
                    <td>
                      <StatusBadge status={titleCase(p.status)} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {((tab === 'Invoices' && invoices.length === 0) || (tab === 'Payments' && payments.length === 0)) && (
            <EmptyState title={`No ${tab.toLowerCase()} yet`} hint={canEdit ? 'Create one with the buttons above.' : 'Finance staff manage these records.'} />
          )}
        </div>
        <div className="table-footer">
          <span>
            Showing <b>{tab === 'Invoices' ? invoices.length : payments.length}</b> records
          </span>
        </div>
      </section>
      <div className="module-hint">
        <WalletCards size={17} />
        <span>
          <b>Finance snapshot</b> &nbsp;Payments linked to an invoice automatically update its balance and status. This
          MVP records transactions only — connect a payment gateway before collecting real funds.
        </span>
      </div>

      {modal === 'invoice' && (
        <Modal icon={ReceiptText} title="New invoice" subtitle="Issue a charge to a student." submitLabel="Issue invoice" onClose={() => setModal(null)} onSubmit={onCreateInvoice}>
          <div className="form-row">
            <label>
              Invoice number
              <input name="invoiceNumber" defaultValue={nextInvoiceNumber} required />
            </label>
            <label>
              Due date
              <input name="dueDate" type="date" required />
            </label>
          </div>
          <label>
            Student
            <select name="studentId">
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.firstName} {s.lastName} ({s.studentNumber})
                </option>
              ))}
            </select>
          </label>
          <label>
            Description
            <input name="description" placeholder="Term 1 tuition" required />
          </label>
          <label>
            Amount (NGN)
            <input name="amount" type="number" min="1" step="0.01" placeholder="125000" required />
          </label>
        </Modal>
      )}
      {modal === 'payment' && (
        <Modal icon={WalletCards} title="Record payment" subtitle="Log a received payment with a receipt number." submitLabel="Record payment" onClose={() => setModal(null)} onSubmit={onRecordPayment}>
          <div className="form-row">
            <label>
              Receipt number
              <input name="receiptNumber" defaultValue={nextReceiptNumber} required />
            </label>
            <label>
              Amount (NGN)
              <input name="amount" type="number" min="1" step="0.01" required />
            </label>
          </div>
          <label>
            Student
            <select name="studentId">
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.firstName} {s.lastName} ({s.studentNumber})
                </option>
              ))}
            </select>
          </label>
          <label>
            Apply to invoice (optional)
            <select name="invoiceId" defaultValue="">
              <option value="">— No invoice —</option>
              {invoices
                .filter((inv) => inv.status !== 'PAID' && inv.status !== 'CANCELLED')
                .map((inv) => (
                  <option key={inv.id} value={inv.id}>
                    {inv.invoiceNumber} · {studentName(inv.studentId)} · {formatMoney(Number(inv.amount) - Number(inv.amountPaid), inv.currency)} left
                  </option>
                ))}
            </select>
          </label>
          <label>
            Description
            <input name="description" placeholder="Term 1 tuition" required />
          </label>
        </Modal>
      )}
    </>
  );
}
