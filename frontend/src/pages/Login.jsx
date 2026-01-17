import { useState } from 'react';
import { useNavigate } from 'react-router-dom';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const navigate = useNavigate();

  const handleLogin = (e) => {
    e.preventDefault();
    // Mock Login Logic for Deliverable 1
    // Requirement: "For this deliverable, you can use the test merchant credentials directly... Email: test@example.com"
    if (email === 'test@example.com') {
        // Fetch test merchant credentials to store in local storage
        fetch('http://localhost:8000/api/v1/test/merchant')
            .then(res => res.json())
            .then(data => {
                localStorage.setItem('api_key', data.api_key); 
                // Note: Test endpoint doesn't return secret usually for security, but for this mock we need it.
                // If test endpoint doesn't return secret, we hardcode it for the "mock" login.
                // Requirement say: "Login Credentials... Email: test@example.com... The dashboard should display the merchant's API credentials after login."
                // Since test endpoint usually only returns public info, let's hardcode the known secret for the specific mock email.
                localStorage.setItem('api_secret', 'secret_test_xyz789'); 
                navigate('/');
            })
            .catch(err => {
                alert('Failed to fetch test merchant');
            });
    } else {
        alert('Invalid Credentials. Use test@example.com');
    }
  };

  return (
    <div className="login-container">
      <div className="card">
        <h2>Merchant Login</h2>
        <form data-test-id="login-form" onSubmit={handleLogin}>
          <div className="form-group">
            <label>Email</label>
            <input 
              data-test-id="email-input"
              type="email" 
              value={email} 
              onChange={(e) => setEmail(e.target.value)} 
              placeholder="Email"
              required 
            />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input 
              data-test-id="password-input"
              type="password" 
              value={password} 
              onChange={(e) => setPassword(e.target.value)} 
              placeholder="Password"
              required 
            />
          </div>
          <button data-test-id="login-button" type="submit">Login</button>
        </form>
      </div>
    </div>
  );
}
