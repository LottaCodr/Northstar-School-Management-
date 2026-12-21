import { UserRound } from 'lucide-react';
import Modal from './Modal';

const GRADES = ['Grade 5', 'Grade 6', 'Grade 7', 'Grade 8', 'Grade 9', 'Grade 10'];
const CLASSES = ['5A · Green', '6A · Blue', '7A · Gold', '8A · Blue', '9A · Gold', '10A · Silver'];

export default function AddStudentModal({ onClose, onSubmit }) {
  const submit = (e) => {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    onSubmit({
      name: data.get('name').trim(),
      grade: data.get('grade'),
      className: data.get('class'),
      email: data.get('email').trim(),
      dateOfBirth: data.get('dob') || null,
    });
  };

  return (
    <Modal icon={UserRound} title="Add a student" subtitle="Create a new student record in your directory." submitLabel="Add student" onClose={onClose} onSubmit={submit}>
      <label>
        Full name
        <input name="name" autoFocus placeholder="e.g. Jordan Lee" required />
      </label>
      <div className="form-row">
        <label>
          Grade
          <select name="grade">
            {GRADES.map((g) => (
              <option key={g}>{g}</option>
            ))}
          </select>
        </label>
        <label>
          Class
          <select name="class">
            {CLASSES.map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </label>
      </div>
      <label>
        Email address
        <input name="email" type="email" placeholder="student@northstar.edu" />
      </label>
      <label>
        Date of birth <span className="label-hint">optional — powers the birthday automation</span>
        <input name="dob" type="date" />
      </label>
    </Modal>
  );
}
