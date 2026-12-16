import { useState, type FormEvent } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { TextField } from '../components/TextField';

type FieldErrors = Partial<Record<'fullName' | 'email' | 'password', string>>;

function validate(fullName: string, email: string, password: string): FieldErrors {
  const errors: FieldErrors = {};
  if (!fullName.trim()) {
    errors.fullName = 'Full name is required';
  }
  if (!/^\S+@\S+\.\S+$/.test(email.trim())) {
    errors.email = 'Enter a valid email address';
  }
  if (password.length < 8) {
    errors.password = 'Password must be at least 8 characters';
  }
  return errors;
}

export default function RegisterPage() {
  const { register, isAuthenticated } = useAuth();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);

    // Validate in the browser first for instant feedback; the server validates again
    const errors = validate(fullName, email, password);
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      await register(email, password, fullName);
    } catch (e) {
      if (e instanceof ApiError) {
        setFieldErrors(e.fieldErrors);
        setError(Object.keys(e.fieldErrors).length > 0 ? null : e.message);
      } else {
        setError('Unexpected error');
      }
      setSubmitting(false);
    }
  }

  return (
    <section className="card narrow">
      <h1>Create account</h1>
      <form onSubmit={handleSubmit} noValidate>
        <TextField
          id="fullName"
          label="Full name"
          value={fullName}
          onChange={setFullName}
          autoComplete="name"
          error={fieldErrors.fullName}
        />
        <TextField
          id="email"
          label="Email"
          type="email"
          value={email}
          onChange={setEmail}
          autoComplete="email"
          error={fieldErrors.email}
        />
        <TextField
          id="password"
          label="Password"
          type="password"
          value={password}
          onChange={setPassword}
          autoComplete="new-password"
          error={fieldErrors.password}
        />
        {error && (
          <p role="alert" className="form-error">
            {error}
          </p>
        )}
        <button type="submit" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Create account'}
        </button>
      </form>
      <p className="hint">
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </section>
  );
}
