const registerForm = document.querySelector('#registerForm');
const registerMessage = document.querySelector('#registerMessage');
const registerSubmit = registerForm.querySelector('button[type="submit"]');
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

registerForm.addEventListener('submit', async event => {
  event.preventDefault();
  registerMessage.textContent = '';
  registerMessage.classList.remove('success');

  if (!registerForm.reportValidity()) return;

  const form = new FormData(registerForm);
  const password = String(form.get('password'));
  if (password !== String(form.get('confirmPassword'))) {
    registerMessage.textContent = 'As palavras-passe não coincidem.';
    return;
  }

  const data = {
    name: String(form.get('name')).trim(),
    email: String(form.get('email')).trim(),
    phone: String(form.get('phone')).trim(),
    nif: String(form.get('nif')).trim(),
    address: String(form.get('address')).trim(),
    password
  };

  registerSubmit.disabled = true;
  registerSubmit.textContent = 'A criar conta…';
  try {
    const response = await fetch(apiUrl('/api/users'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    const result = await readResponse(response);
    if (!response.ok) throw new Error(result.error || 'Não foi possível criar a conta.');

    registerForm.reset();
    registerMessage.textContent = 'Conta criada com sucesso. Já pode voltar ao PetCare.';
    registerMessage.classList.add('success');
  } catch (error) {
    registerMessage.textContent = error instanceof TypeError
      ? 'Não foi possível contactar o servidor PetCare. Confirme que está iniciado.'
      : error.message || 'Não foi possível comunicar com o servidor.';
  } finally {
    registerSubmit.disabled = false;
    registerSubmit.textContent = 'Criar conta';
  }
});
