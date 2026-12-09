const loginForm = document.querySelector('#loginForm');
const loginMessage = document.querySelector('#loginMessage');
const loginSubmit = loginForm.querySelector('button[type="submit"]');
const API_BASE = window.location.protocol === 'file:' ? 'http://127.0.0.1:8080' : '';

function apiUrl(path) {
  return `${API_BASE}${path}`;
}

async function readResponse(response) {
  const text = await response.text();
  try {
    return text ? JSON.parse(text) : {};
  } catch {
    throw new Error(response.ok
      ? 'O servidor devolveu uma resposta inválida.'
      : `O servidor recusou o pedido (${response.status} ${response.statusText}).`);
  }
}

loginForm.addEventListener('submit', async event => {
  event.preventDefault();
  loginMessage.textContent = '';
  loginMessage.classList.remove('success');

  if (!loginForm.reportValidity()) return;

  const form = new FormData(loginForm);
  const data = {
    email: String(form.get('email')).trim(),
    password: String(form.get('password'))
  };

  loginSubmit.disabled = true;
  loginSubmit.textContent = 'A validar…';
  try {
    const response = await fetch(apiUrl('/api/login'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    const result = await readResponse(response);
    if (!response.ok) throw new Error(result.error || 'Não foi possível iniciar sessão.');

    localStorage.setItem('petcare-user-name', result.name);
    localStorage.setItem('petcare-role', result.role === 'administrador' ? 'administrator' : 'tutor');
    window.location.href = 'dashboard.html';
  } catch (error) {
    loginMessage.textContent = error instanceof TypeError
      ? 'Não foi possível contactar o servidor PetCare. Confirme que está iniciado.'
      : error.message || 'Não foi possível comunicar com o servidor.';
  } finally {
    loginSubmit.disabled = false;
    loginSubmit.textContent = 'Iniciar sessão';
  }
});
